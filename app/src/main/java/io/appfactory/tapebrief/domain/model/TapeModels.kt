package io.appfactory.tapebrief.domain.model

import androidx.annotation.StringRes
import io.appfactory.tapebrief.R
import kotlinx.serialization.Serializable

enum class TapeKind(val label: String) {
    LECTURE("Lecture"),
    MEETING("Meeting"),
    MEMO("Memo"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                LECTURE -> R.string.kind_lecture
                MEETING -> R.string.kind_meeting
                MEMO -> R.string.kind_memo
            }
}

enum class TapeStatus(val label: String) {
    RECORDING("Recording"),
    RECOVERED("Recovered"),
    SAVED("Awaiting transcript"),
    QUEUED("Queued"),
    TRANSCRIBING("Transcribing"),
    TRANSCRIBED("Transcribed"),
    FAILED("Needs attention"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RECORDING -> R.string.status_recording
                RECOVERED -> R.string.status_recovered
                SAVED -> R.string.status_saved
                QUEUED -> R.string.status_queued
                TRANSCRIBING -> R.string.status_transcribing
                TRANSCRIBED -> R.string.status_transcribed
                FAILED -> R.string.status_failed
            }
}

data class Tape(
    val id: Long,
    val title: String,
    val kind: TapeKind,
    val status: TapeStatus,
    val createdAtMillis: Long,
    val durationMs: Long,
    val audioPath: String?,
    val isDemo: Boolean = false,
    val waveform: List<Float> = emptyList(),
    val engineLabel: String? = null,
    val note: String? = null,
)

data class TranscriptSegment(val id: Long = 0, val tapeId: Long, val startMs: Long, val endMs: Long, val text: String)

data class Bookmark(val id: Long = 0, val tapeId: Long, val positionMs: Long, val label: String)

data class SilenceSpan(val startMs: Long, val endMs: Long) {
    val durationMs: Long get() = endMs - startMs
}

@Serializable
data class ActionItem(
    val text: String,
    val owner: String? = null,
    val dueEpochDay: Long? = null,
    val sourceMs: Long = 0,
    val done: Boolean = false,
)

@Serializable
data class Chapter(val title: String, val startMs: Long, val endMs: Long, val gist: String)

@Serializable
data class Flashcard(val term: String, val definition: String, val sourceMs: Long)

@Serializable
data class SummaryPoint(val text: String, val sourceMs: Long)

@Serializable
data class LectureBrief(
    val tapeId: Long,
    val executiveSummary: List<SummaryPoint>,
    val actionItems: List<ActionItem>,
    val chapters: List<Chapter>,
    val flashcards: List<Flashcard>,
    val generatedAtMillis: Long,
    val engineLabel: String,
)

data class Citation(val tapeId: Long, val tapeTitle: String, val startMs: Long, val snippet: String, val score: Float)

data class VaultAnswer(val question: String, val answer: String, val citations: List<Citation>)

/** A tape with its transcript, used by brief generation, export and semantic indexing. */
data class TapeTranscript(
    val tape: Tape,
    val segments: List<TranscriptSegment>,
    val bookmarks: List<Bookmark> = emptyList(),
)
