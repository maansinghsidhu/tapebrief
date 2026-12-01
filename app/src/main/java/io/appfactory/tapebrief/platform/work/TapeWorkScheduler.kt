package io.appfactory.tapebrief.platform.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import io.appfactory.tapebrief.data.preferences.UserPreferencesRepository
import io.appfactory.tapebrief.data.repository.RecordingStore
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.EntitlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/** Coordinates offline transcription queues, Pro overnight batching, and user-initiated model downloads. */
class TapeWorkScheduler(private val context: Context) {
    private val workManager: WorkManager?
        get() = runCatching { WorkManager.getInstance(context) }.getOrNull()

    suspend fun enqueueTranscription(
        tapeId: Long,
        recordingStore: RecordingStore? = null,
        prefsRepo: UserPreferencesRepository? = null,
        entitlementRepo: EntitlementRepository? = null,
        forceImmediate: Boolean = false,
    ) {
        val prefs = prefsRepo?.preferences?.first()
        val isPro = entitlementRepo?.tier?.value == AppTier.PRO
        if (!forceImmediate && prefs != null && !prefs.autoTranscribe) {
            return
        }
        val useOvernight = !forceImmediate && isPro && (prefs?.overnightQueue == true)
        if (useOvernight) {
            enqueueOvernightTranscription(tapeId, recordingStore)
        } else {
            enqueueImmediateTranscription(tapeId, recordingStore)
        }
    }

    suspend fun enqueueImmediateTranscription(tapeId: Long, recordingStore: RecordingStore? = null) {
        recordingStore?.setStatus(tapeId, TapeStatus.QUEUED, "Queued for on-device transcription")
        val request =
            OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setInputData(workDataOf(TranscriptionWorker.KEY_TAPE_ID to tapeId))
                .addTag(TAG_TRANSCRIPTION)
                .build()
        workManager?.enqueueUniqueWork(
            "transcribe_$tapeId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    suspend fun enqueueOvernightTranscription(tapeId: Long, recordingStore: RecordingStore? = null) {
        recordingStore?.setStatus(tapeId, TapeStatus.QUEUED, "Queued for overnight Pro batch (charging + idle)")
        val constraints =
            Constraints
                .Builder()
                .setRequiresCharging(true)
                .setRequiresDeviceIdle(true)
                .setRequiresBatteryNotLow(true)
                .build()
        val request =
            OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(TranscriptionWorker.KEY_TAPE_ID to tapeId))
                .addTag(TAG_OVERNIGHT_BATCH)
                .build()
        workManager?.enqueueUniqueWork(
            "overnight_transcribe_$tapeId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun enqueueModelDownload(modelId: String) {
        val constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresStorageNotLow(true)
                .build()
        val request =
            OneTimeWorkRequestBuilder<ModelDownloadWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(ModelDownloadWorker.KEY_MODEL_ID to modelId))
                .addTag(TAG_MODEL_DOWNLOAD)
                .build()
        workManager?.enqueueUniqueWork(
            downloadWorkName(modelId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancelModelDownload(modelId: String) {
        workManager?.cancelUniqueWork(downloadWorkName(modelId))
    }

    fun observeModelDownloads(): Flow<List<WorkInfo>> =
        workManager?.getWorkInfosByTagFlow(TAG_MODEL_DOWNLOAD) ?: flowOf(emptyList())

    companion object {
        const val TAG_TRANSCRIPTION = "tapebrief_transcribe"
        const val TAG_OVERNIGHT_BATCH = "tapebrief_overnight_batch"
        const val TAG_MODEL_DOWNLOAD = "tapebrief_model_download"

        fun downloadWorkName(modelId: String): String = "model_download_$modelId"
    }
}
