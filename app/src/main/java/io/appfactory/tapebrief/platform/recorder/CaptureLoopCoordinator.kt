package io.appfactory.tapebrief.platform.recorder

import android.content.Context
import android.os.PowerManager
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.domain.audio.ChunkedPcmWriter
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.platform.stt.DemoBenchEngine
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal class ActiveCapture(
    val tapeId: Long,
    val initialTitle: String,
    val levelsFile: File,
    val writer: ChunkedPcmWriter,
    val pendingLevels: MutableList<Float> = mutableListOf(),
)

/**
 * Shared crash-safe capture loop used both by [RecorderService] (live mic FGS)
 * and [BenchCaptureRunner] (in-process synthetic Demo Bench without a dataSync FGS).
 */
internal class CaptureLoopCoordinator(
    private val context: Context,
    private val container: AppContainer,
    private val acquireWakeLock: Boolean,
    private val isPaused: () -> Boolean,
    private val isStopRequested: () -> Boolean,
    private val onTick: (elapsedMs: Long, notifyNow: Boolean, titleNow: String) -> Unit,
) {
    @Suppress("TooGenericExceptionCaught")
    suspend fun run(
        kind: TapeKind,
        initialTitle: String,
        isBench: Boolean,
        benchKey: String,
        onTapeAssigned: (Long?) -> Unit,
    ) {
        var capture: ActiveCapture? = null
        var source: PcmSource? = null
        val wakeLock = if (acquireWakeLock) acquireWakeLock() else null
        try {
            val demoKey = if (isBench) "${DemoBenchEngine.BENCH_PREFIX}$benchKey" else null
            val (tapeId, tapeDir) = container.recordingStore.createRecording(kind, initialTitle, demoKey)
            onTapeAssigned(tapeId)
            container.recordingSession.begin(tapeId, initialTitle, kind, isBench)

            val active =
                ActiveCapture(
                    tapeId = tapeId,
                    initialTitle = initialTitle,
                    levelsFile = container.tapeFiles.levelsFile(tapeDir),
                    writer = ChunkedPcmWriter(container.tapeFiles.chunkDir(tapeDir)),
                )
            capture = active
            val pcmSource: PcmSource =
                if (isBench) SyntheticPcmSource(DemoScripts.byKey(benchKey) ?: DemoScripts.lecture) else MicPcmSource()
            source = pcmSource
            captureFrames(active, pcmSource)
        } catch (ce: CancellationException) {
            throw ce
        } catch (err: IOException) {
            container.recordingSession.fail(err.message ?: "Audio disk flush failed")
        } catch (err: IllegalStateException) {
            container.recordingSession.fail(err.message ?: "Recorder hardware error")
        } catch (err: SecurityException) {
            container.recordingSession.fail(err.message ?: "Microphone permission denied")
        } catch (err: Exception) {
            container.recordingSession.fail(err.message ?: "Recording failed")
        } finally {
            finalizeCapture(capture, source, wakeLock)
            onTapeAssigned(null)
        }
    }

    private suspend fun captureFrames(capture: ActiveCapture, source: PcmSource) = withContext(Dispatchers.IO) {
        source.start()
        val buffer = ShortArray((WaveformMath.SAMPLE_RATE * WaveformMath.LEVEL_FRAME_MS / 1_000L).toInt())
        var framesSinceFlush = 0
        var framesSinceNotify = 0

        while (isActive && !isStopRequested()) {
            if (isPaused()) {
                source.stop()
                delay(PAUSE_POLL_MS)
            } else {
                source.start()
                val count = source.read(buffer)
                if (count > 0) {
                    capture.writer.write(buffer, count)
                    val level = WaveformMath.level(buffer, count)
                    val elapsed = capture.writer.elapsedMs
                    capture.pendingLevels += level
                    container.recordingSession.appendLevel(level, elapsed)
                    framesSinceFlush++
                    framesSinceNotify++
                    if (framesSinceFlush >= FLUSH_INTERVAL_FRAMES) {
                        flushProgress(capture)
                        framesSinceFlush = 0
                    }
                    val notify = framesSinceNotify >= NOTIFY_INTERVAL_FRAMES
                    if (notify) framesSinceNotify = 0
                    val titleNow = container.recordingSession.state.value.title.ifBlank { capture.initialTitle }
                    onTick(elapsed, notify, titleNow)
                } else {
                    delay(PAUSE_POLL_MS)
                }
            }
        }
    }

    private suspend fun finalizeCapture(
        capture: ActiveCapture?,
        source: PcmSource?,
        wakeLock: PowerManager.WakeLock?,
    ) = withContext(NonCancellable + Dispatchers.IO) {
        runCatching { source?.close() }
        if (capture != null) {
            if (capture.pendingLevels.isNotEmpty()) {
                runCatching { LevelTrack.append(capture.levelsFile, capture.pendingLevels) }
                capture.pendingLevels.clear()
            }
            runCatching { capture.writer.close() }
            val latestTitle = container.recordingSession.state.value.title.trim()
            if (latestTitle.isNotEmpty() && latestTitle != capture.initialTitle) {
                runCatching { container.tapeRepository.rename(capture.tapeId, latestTitle) }
            }
            val finalized =
                runCatching {
                    container.recordingStore.finalizeRecording(capture.tapeId, recovered = false)
                }.getOrNull()
            container.recordingSession.finish()
            if (finalized != null && finalized.durationMs > 0L) {
                runCatching {
                    container.workScheduler.enqueueTranscription(
                        tapeId = capture.tapeId,
                        recordingStore = container.recordingStore,
                        prefsRepo = container.preferencesRepository,
                        entitlementRepo = container.entitlementRepository,
                    )
                }
            }
            runCatching { BriefBoardWidgetUpdater.refreshAll(context.applicationContext) }
        } else {
            container.recordingSession.finish()
        }
        runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
    }

    private suspend fun flushProgress(capture: ActiveCapture) {
        capture.writer.flush()
        if (capture.pendingLevels.isNotEmpty()) {
            LevelTrack.append(capture.levelsFile, capture.pendingLevels)
            capture.pendingLevels.clear()
        }
        container.recordingStore.updateProgress(
            id = capture.tapeId,
            durationMs = capture.writer.elapsedMs,
            preview = container.recordingSession.state.value.recentLevels,
        )
    }

    private fun acquireWakeLock(): PowerManager.WakeLock? = runCatching {
        context.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tapebrief:recorder")
            ?.apply { acquire(MAX_WAKELOCK_MS) }
    }.getOrNull()

    private companion object {
        const val FLUSH_INTERVAL_FRAMES = 50
        const val NOTIFY_INTERVAL_FRAMES = 10
        const val PAUSE_POLL_MS = 100L
        const val MAX_WAKELOCK_MS = 6L * 60L * 60L * 1_000L
    }
}

/** Runs synthetic Demo Bench audio capture in-process without requiring a `dataSync` foreground service. */
class BenchCaptureRunner(
    private val context: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    private var captureJob: Job? = null

    @Volatile private var paused = false

    @Volatile private var stopRequested = false

    @Volatile private var activeTapeId: Long? = null

    @Volatile private var currentElapsedMs: Long = 0L

    fun start(kind: TapeKind, rawTitle: String, benchKey: String) {
        if (captureJob?.isActive == true) return
        val title = resolveTitle(rawTitle, kind)
        paused = false
        stopRequested = false
        currentElapsedMs = 0L
        val loop =
            CaptureLoopCoordinator(
                context = context,
                container = container,
                acquireWakeLock = false,
                isPaused = { paused },
                isStopRequested = { stopRequested },
                onTick = { elapsed, _, _ -> currentElapsedMs = elapsed },
            )
        captureJob =
            scope.launch {
                loop.run(kind, title, isBench = true, benchKey = benchKey) { id -> activeTapeId = id }
            }
    }

    fun togglePauseResume() {
        val session = container.recordingSession
        if (!session.state.value.active) return
        paused = !paused
        session.setPaused(paused)
    }

    fun addBookmark(customLabel: String?) {
        val tapeId = activeTapeId ?: return
        val pos = currentElapsedMs
        val index = container.recordingSession.state.value.bookmarks.size + 1
        val label =
            customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: AppLocaleManager.getString(context, R.string.msg_bookmark_default, index)
        scope.launch(Dispatchers.IO) {
            runCatching {
                val id = container.recordingStore.addBookmark(tapeId, pos, label)
                container.recordingSession.addBookmark(
                    Bookmark(id = id, tapeId = tapeId, positionMs = pos, label = label),
                )
            }
        }
    }

    fun stop() {
        stopRequested = true
    }

    private fun resolveTitle(rawTitle: String, kind: TapeKind): String {
        val custom = rawTitle.trim()
        if (custom.isNotBlank()) return custom
        val localizedKind = AppLocaleManager.getString(context, kind.labelRes)
        val locale = AppLocaleManager.wrapContext(context).resources.configuration.locales[0] ?: Locale.getDefault()
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, HH:mm", locale))
        return AppLocaleManager.getString(context, R.string.bench_tape_title_format, localizedKind, stamp)
    }
}
