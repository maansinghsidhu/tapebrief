package io.appfactory.tapebrief.platform.recorder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.TapeBriefApplication
import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.domain.audio.ChunkedPcmWriter
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.platform.stt.DemoBenchEngine
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Crash-safe foreground recording service. Flushes PCM chunks and level frames to disk every 5 seconds
 * so a killed process never loses more than the last unflushed interval.
 */
class RecorderService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var captureJob: Job? = null

    @Volatile private var paused = false

    @Volatile private var stopRequested = false

    @Volatile private var activeTapeId: Long? = null

    @Volatile private var activeTitle: String = ""

    @Volatile private var activeIsBench: Boolean = false

    @Volatile private var currentElapsedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_PAUSE_RESUME -> handlePauseResume()
            ACTION_BOOKMARK -> handleBookmark(intent.getStringExtra(EXTRA_BOOKMARK_LABEL))
            ACTION_STOP -> stopRequested = true
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        if (captureJob?.isActive == true) return
        val container = (application as? TapeBriefApplication)?.appContainer ?: return
        val kind =
            runCatching { TapeKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: TapeKind.MEMO.name) }
                .getOrDefault(TapeKind.MEMO)
        val isBench = intent.getBooleanExtra(EXTRA_BENCH, false)
        val benchKey = intent.getStringExtra(EXTRA_BENCH_KEY) ?: DemoScripts.lecture.key
        val title = resolveTitle(intent.getStringExtra(EXTRA_TITLE), kind, isBench)

        if (!isBench &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            container.recordingSession.fail("Microphone permission is required to record.")
            stopSelf()
            return
        }

        val notification = RecorderNotifications.buildRecorderNotification(this, title, 0L, paused = false, isBench)
        if (!startForegroundCompat(isBench, notification)) {
            container.recordingSession.fail("Microphone foreground service could not start.")
            stopSelf()
            return
        }

        paused = false
        stopRequested = false
        activeTitle = title
        activeIsBench = isBench
        currentElapsedMs = 0L
        val loop =
            CaptureLoopCoordinator(
                service = this,
                container = container,
                isPaused = { paused },
                isStopRequested = { stopRequested },
                onTick = { elapsed, notifyNow, titleNow ->
                    currentElapsedMs = elapsed
                    if (notifyNow) {
                        activeTitle = titleNow
                        updateNotification(titleNow, elapsed, paused = false, isBench = isBench)
                    }
                },
            )
        captureJob =
            serviceScope.launch {
                loop.run(kind, title, isBench, benchKey) { id -> activeTapeId = id }
                ServiceCompat.stopForeground(this@RecorderService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
    }

    private fun resolveTitle(rawTitle: String?, kind: TapeKind, isBench: Boolean): String {
        val custom = rawTitle?.trim().orEmpty()
        if (custom.isNotBlank()) return custom
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, HH:mm", Locale.US))
        return if (isBench) "Bench · ${kind.label} ($stamp)" else "${kind.label} · $stamp"
    }

    private fun handlePauseResume() {
        val session = (application as? TapeBriefApplication)?.appContainer?.recordingSession ?: return
        if (!session.state.value.active) return
        paused = !paused
        session.setPaused(paused)
        updateNotification(activeTitle, currentElapsedMs, paused = paused, isBench = activeIsBench)
    }

    private fun handleBookmark(customLabel: String?) {
        val container = (application as? TapeBriefApplication)?.appContainer ?: return
        val tapeId = activeTapeId ?: return
        val pos = currentElapsedMs
        val index = container.recordingSession.state.value.bookmarks.size + 1
        val label = customLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "Bookmark $index"
        serviceScope.launch(Dispatchers.IO) {
            val id = container.recordingStore.addBookmark(tapeId, pos, label)
            container.recordingSession.addBookmark(Bookmark(id = id, tapeId = tapeId, positionMs = pos, label = label))
        }
    }

    private fun updateNotification(title: String, elapsedMs: Long, paused: Boolean, isBench: Boolean) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            RecorderNotifications.NOTIFICATION_ID_RECORDER,
            RecorderNotifications.buildRecorderNotification(this, title, elapsedMs, paused, isBench),
        )
    }

    private fun startForegroundCompat(isBench: Boolean, notification: Notification): Boolean {
        val fgType =
            when {
                isBench && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                !isBench && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                else -> 0
            }
        return runCatching {
            ServiceCompat.startForeground(this, RecorderNotifications.NOTIFICATION_ID_RECORDER, notification, fgType)
        }.isSuccess
    }

    override fun onDestroy() {
        stopRequested = true
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "io.appfactory.tapebrief.recorder.START"
        const val ACTION_PAUSE_RESUME = "io.appfactory.tapebrief.recorder.PAUSE_RESUME"
        const val ACTION_BOOKMARK = "io.appfactory.tapebrief.recorder.BOOKMARK"
        const val ACTION_STOP = "io.appfactory.tapebrief.recorder.STOP"

        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BENCH = "extra_bench"
        const val EXTRA_BENCH_KEY = "extra_bench_key"
        const val EXTRA_BOOKMARK_LABEL = "extra_bookmark_label"

        fun startIntent(
            context: Context,
            kind: TapeKind,
            title: String = "",
            isBench: Boolean = false,
            benchKey: String = DemoScripts.lecture.key,
        ): Intent = Intent(context, RecorderService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_KIND, kind.name)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BENCH, isBench)
            putExtra(EXTRA_BENCH_KEY, benchKey)
        }

        fun commandIntent(context: Context, action: String): Intent =
            Intent(context, RecorderService::class.java).apply { this.action = action }
    }
}

private class ActiveCapture(
    val tapeId: Long,
    val initialTitle: String,
    val levelsFile: File,
    val writer: ChunkedPcmWriter,
    val pendingLevels: MutableList<Float> = mutableListOf(),
)

private class CaptureLoopCoordinator(
    private val service: Service,
    private val container: AppContainer,
    private val isPaused: () -> Boolean,
    private val isStopRequested: () -> Boolean,
    private val onTick: (elapsedMs: Long, notifyNow: Boolean, titleNow: String) -> Unit,
) {
    suspend fun run(
        kind: TapeKind,
        initialTitle: String,
        isBench: Boolean,
        benchKey: String,
        onTapeAssigned: (Long?) -> Unit,
    ) {
        val demoKey = if (isBench) "${DemoBenchEngine.BENCH_PREFIX}$benchKey" else null
        val (tapeId, tapeDir) = container.recordingStore.createRecording(kind, initialTitle, demoKey)
        onTapeAssigned(tapeId)
        container.recordingSession.begin(tapeId, initialTitle, kind, isBench)

        val capture =
            ActiveCapture(
                tapeId = tapeId,
                initialTitle = initialTitle,
                levelsFile = container.tapeFiles.levelsFile(tapeDir),
                writer = ChunkedPcmWriter(container.tapeFiles.chunkDir(tapeDir)),
            )
        val source: PcmSource =
            if (isBench) SyntheticPcmSource(DemoScripts.byKey(benchKey) ?: DemoScripts.lecture) else MicPcmSource()
        val wakeLock = acquireWakeLock()

        try {
            captureFrames(capture, source)
        } catch (err: IOException) {
            container.recordingSession.fail(err.message ?: "Audio disk flush failed")
        } catch (err: IllegalStateException) {
            container.recordingSession.fail(err.message ?: "Recorder hardware error")
        } catch (err: SecurityException) {
            container.recordingSession.fail(err.message ?: "Microphone permission denied")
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

    private suspend fun finalizeCapture(capture: ActiveCapture, source: PcmSource, wakeLock: PowerManager.WakeLock?) =
        withContext(NonCancellable + Dispatchers.IO) {
            runCatching { source.close() }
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
            runCatching { BriefBoardWidgetUpdater.refreshAll(service.applicationContext) }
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
        service.getSystemService(PowerManager::class.java)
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
