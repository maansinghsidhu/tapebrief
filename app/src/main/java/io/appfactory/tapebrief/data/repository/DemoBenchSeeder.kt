package io.appfactory.tapebrief.data.repository

import io.appfactory.tapebrief.data.files.LevelTrack
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.BookmarkEntity
import io.appfactory.tapebrief.data.local.SegmentEntity
import io.appfactory.tapebrief.data.local.TapeDao
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoAudioSynth
import io.appfactory.tapebrief.domain.demo.DemoScript
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.TapeStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Seeds the built-in lecture, meeting, and memo demo bench idempotently. */
class DemoBenchSeeder(
    private val dao: TapeDao,
    private val files: TapeFiles,
    private val clock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun loadDemoBench(scripts: List<DemoScript> = DemoScripts.all): List<Long> = withContext(io) {
        scripts.mapIndexed { index, script ->
            dao.tapeByDemoKey(script.key)?.id ?: seedDemo(script, clock() - (index + 1) * DEMO_SPACING_MS)
        }
    }

    private suspend fun seedDemo(script: DemoScript, createdAt: Long): Long {
        val dir = files.newTapeDir(createdAt)
        val wav = files.audioFile(dir)
        val samples = ShortArray((script.durationMs * WaveformMath.SAMPLE_RATE / 1_000L).toInt())
        DemoAudioSynth(script).read(samples)
        WavCodec.writeWav(samples, wav)
        val frame = (WaveformMath.SAMPLE_RATE * WaveformMath.LEVEL_FRAME_MS / 1_000L).toInt()
        val levels =
            (samples.indices step frame).map { start ->
                val chunk = samples.copyOfRange(start, minOf(samples.size, start + frame))
                WaveformMath.level(chunk)
            }
        LevelTrack.write(files.levelsFile(dir), levels)
        val id =
            dao.insertTape(
                TapeEntity(
                    title = script.title,
                    kind = script.kind.name,
                    status = TapeStatus.TRANSCRIBED.name,
                    createdAtMillis = createdAt,
                    durationMs = script.durationMs,
                    audioPath = wav.absolutePath,
                    chunkDir = null,
                    isDemo = true,
                    waveformCsv = LevelTrack.toCsv(WaveformMath.downsample(levels, PREVIEW_WAVEFORM_BUCKETS)),
                    engineLabel = "Demo bench transcript",
                    demoKey = script.key,
                ),
            )
        dao.insertSegments(
            script.lines.map { line ->
                SegmentEntity(
                    tapeId = id,
                    startMs = line.offsetMs,
                    endMs = line.offsetMs + line.durationMs,
                    text = line.text,
                )
            },
        )
        script.bookmarks.forEach { bm ->
            dao.insertBookmark(BookmarkEntity(tapeId = id, positionMs = bm.positionMs, label = bm.label))
        }
        return id
    }

    private companion object {
        const val DEMO_SPACING_MS = 3_600_000L
    }
}
