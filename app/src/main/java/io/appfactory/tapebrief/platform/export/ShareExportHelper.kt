package io.appfactory.tapebrief.platform.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.domain.export.ExportFormat
import io.appfactory.tapebrief.domain.export.IcsExporter
import io.appfactory.tapebrief.domain.export.TranscriptExporter
import io.appfactory.tapebrief.domain.model.ActionItem
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.TapeTranscript
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** Writes transcript/ICS/WAV exports to cache/exports and opens Android's share sheet via FileProvider. */
object ShareExportHelper {
    fun shareTranscript(
        context: Context,
        tapeFiles: TapeFiles,
        transcript: TapeTranscript,
        format: ExportFormat,
        brief: LectureBrief?,
    ): Result<File> = runCatching {
        val exportDir = tapeFiles.exportDir(context.cacheDir)
        val fileName = TranscriptExporter.fileName(transcript.tape.title, format)
        val target = File(exportDir, fileName)
        if (format == ExportFormat.AUDIO) {
            val src = transcript.tape.audioPath?.let(::File)
            require(src != null && src.exists()) { "Audio file is unavailable for export." }
            src.copyTo(target, overwrite = true)
        } else {
            val rendered = TranscriptExporter.render(transcript, format, brief)
            target.writeText(rendered, Charsets.UTF_8)
        }
        launchShareIntent(context, target, format.mimeType, transcript.tape.title)
        target
    }

    fun shareActionItemsIcs(
        context: Context,
        tapeFiles: TapeFiles,
        tapeTitle: String,
        items: List<ActionItem>,
    ): Result<File> = runCatching {
        require(items.isNotEmpty()) { "No action items to export." }
        val exportDir = tapeFiles.exportDir(context.cacheDir)
        val base = TranscriptExporter.fileName(tapeTitle, ExportFormat.TXT).removeSuffix(".txt")
        val target = File(exportDir, "$base-actions.ics")
        val now = System.currentTimeMillis()
        val fallback = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        val rendered = IcsExporter.render(tapeTitle, items, now, fallback)
        target.writeText(rendered, Charsets.UTF_8)
        launchShareIntent(context, target, "text/calendar", "$tapeTitle action items")
        target
    }

    private fun launchShareIntent(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                clipData = ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(shareIntent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
    }
}
