package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.local.BriefEntity
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.data.local.WidgetTapeRow
import io.appfactory.tapebrief.domain.brief.BriefGenerator
import io.appfactory.tapebrief.domain.model.LectureBrief
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Persists and updates Pro AI briefs, action items, and Glance widget projections. */
class BriefRepository(
    private val dao: TapeDao,
    private val tapeRepository: TapeRepository,
    private val briefGenerator: BriefGenerator,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun observeBrief(tapeId: Long): Flow<LectureBrief?> = dao.observeBrief(tapeId).map { it?.let(::decodeBrief) }

    suspend fun generateBrief(tapeId: Long): LectureBrief? = withContext(io) {
        val transcript = tapeRepository.transcript(tapeId) ?: return@withContext null
        if (transcript.segments.isEmpty()) return@withContext null
        val previous = dao.brief(tapeId)?.let(::decodeBrief)
        val fresh = briefGenerator.generate(transcript, clock())
        val merged =
            fresh.copy(
                actionItems =
                fresh.actionItems.map { item ->
                    val alreadyDone = previous?.actionItems?.any { it.text == item.text && it.done } == true
                    item.copy(done = alreadyDone)
                },
            )
        storeBrief(merged)
        merged
    }

    suspend fun toggleAction(tapeId: Long, index: Int) = withContext(io) {
        val brief = dao.brief(tapeId)?.let(::decodeBrief) ?: return@withContext
        val items = brief.actionItems.toMutableList()
        if (index !in items.indices) return@withContext
        items[index] = items[index].copy(done = !items[index].done)
        storeBrief(brief.copy(actionItems = items))
    }

    suspend fun widgetRows(limit: Int = 4): List<WidgetTapeRow> = withContext(io) { dao.widgetRows(limit) }

    suspend fun pendingActionCount(): Int = withContext(io) { dao.pendingActionCount() }

    suspend fun pendingActions(limit: Int = 4): List<Pair<String, String>> = withContext(io) {
        val collected = mutableListOf<Pair<String, String>>()
        for (tape in dao.allTapes()) {
            val brief = dao.brief(tape.id)?.let(::decodeBrief) ?: continue
            for (item in brief.actionItems) {
                if (!item.done) {
                    collected += item.text to tape.title
                    if (collected.size >= limit) return@withContext collected
                }
            }
        }
        collected
    }

    private suspend fun storeBrief(brief: LectureBrief) {
        dao.upsertBrief(
            BriefEntity(
                tapeId = brief.tapeId,
                json = json.encodeToString(LectureBrief.serializer(), brief),
                generatedAtMillis = brief.generatedAtMillis,
                pendingActions = brief.actionItems.count { !it.done },
            ),
        )
    }

    private fun decodeBrief(entity: BriefEntity): LectureBrief? =
        runCatching { json.decodeFromString(LectureBrief.serializer(), entity.json) }.getOrNull()
}
