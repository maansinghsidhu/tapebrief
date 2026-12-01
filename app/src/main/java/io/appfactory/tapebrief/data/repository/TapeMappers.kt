package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.data.local.BookmarkEntity
import io.appfactory.tapebrief.data.local.SegmentEntity
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.model.TranscriptSegment

const val PREVIEW_WAVEFORM_BUCKETS = 96
private const val MAX_QUERY_TOKENS = 8

fun TapeEntity.toDomain(): Tape = Tape(
    id = id,
    title = title,
    kind = runCatching { TapeKind.valueOf(kind) }.getOrDefault(TapeKind.MEMO),
    status = runCatching { TapeStatus.valueOf(status) }.getOrDefault(TapeStatus.SAVED),
    createdAtMillis = createdAtMillis,
    durationMs = durationMs,
    audioPath = audioPath,
    isDemo = isDemo,
    waveform = LevelTrack.fromCsv(waveformCsv),
    engineLabel = engineLabel,
    note = note,
)

fun SegmentEntity.toDomain(): TranscriptSegment = TranscriptSegment(id, tapeId, startMs, endMs, text)

fun BookmarkEntity.toDomain(): Bookmark = Bookmark(id, tapeId, positionMs, label)

/** Turns free text into a safe Room FTS MATCH expression with prefix matching. */
fun buildFtsQuery(raw: String): String? {
    val tokens =
        Regex("[\\p{L}\\p{N}]+")
            .findAll(raw)
            .map { it.value.lowercase() }
            .filter { it.length >= 2 }
            .take(MAX_QUERY_TOKENS)
            .toList()
    return if (tokens.isEmpty()) null else tokens.joinToString(" ") { "$it*" }
}
