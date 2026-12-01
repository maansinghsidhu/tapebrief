package io.appfactory.tapebrief.platform.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import io.appfactory.tapebrief.TapeBriefApplication
import io.appfactory.tapebrief.domain.stt.ModelCatalog
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.stt.ModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

/**
 * Resumable HTTP Range downloader for offline Vosk archives and Whisper weights.
 * Network is used ONLY when the user explicitly triggers a model download.
 */
class ModelDownloadWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val modelId = inputData.getString(KEY_MODEL_ID) ?: return@withContext Result.failure()
        val spec = ModelCatalog.byId(modelId) ?: return@withContext Result.failure()
        val store = ModelStore(applicationContext)
        if (store.isInstalled(spec)) {
            return@withContext Result.success(workDataOf(KEY_MODEL_ID to modelId, KEY_PROGRESS to 1f))
        }

        try {
            downloadResumable(spec, store)
            installDownloadedFile(spec, store)
            val app = applicationContext as? TapeBriefApplication
            app?.appContainer?.preferencesRepository?.setActiveModel(spec.id)
            Result.success(workDataOf(KEY_MODEL_ID to modelId, KEY_PROGRESS to 1f))
        } catch (err: SecurityException) {
            Result.failure(workDataOf(KEY_ERROR to (err.message ?: "Blocked unsafe archive")))
        } catch (err: IOException) {
            retryOrFail(err.message)
        } catch (err: IllegalStateException) {
            retryOrFail(err.message)
        }
    }

    private fun retryOrFail(msg: String?): Result = if (runAttemptCount < MAX_RETRIES) {
        Result.retry()
    } else {
        Result.failure(workDataOf(KEY_ERROR to (msg ?: "Download failed")))
    }

    private suspend fun downloadResumable(spec: SpeechModelSpec, store: ModelStore) {
        val partFile = store.partFile(spec)
        partFile.parentFile?.mkdirs()
        var existing = if (partFile.exists()) partFile.length() else 0L
        var connection = openConnection(spec.url, existing)
        if (connection.responseCode == HTTP_RANGE_NOT_SATISFIABLE) {
            connection.disconnect()
            partFile.delete()
            existing = 0L
            connection = openConnection(spec.url, 0L)
        }
        try {
            val code = connection.responseCode
            val append = code == HttpURLConnection.HTTP_PARTIAL
            check(code == HttpURLConnection.HTTP_OK || append) { "Server returned HTTP $code" }
            val total = resolveTotalBytes(append, existing, connection.contentLengthLong, spec.sizeMb)
            copyResponseToPart(
                connection = connection,
                transfer = DownloadTransfer(partFile, append, existing, total, spec.id),
            )
        } finally {
            connection.disconnect()
        }
    }

    private class DownloadTransfer(
        val partFile: File,
        val append: Boolean,
        val existing: Long,
        val total: Long,
        val modelId: String,
    )

    private fun resolveTotalBytes(append: Boolean, existing: Long, contentLength: Long, sizeMb: Int): Long {
        val remaining = contentLength.coerceAtLeast(0L)
        return when {
            append && remaining > 0L -> existing + remaining
            remaining > 0L -> remaining
            else -> sizeMb * BYTES_PER_MB
        }
    }

    private suspend fun copyResponseToPart(connection: HttpURLConnection, transfer: DownloadTransfer) {
        connection.inputStream.use { input ->
            FileOutputStream(transfer.partFile, transfer.append).use { out ->
                streamToFile(input, out, transfer)
                out.fd.sync()
            }
        }
    }

    private suspend fun streamToFile(input: java.io.InputStream, out: FileOutputStream, transfer: DownloadTransfer) {
        var downloaded = if (transfer.append) transfer.existing else 0L
        var lastReportMs = 0L
        val buffer = ByteArray(BUFFER_BYTES)
        var read = input.read(buffer)
        while (read > 0) {
            coroutineContext.ensureActive()
            out.write(buffer, 0, read)
            downloaded += read
            val now = System.currentTimeMillis()
            if (now - lastReportMs >= PROGRESS_THROTTLE_MS) {
                lastReportMs = now
                val pct = (downloaded.toFloat() / transfer.total.coerceAtLeast(1L)).coerceIn(0f, 0.98f)
                setProgress(workDataOf(KEY_MODEL_ID to transfer.modelId, KEY_PROGRESS to pct))
            }
            read = input.read(buffer)
        }
    }

    private fun openConnection(url: String, rangeStart: Long): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            if (rangeStart > 0L) setRequestProperty("Range", "bytes=$rangeStart-")
        }

    private suspend fun installDownloadedFile(spec: SpeechModelSpec, store: ModelStore) {
        val partFile = store.partFile(spec)
        val targetDir = store.dir(spec)
        targetDir.deleteRecursively()
        targetDir.mkdirs()

        if (spec.archive) {
            unzipSafely(partFile, targetDir)
            partFile.delete()
        } else {
            val dest = File(targetDir, "${spec.id}.bin")
            if (!partFile.renameTo(dest)) {
                partFile.copyTo(dest, overwrite = true)
                partFile.delete()
            }
        }
        store.markInstalled(spec)
    }

    private suspend fun unzipSafely(zipFile: File, targetDir: File) {
        val canonicalTarget = targetDir.canonicalPath + File.separator
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            val buffer = ByteArray(BUFFER_BYTES)
            var entry = zis.nextEntry
            while (entry != null) {
                coroutineContext.ensureActive()
                extractZipEntry(zis, entry, targetDir, canonicalTarget, buffer)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun extractZipEntry(
        zis: ZipInputStream,
        entry: ZipEntry,
        targetDir: File,
        canonicalTarget: String,
        buffer: ByteArray,
    ) {
        val outFile = File(targetDir, entry.name)
        if (!outFile.canonicalPath.startsWith(canonicalTarget)) {
            throw SecurityException("Blocked unsafe archive entry: ${entry.name}")
        }
        if (entry.isDirectory) {
            outFile.mkdirs()
            return
        }
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { out ->
            var n = zis.read(buffer)
            while (n > 0) {
                out.write(buffer, 0, n)
                n = zis.read(buffer)
            }
        }
    }

    companion object {
        const val KEY_MODEL_ID = "model_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"

        private const val HTTP_RANGE_NOT_SATISFIABLE = 416
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val BUFFER_BYTES = 32 * 1024
        private const val PROGRESS_THROTTLE_MS = 250L
        private const val BYTES_PER_MB = 1_024L * 1_024L
        private const val MAX_RETRIES = 2
    }
}
