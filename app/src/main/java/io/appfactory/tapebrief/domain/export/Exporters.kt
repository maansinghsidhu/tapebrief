package io.appfactory.tapebrief.domain.export

import androidx.annotation.StringRes
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.model.ActionItem
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.time.TimeCodes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    MARKDOWN("Markdown", "md", "text/markdown"),
    SRT("Subtitles", "srt", "application/x-subrip"),
    TXT("Plain text", "txt", "text/plain"),
    AUDIO("Audio (WAV)", "wav", "audio/wav"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                MARKDOWN -> R.string.export_markdown
                SRT -> R.string.export_srt
                TXT -> R.string.export_txt
                AUDIO -> R.string.export_audio
            }
}

/** Renders transcripts to `.md`, `.srt` and `.txt`. */
object TranscriptExporter {
    fun fileName(title: String, format: ExportFormat): String {
        val slug =
            title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .ifBlank { "tape" }
                .take(48)
        return "$slug.${format.extension}"
    }

    fun render(
        transcript: TapeTranscript,
        format: ExportFormat,
        brief: LectureBrief? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = when (format) {
        ExportFormat.MARKDOWN -> markdown(transcript, brief, zone)
        ExportFormat.SRT -> srt(transcript)
        ExportFormat.TXT -> txt(transcript)
        ExportFormat.AUDIO -> error("Audio export copies the WAV file; it has no text rendering.")
    }

    fun markdown(
        transcript: TapeTranscript,
        brief: LectureBrief? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String = buildString {
        val tape = transcript.tape
        val recorded = Instant.ofEpochMilli(tape.createdAtMillis).atZone(zone).toLocalDateTime()
        appendLine("# ${tape.title}")
        appendLine()
        appendLine(
            "_${tape.kind.label} · ${TimeCodes.duration(tape.durationMs)} · recorded " +
                "${recorded.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))}_",
        )
        appendLine()
        if (brief != null) appendBrief(brief)
        if (transcript.bookmarks.isNotEmpty()) {
            appendLine("## Bookmarks")
            appendLine()
            transcript.bookmarks.sortedBy { it.positionMs }.forEach {
                appendLine("- ${TimeCodes.citation(it.positionMs)} ${it.label}")
            }
            appendLine()
        }
        appendLine("## Transcript")
        appendLine()
        transcript.segments.sortedBy { it.startMs }.forEach {
            appendLine("**${TimeCodes.citation(it.startMs)}** ${it.text.trim()}")
            appendLine()
        }
        appendLine("---")
        appendLine("Transcribed 100% on-device with TapeBrief.")
    }

    private fun StringBuilder.appendBrief(brief: LectureBrief) {
        if (brief.executiveSummary.isNotEmpty()) {
            appendLine("## Executive summary")
            appendLine()
            brief.executiveSummary.forEach { appendLine("- ${it.text} ${TimeCodes.citation(it.sourceMs)}") }
            appendLine()
        }
        if (brief.actionItems.isNotEmpty()) {
            appendLine("## Action items")
            appendLine()
            brief.actionItems.forEach { item ->
                val box = if (item.done) "[x]" else "[ ]"
                val owner = item.owner?.let { " — $it" }.orEmpty()
                val due = item.dueEpochDay?.let { " (due ${LocalDate.ofEpochDay(it)})" }.orEmpty()
                appendLine("- $box ${item.text}$owner$due ${TimeCodes.citation(item.sourceMs)}")
            }
            appendLine()
        }
        if (brief.chapters.isNotEmpty()) {
            appendLine("## Chapters")
            appendLine()
            brief.chapters.forEach { appendLine("- ${TimeCodes.citation(it.startMs)} **${it.title}** — ${it.gist}") }
            appendLine()
        }
        if (brief.flashcards.isNotEmpty()) {
            appendLine("## Key definitions")
            appendLine()
            brief.flashcards.forEach { appendLine("- **${it.term}**: ${it.definition}") }
            appendLine()
        }
    }

    fun srt(transcript: TapeTranscript): String = buildString {
        transcript.segments
            .sortedBy { it.startMs }
            .forEachIndexed { index, seg ->
                val end = if (seg.endMs > seg.startMs) seg.endMs else seg.startMs + 2_000
                appendLine(index + 1)
                appendLine("${TimeCodes.srt(seg.startMs)} --> ${TimeCodes.srt(end)}")
                appendLine(seg.text.trim())
                appendLine()
            }
    }

    fun txt(transcript: TapeTranscript): String = buildString {
        appendLine(transcript.tape.title)
        appendLine()
        transcript.segments.sortedBy { it.startMs }.forEach {
            appendLine("${TimeCodes.citation(it.startMs)} ${it.text.trim()}")
        }
    }
}

/** RFC 5545 calendar export for brief action items (all-day events on the due date). */
object IcsExporter {
    private val stampFormat = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val dateFormat = DateTimeFormatter.BASIC_ISO_DATE
    private const val MAX_LINE_OCTETS = 75

    fun render(tapeTitle: String, items: List<ActionItem>, nowMillis: Long, fallbackDate: LocalDate): String {
        val stamp = Instant.ofEpochMilli(nowMillis).atOffset(ZoneOffset.UTC).format(stampFormat)
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//TapeBrief//On-device briefs//EN")
        items.forEachIndexed { index, item ->
            val day = item.dueEpochDay?.let { LocalDate.ofEpochDay(it) } ?: fallbackDate
            lines += "BEGIN:VEVENT"
            lines += "UID:tapebrief-$nowMillis-$index@local"
            lines += "DTSTAMP:$stamp"
            lines += "DTSTART;VALUE=DATE:${day.format(dateFormat)}"
            lines += "DTEND;VALUE=DATE:${day.plusDays(1).format(dateFormat)}"
            lines += "SUMMARY:${escape(item.text)}"
            val owner = item.owner?.let { "Owner: $it. " }.orEmpty()
            lines += "DESCRIPTION:${escape("${owner}From \"$tapeTitle\" at ${TimeCodes.citation(item.sourceMs)}")}"
            lines += "END:VEVENT"
        }
        lines += "END:VCALENDAR"
        return lines.joinToString(separator = "\r\n", postfix = "\r\n") { fold(it) }
    }

    fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    /** Folds content lines longer than 75 octets per RFC 5545 §3.1. */
    fun fold(line: String): String {
        if (line.toByteArray(Charsets.UTF_8).size <= MAX_LINE_OCTETS) return line
        val out = StringBuilder()
        var current = StringBuilder()
        var limit = MAX_LINE_OCTETS
        line.forEach { ch ->
            val candidate = current.toString() + ch
            if (candidate.toByteArray(Charsets.UTF_8).size > limit) {
                out.append(current).append("\r\n ")
                current = StringBuilder().append(ch)
                limit = MAX_LINE_OCTETS - 1
            } else {
                current.append(ch)
            }
        }
        out.append(current)
        return out.toString()
    }
}
