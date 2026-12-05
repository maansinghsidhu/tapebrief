package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.BookmarkEntity
import io.appfactory.tapebrief.data.local.SegmentEntity
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Manages active recording persistence, crash recovery, bookmarks, and transcription state updates. */
class RecordingStore(
    private val dao: TapeDao,
    private val files: TapeFiles,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun tapeEntity(id: Long): TapeEntity? = withContext(io) { dao.tape(id) }

    suspend fun createRecording(kind: TapeKind, title: String, demoKey: String? = null): Pair<Long, File> =
        withContext(io) {
            val now = clock()
            val dir = files.newTapeDir(now)
            val id =
                dao.insertTape(
                    TapeEntity(
                        title = title,
                        kind = kind.name,
                        status = TapeStatus.RECORDING.name,
                        createdAtMillis = now,
                        durationMs = 0,
                        audioPath = files.audioFile(dir).absolutePath,
                        chunkDir = files.chunkDir(dir).absolutePath,
                        demoKey = demoKey,
                    ),
                )
            id to dir
        }

    suspend fun updateProgress(id: Long, durationMs: Long, preview: List<Float>) =
        withContext(io) { dao.updateProgress(id, durationMs, LevelTrack.toCsv(preview)) }

    /** Stitches flushed chunks into the final WAV and marks the tape saved (or recovered). */
    suspend fun finalizeRecording(id: Long, recovered: Boolean = false): Tape? = withContext(io) {
        val entity = dao.tape(id) ?: return@withContext null
        val chunkDir = entity.chunkDir?.let(::File) ?: return@withContext entity.toDomain()
        val wav = File(entity.audioPath ?: File(chunkDir.parentFile, "audio.wav").absolutePath)
        if (WavCodec.chunkFiles(chunkDir).isEmpty() && wav.exists() && wav.length() > WavCodec.HEADER_BYTES) {
            return@withContext entity.toDomain()
        }
        val duration = WavCodec.stitch(chunkDir, wav)
        val levelsFile = files.levelsFile(chunkDir.parentFile ?: chunkDir)
        val storedLevels = LevelTrack.read(levelsFile)
        val levels =
            if (storedLevels.isNotEmpty() || !wav.exists() || wav.length() <= WavCodec.HEADER_BYTES) {
                storedLevels
            } else {
                WavCodec.levels(wav).also { LevelTrack.write(levelsFile, it) }
            }
        val status = if (recovered) TapeStatus.RECOVERED else TapeStatus.SAVED
        val note =
            if (recovered) {
                "Recovered after an interruption — nothing past the last 5-second flush was lost."
            } else {
                null
            }
        dao.upsertTape(
            entity.copy(
                durationMs = duration,
                status = status.name,
                audioPath = wav.absolutePath,
                chunkDir = null,
                waveformCsv = LevelTrack.toCsv(WaveformMath.downsample(levels, PREVIEW_WAVEFORM_BUCKETS)),
                note = note,
            ),
        )
        chunkDir.deleteRecursively()
        dao.tape(id)?.toDomain()
    }

    /** Finds tapes left in RECORDING state by a killed process and stitches what was flushed. */
    suspend fun recoverInterrupted(excludeTapeIds: Set<Long> = emptySet()): List<Long> = withContext(io) {
        dao.tapesWithStatus(TapeStatus.RECORDING.name)
            .filter { it.id !in excludeTapeIds }
            .mapNotNull { t ->
                val hasAudio = t.chunkDir?.let { WavCodec.chunkFiles(File(it)).isNotEmpty() } == true
                if (hasAudio) {
                    finalizeRecording(t.id, recovered = true)?.id
                } else {
                    dao.deleteTape(t.id)
                    null
                }
            }
    }

    suspend fun setStatus(id: Long, status: TapeStatus, note: String? = null) =
        withContext(io) { dao.updateStatus(id, status.name, note) }

    suspend fun saveTranscript(tapeId: Long, segments: List<TranscriptSegment>, engineLabel: String) = withContext(io) {
        dao.replaceSegments(
            tapeId,
            segments.map { seg ->
                SegmentEntity(
                    tapeId = tapeId,
                    startMs = seg.startMs,
                    endMs = seg.endMs,
                    text = seg.text.trim(),
                )
            },
        )
        val entity = dao.tape(tapeId) ?: return@withContext
        dao.upsertTape(entity.copy(status = TapeStatus.TRANSCRIBED.name, engineLabel = engineLabel, note = null))
    }

    suspend fun addBookmark(tapeId: Long, positionMs: Long, label: String): Long = withContext(io) {
        val clean = label.trim().ifBlank { "Bookmark" }
        dao.insertBookmark(BookmarkEntity(tapeId = tapeId, positionMs = positionMs, label = clean))
    }

    suspend fun deleteBookmark(id: Long) = withContext(io) { dao.deleteBookmark(id) }
}
