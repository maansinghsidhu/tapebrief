package io.appfactory.tapebrief.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.TapeBriefApplication
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.stt.EngineFamily
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.stt.DemoBenchEngine
import io.appfactory.tapebrief.platform.stt.SpeechToTextEngine
import io.appfactory.tapebrief.platform.stt.TranscriptionJob
import io.appfactory.tapebrief.platform.stt.VoskEngine
import io.appfactory.tapebrief.platform.stt.WhisperCppEngine
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException
import java.time.DateTimeException

/**
 * Offline transcription worker. Resolves the best local speech engine (Demo bench, optional Whisper,
 * or installed Vosk), saves transcript segments, auto-generates Pro briefs, and refreshes the widget.
 */
class TranscriptionWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val tapeId = inputData.getLong(KEY_TAPE_ID, -1L)
        if (tapeId <= 0L) return@withContext Result.failure()

        val container =
            (applicationContext as? TapeBriefApplication)?.appContainer
                ?: AppContainer(applicationContext)
        val entity = container.recordingStore.tapeEntity(tapeId) ?: return@withContext Result.failure()
        val tape = container.tapeRepository.tape(tapeId) ?: return@withContext Result.failure()
        if (tape.status == TapeStatus.TRANSCRIBED) return@withContext Result.success()

        val audioFile = entity.audioPath?.let(::File)?.takeIf { it.exists() }
        if (audioFile == null) {
            container.recordingStore.setStatus(tapeId, TapeStatus.FAILED, "Audio file missing.")
            return@withContext Result.failure()
        }

        val prefs = container.preferencesRepository.preferences.first()
        val engine = resolveEngine(container, entity.demoKey, prefs.activeModelId)
        if (engine == null) {
            container.recordingStore.setStatus(tapeId, TapeStatus.SAVED, MISSING_MODEL_NOTE)
            BriefBoardWidgetUpdater.refreshAll(applicationContext)
            return@withContext Result.success(workDataOf(KEY_NEEDS_MODEL to true))
        }

        executeTranscription(container, tape, audioFile, entity.demoKey, engine)
    }

    private suspend fun executeTranscription(
        container: AppContainer,
        tape: Tape,
        audioFile: File,
        demoKey: String?,
        engine: SpeechToTextEngine,
    ): Result {
        container.recordingStore.setStatus(tape.id, TapeStatus.TRANSCRIBING, "Running ${engine.label}…")
        return try {
            val storedLevels = container.tapeRepository.levelsFor(tape)
            val levels = if (storedLevels.isNotEmpty()) storedLevels else WavCodec.levels(audioFile)
            val job = TranscriptionJob(audioFile, tape.durationMs, WaveformMath.detectSilence(levels), demoKey)
            val segments =
                engine.transcribe(job) { progress ->
                    setProgressAsync(workDataOf(KEY_TAPE_ID to tape.id, KEY_PROGRESS to progress))
                }
            container.recordingStore.saveTranscript(tape.id, segments, engine.label)
            container.entitlementRepository.refreshEntitlements()
            if (container.entitlementRepository.tier.value == AppTier.PRO) {
                container.briefRepository.generateBrief(tape.id)
            }
            BriefBoardWidgetUpdater.refreshAll(applicationContext)
            Result.success(workDataOf(KEY_TAPE_ID to tape.id))
        } catch (cancel: CancellationException) {
            container.recordingStore.setStatus(tape.id, TapeStatus.SAVED, "Transcription paused")
            throw cancel
        } catch (err: IOException) {
            failTape(container, tape.id, err.message)
        } catch (err: IllegalStateException) {
            failTape(container, tape.id, err.message)
        } catch (err: LinkageError) {
            failTape(container, tape.id, err.message ?: "Native speech engine unavailable")
        } catch (err: IllegalArgumentException) {
            failTape(container, tape.id, err.message)
        } catch (err: SecurityException) {
            failTape(container, tape.id, err.message)
        } catch (err: DateTimeException) {
            failTape(container, tape.id, err.message)
        } catch (err: SerializationException) {
            failTape(container, tape.id, err.message)
        }
    }

    private suspend fun failTape(container: AppContainer, tapeId: Long, msg: String?): Result {
        container.recordingStore.setStatus(tapeId, TapeStatus.FAILED, msg ?: "Transcription failed")
        BriefBoardWidgetUpdater.refreshAll(applicationContext)
        return Result.failure(workDataOf(KEY_ERROR to (msg ?: "Transcription failed")))
    }

    private fun resolveEngine(container: AppContainer, demoKey: String?, activeModelId: String?): SpeechToTextEngine? {
        if (!demoKey.isNullOrBlank()) return DemoBenchEngine()
        val store = container.modelStore
        val installed = store.installed()
        val ordered = listOfNotNull(installed.firstOrNull { it.id == activeModelId }) +
            installed.filter { it.id != activeModelId }
        return ordered.firstNotNullOfOrNull { spec ->
            val path = store.modelPath(spec) ?: return@firstNotNullOfOrNull null
            when (spec.family) {
                EngineFamily.WHISPER -> if (WhisperCppEngine.isNativeAvailable) WhisperCppEngine(path) else null
                EngineFamily.VOSK -> VoskEngine(path, spec.displayName)
                EngineFamily.DEMO -> DemoBenchEngine()
            }
        }
    }

    companion object {
        const val KEY_TAPE_ID = "tape_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"
        const val KEY_NEEDS_MODEL = "needs_model"
        const val MISSING_MODEL_NOTE = "Install an offline speech model in Model Hub"
    }
}
