package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.local.SegmentHit
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.domain.model.TapeTranscript
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Handles Room FTS full-text keyword search and Voice Vault corpus assembly. */
class VaultSearchRepository(private val dao: TapeDao, private val io: CoroutineDispatcher = Dispatchers.IO) {
    suspend fun search(query: String): List<SegmentHit> = withContext(io) {
        val match = buildFtsQuery(query) ?: return@withContext emptyList()
        runCatching { dao.search(match) }.getOrDefault(emptyList())
    }

    /** Every transcribed tape — the local Voice Vault corpus. */
    suspend fun vaultCorpus(): List<TapeTranscript> = withContext(io) {
        val segmentsByTape = dao.allSegments().groupBy { it.tapeId }
        dao.allTapes().mapNotNull { t ->
            val segs = segmentsByTape[t.id].orEmpty()
            if (segs.isEmpty()) null else TapeTranscript(t.toDomain(), segs.map { it.toDomain() })
        }
    }
}
