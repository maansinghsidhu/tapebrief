package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

/** Primary read/management repository for tapes, segments, and bookmarks. */
class TapeRepository(
    private val dao: TapeDao,
    private val files: TapeFiles,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    fun observeTapes(): Flow<List<Tape>> = dao.observeTapes().map { list -> list.map { it.toDomain() } }

    fun observeTape(id: Long): Flow<Tape?> = dao.observeTape(id).map { it?.toDomain() }

    fun observeSegments(tapeId: Long): Flow<List<TranscriptSegment>> =
        dao.observeSegments(tapeId).map { list -> list.map { it.toDomain() } }

    fun observeBookmarks(tapeId: Long): Flow<List<Bookmark>> =
        dao.observeBookmarks(tapeId).map { list -> list.map { it.toDomain() } }

    suspend fun tape(id: Long): Tape? = withContext(io) { dao.tape(id)?.toDomain() }

    suspend fun transcript(id: Long): TapeTranscript? = withContext(io) {
        val tape = dao.tape(id)?.toDomain() ?: return@withContext null
        TapeTranscript(
            tape = tape,
            segments = dao.segments(id).map { it.toDomain() },
            bookmarks = dao.bookmarks(id).map { it.toDomain() },
        )
    }

    suspend fun rename(id: Long, title: String) =
        withContext(io) { dao.rename(id, title.trim().ifBlank { "Untitled tape" }) }

    suspend fun delete(id: Long) = withContext(io) {
        val entity = dao.tape(id)
        dao.deleteTape(id)
        entity?.audioPath?.let { files.deleteTapeDir(File(it).parentFile) }
    }

    fun levelsFor(tape: Tape): List<Float> {
        val dir = tape.audioPath?.let { File(it).parentFile } ?: return emptyList()
        return LevelTrack.read(files.levelsFile(dir))
    }
}
