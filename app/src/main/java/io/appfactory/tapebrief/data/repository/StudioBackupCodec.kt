package io.appfactory.tapebrief.data.repository

import androidx.room.withTransaction
import io.appfactory.tapebrief.data.local.BookmarkEntity
import io.appfactory.tapebrief.data.local.BriefEntity
import io.appfactory.tapebrief.data.local.SegmentEntity
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.data.local.TapeDatabase
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.domain.model.TapeStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StudioBackupPayload(
    val version: Int = 1,
    val exportedAtMs: Long,
    val tapes: List<TapeBackupRecord> = emptyList(),
)

@Serializable
data class TapeBackupRecord(
    val title: String,
    val kind: String,
    val status: String,
    val createdAtMillis: Long,
    val durationMs: Long,
    val isDemo: Boolean = false,
    val waveformCsv: String = "",
    val engineLabel: String? = null,
    val note: String? = null,
    val demoKey: String? = null,
    val segments: List<SegmentBackupRecord> = emptyList(),
    val bookmarks: List<BookmarkBackupRecord> = emptyList(),
    val brief: BriefBackupRecord? = null,
)

@Serializable
data class SegmentBackupRecord(val startMs: Long, val endMs: Long, val text: String)

@Serializable
data class BookmarkBackupRecord(val positionMs: Long, val label: String)

@Serializable
data class BriefBackupRecord(val json: String, val generatedAtMillis: Long, val pendingActions: Int)

object StudioBackupCodec {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun encode(payload: StudioBackupPayload): String = json.encodeToString(payload)

    fun decode(rawJson: String): Result<StudioBackupPayload> =
        runCatching { json.decodeFromString<StudioBackupPayload>(rawJson) }
}

/**
 * Exports and restores TapeBrief transcripts, bookmarks, and AI briefs as portable JSON
 * (used both for FOSS/Play local backup export and Play Firestore cloud backup).
 */
class StudioBackupRepository(
    private val database: TapeDatabase,
    private val dao: TapeDao = database.tapeDao(),
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun buildJsonBackup(maxBytes: Int? = null): Result<Pair<String, Int>> = withContext(io) {
        runCatching {
            val allTapes = dao.allTapes()
            val allSegments = dao.allSegments().groupBy { it.tapeId }
            val records =
                allTapes.map { tape ->
                    val segs =
                        allSegments[tape.id].orEmpty().map { s ->
                            SegmentBackupRecord(s.startMs, s.endMs, s.text)
                        }
                    val marks = dao.bookmarks(tape.id).map { b -> BookmarkBackupRecord(b.positionMs, b.label) }
                    val brief =
                        dao.brief(tape.id)?.let { br ->
                            BriefBackupRecord(br.json, br.generatedAtMillis, br.pendingActions)
                        }
                    TapeBackupRecord(
                        title = tape.title,
                        kind = tape.kind,
                        status = tape.status,
                        createdAtMillis = tape.createdAtMillis,
                        durationMs = tape.durationMs,
                        isDemo = tape.isDemo,
                        waveformCsv = tape.waveformCsv,
                        engineLabel = tape.engineLabel,
                        note = tape.note,
                        demoKey = tape.demoKey,
                        segments = segs,
                        bookmarks = marks,
                        brief = brief,
                    )
                }

            val now = System.currentTimeMillis()
            val chosen = fitWithinByteBudget(records, now, maxBytes)
            val encoded = StudioBackupCodec.encode(StudioBackupPayload(exportedAtMs = now, tapes = chosen))
            if (maxBytes != null) {
                require(encoded.toByteArray(Charsets.UTF_8).size <= maxBytes) {
                    "Backup exceeds cloud snapshot size limit. Use local JSON export for large archives."
                }
            }
            encoded to chosen.size
        }
    }

    suspend fun restoreFromJson(rawJson: String): Result<Int> = withContext(io) {
        StudioBackupCodec.decode(rawJson).mapCatching { payload ->
            var restoredCount = 0
            database.withTransaction {
                val existingKeys =
                    dao.allTapes().map { t -> "${t.createdAtMillis}:${t.title}" }.toMutableSet()
                payload.tapes.forEach { rec ->
                    val key = "${rec.createdAtMillis}:${rec.title}"
                    if (key in existingKeys) return@forEach
                    existingKeys += key
                    val safeStatus =
                        if (rec.segments.isNotEmpty()) TapeStatus.TRANSCRIBED.name else TapeStatus.SAVED.name
                    val newId =
                        dao.insertTape(
                            TapeEntity(
                                title = rec.title,
                                kind = rec.kind,
                                status = safeStatus,
                                createdAtMillis = rec.createdAtMillis,
                                durationMs = rec.durationMs,
                                audioPath = null,
                                chunkDir = null,
                                isDemo = rec.isDemo,
                                waveformCsv = rec.waveformCsv,
                                engineLabel = rec.engineLabel,
                                note = rec.note ?: "Restored from backup (transcript & brief)",
                                demoKey = rec.demoKey,
                            ),
                        )
                    if (rec.segments.isNotEmpty()) {
                        dao.insertSegments(
                            rec.segments.map { s ->
                                SegmentEntity(tapeId = newId, startMs = s.startMs, endMs = s.endMs, text = s.text)
                            },
                        )
                    }
                    rec.bookmarks.forEach { b ->
                        dao.insertBookmark(
                            BookmarkEntity(tapeId = newId, positionMs = b.positionMs, label = b.label),
                        )
                    }
                    rec.brief?.let { br ->
                        dao.upsertBrief(
                            BriefEntity(
                                tapeId = newId,
                                json = br.json,
                                generatedAtMillis = br.generatedAtMillis,
                                pendingActions = br.pendingActions,
                            ),
                        )
                    }
                    restoredCount++
                }
            }
            restoredCount
        }
    }

    private fun fitWithinByteBudget(
        records: List<TapeBackupRecord>,
        nowMs: Long,
        maxBytes: Int?,
    ): List<TapeBackupRecord> {
        if (maxBytes == null || records.isEmpty()) return records
        val full = StudioBackupCodec.encode(StudioBackupPayload(exportedAtMs = nowMs, tapes = records))
        if (full.toByteArray(Charsets.UTF_8).size <= maxBytes) return records
        val mutable = records.toMutableList()
        while (mutable.isNotEmpty()) {
            mutable.removeAt(mutable.lastIndex)
            val candidate = StudioBackupCodec.encode(StudioBackupPayload(exportedAtMs = nowMs, tapes = mutable))
            if (candidate.toByteArray(Charsets.UTF_8).size <= maxBytes) {
                require(mutable.isNotEmpty()) {
                    "Backup exceeds cloud snapshot size limit. Use local JSON export for large archives."
                }
                return mutable
            }
        }
        return emptyList()
    }
}
