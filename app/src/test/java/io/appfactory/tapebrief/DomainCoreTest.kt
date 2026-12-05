package io.appfactory.tapebrief

import io.appfactory.tapebrief.domain.audio.ChunkedPcmWriter
import io.appfactory.tapebrief.domain.audio.SilenceSkipper
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.brief.DueDateParser
import io.appfactory.tapebrief.domain.brief.OnDeviceBriefEngine
import io.appfactory.tapebrief.domain.demo.DemoScript
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.export.ExportFormat
import io.appfactory.tapebrief.domain.export.IcsExporter
import io.appfactory.tapebrief.domain.export.TranscriptExporter
import io.appfactory.tapebrief.domain.model.ActionItem
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.SilenceSpan
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.model.TapeTranscript
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import io.appfactory.tapebrief.domain.search.SemanticVault
import io.appfactory.tapebrief.domain.stt.EngineFamily
import io.appfactory.tapebrief.domain.stt.RamTier
import io.appfactory.tapebrief.domain.stt.RamTierAdvisor
import io.appfactory.tapebrief.domain.time.TimeCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset

class DomainCoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun timeCodes_formatsAndParsesCitations() {
        assertEquals("00:00", TimeCodes.clock(0L))
        assertEquals("01:05", TimeCodes.clock(65_000L))
        assertEquals("1:01:01", TimeCodes.clock(3_661_000L))
        assertEquals("00:00:00", TimeCodes.live(0L))
        assertEquals("01:01:01", TimeCodes.live(3_661_000L))
        assertEquals("00:00:01,234", TimeCodes.srt(1_234L))
        assertEquals("01:01:01,005", TimeCodes.srt(3_661_005L))
        assertEquals("[01:05]", TimeCodes.citation(65_000L))
        assertEquals("45 s", TimeCodes.duration(45_000L))
        assertEquals("3 min 20 s", TimeCodes.duration(200_000L))
        assertEquals("1 h 04 min", TimeCodes.duration(3_840_000L))
        assertEquals(65_000L, TimeCodes.parseCitation("[01:05]"))
        assertEquals(3_661_000L, TimeCodes.parseCitation("[1:01:01]"))
        assertNull(TimeCodes.parseCitation("not-a-timecode"))
    }

    @Test
    fun waveformMath_and_silenceSkipper() {
        assertEquals(0f, WaveformMath.level(shortArrayOf()), 0.0001f)
        assertEquals(0f, WaveformMath.level(ShortArray(100)), 0.0001f)
        val loud = WaveformMath.level(ShortArray(160) { 12_000 })
        assertTrue(loud > 0.5f && loud <= 1.0f)

        val raw = listOf(0.1f, 0.9f, 0.2f, 0.3f, 0.8f, 0.1f)
        assertEquals(emptyList<Float>(), WaveformMath.downsample(emptyList(), 4))
        assertEquals(raw, WaveformMath.downsample(raw, 8))
        val down = WaveformMath.downsample(raw, 3)
        assertEquals(3, down.size)
        assertEquals(0.9f, down[0], 0.0001f)

        val stream = List(10) { 0.6f } + List(20) { 0.01f } + List(10) { 0.6f }
        val silences = WaveformMath.detectSilence(stream)
        assertEquals(listOf(SilenceSpan(1_250L, 2_750L)), silences)

        val audible = WaveformMath.audibleWindows(silences, durationMs = 4_000L, maxWindowMs = 1_000L)
        assertEquals(
            listOf(
                SilenceSpan(0L, 1_000L),
                SilenceSpan(1_000L, 1_250L),
                SilenceSpan(2_750L, 3_750L),
                SilenceSpan(3_750L, 4_000L),
            ),
            audible,
        )
        assertEquals(2_750L, SilenceSkipper.skipTarget(1_500L, silences))
        assertNull(SilenceSkipper.skipTarget(500L, silences))
        assertEquals(1_500L, SilenceSkipper.savedMs(silences))
    }

    @Test
    fun wavCodec_and_chunkedPcmWriter_stitchAndReadWindow() {
        val chunkDir = tempFolder.newFolder("chunks")
        val outWav = File(tempFolder.root, "stitched.wav")
        val writer = ChunkedPcmWriter(chunkDir = chunkDir, chunkMs = 500L)

        val totalSamples = WaveformMath.SAMPLE_RATE * 11 / 2
        val samples =
            ShortArray(totalSamples) { i ->
                if (i in (WaveformMath.SAMPLE_RATE * 2) until (WaveformMath.SAMPLE_RATE * 4)) 6_000 else 0
            }
        writer.write(samples)
        writer.flush()
        writer.close()

        assertEquals(11, WavCodec.chunkFiles(chunkDir).size)
        assertEquals(5_500L, writer.elapsedMs)

        val stitchedMs = WavCodec.stitch(chunkDir, outWav)
        assertEquals(5_500L, stitchedMs)
        assertTrue(outWav.exists())
        assertEquals(WavCodec.HEADER_BYTES + totalSamples * 2L, outWav.length())

        val window = WavCodec.readWindow(outWav, 2_000L, 2_500L)
        assertEquals(8_000, window.size)
        assertTrue(window.all { it == 6_000.toShort() })

        val levels = WavCodec.levels(outWav)
        assertEquals(55, levels.size)
        assertTrue(levels[5] < 0.01f)
        assertTrue(levels[25] > 0.4f)
    }

    @Test
    fun dueDateParser_relativeAndCalendarDates() {
        val monday = LocalDate.of(2026, 3, 2)
        val wednesday = LocalDate.of(2026, 3, 4)

        assertEquals(LocalDate.of(2026, 3, 3), DueDateParser.parse("Send checklist by tomorrow", monday))
        assertEquals(LocalDate.of(2026, 3, 6), DueDateParser.parse("Confirm budget by end of the week", monday))
        assertEquals(LocalDate.of(2026, 3, 5), DueDateParser.parse("Follow up in 3 days", monday))
        assertEquals(LocalDate.of(2026, 3, 13), DueDateParser.parse("Problem set is due next Friday", wednesday))
        assertEquals(LocalDate.of(2026, 3, 14), DueDateParser.parse("Submit outline by March 14th", monday))
        assertEquals(LocalDate.of(2026, 3, 14), DueDateParser.parse("Deliver by 14th of March", monday))
    }

    @Test
    fun onDeviceBriefEngine_lectureAndMeeting() {
        val engine = OnDeviceBriefEngine(ZoneOffset.UTC)
        val now = LocalDate.of(2026, 3, 2).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

        val lectureBrief = engine.generate(scriptToTranscript(1L, DemoScripts.lecture, now), now)
        assertTrue(lectureBrief.executiveSummary.isNotEmpty())
        assertTrue(lectureBrief.actionItems.isNotEmpty())
        assertTrue(lectureBrief.chapters.size >= 2)
        val terms = lectureBrief.flashcards.map { it.term.lowercase() }
        assertTrue(terms.any { it.contains("opportunity cost") })
        assertTrue(terms.any { it.contains("monopoly") })

        val meetingBrief = engine.generate(scriptToTranscript(2L, DemoScripts.meeting, now), now)
        assertTrue(meetingBrief.executiveSummary.isNotEmpty())
        assertTrue(meetingBrief.chapters.size >= 2)
        val owners = meetingBrief.actionItems.mapNotNull { it.owner }.toSet()
        assertTrue("Priya" in owners)
        assertTrue("Marcus" in owners)
        assertTrue("Dana" in owners)
        assertTrue(meetingBrief.actionItems.any { it.dueEpochDay != null })
    }

    @Test
    fun exporters_markdownSrtTxtAndIcs() {
        val now = LocalDate.of(2026, 3, 2).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val transcript = scriptToTranscript(1L, DemoScripts.lecture, now)
        val brief = OnDeviceBriefEngine(ZoneOffset.UTC).generate(transcript, now)

        val md = TranscriptExporter.render(transcript, ExportFormat.MARKDOWN, brief, ZoneOffset.UTC)
        assertTrue(md.contains("## Executive summary"))
        assertTrue(md.contains("## Action items"))
        assertTrue(md.contains("## Chapters"))
        assertTrue(md.contains("## Key definitions"))
        assertTrue(md.contains("## Transcript"))
        assertTrue(md.contains("[00:01]"))

        val srt = TranscriptExporter.render(transcript, ExportFormat.SRT)
        assertTrue(srt.startsWith("1\n") || srt.startsWith("1\r\n"))
        assertTrue(srt.contains("00:00:01,500 --> 00:00:05,700"))

        val txt = TranscriptExporter.render(transcript, ExportFormat.TXT)
        assertTrue(txt.contains(DemoScripts.lecture.title))
        assertTrue(txt.contains("[00:01]"))

        val longItem =
            ActionItem(
                text = "Review release notes, sign off; verify offline crash recovery across long lecture sessions",
                owner = "Priya",
                dueEpochDay = LocalDate.of(2026, 3, 3).toEpochDay(),
                sourceMs = 13_600L,
            )
        val ics = IcsExporter.render("Sync, Q1; Launch", listOf(longItem), now, LocalDate.of(2026, 3, 2))
        assertTrue(ics.contains("\r\n"))
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
        assertTrue(ics.contains("\\,"))
        assertTrue(ics.contains("\\;"))
        val physicalLines = ics.split("\r\n").filter { it.isNotEmpty() }
        assertTrue(physicalLines.all { it.toByteArray(Charsets.UTF_8).size <= 75 })
    }

    @Test
    fun semanticVault_indexesDemoScriptsAndAnswersConceptQueries() {
        val now = 1_772_409_600_000L
        val corpus =
            DemoScripts.all.mapIndexed { idx, script ->
                scriptToTranscript(idx + 1L, script, now)
            }
        val vault = SemanticVault().apply { index(corpus) }
        assertTrue(vault.size > 0)

        val answer = vault.answer("What did the professor say about midterm grading?")
        assertTrue(answer.citations.isNotEmpty())
        assertEquals(1L, answer.citations.first().tapeId)
        assertEquals(DemoScripts.lecture.title, answer.citations.first().tapeTitle)
        assertTrue(Regex("\\[\\d{2}:\\d{2}]").containsMatchIn(answer.answer))

        val conceptHits = vault.search("midterm score weight")
        assertTrue(conceptHits.isNotEmpty())
        assertEquals(1L, conceptHits.first().tapeId)
        assertTrue(TimeCodes.citation(conceptHits.first().startMs).matches(Regex("\\[\\d{2}:\\d{2}]")))
    }

    @Test
    fun ramTierAdvisor_tiersAndRecommendations() {
        assertEquals(RamTier.LOW, RamTierAdvisor.tierFor(2_048L))
        assertEquals(RamTier.MID, RamTierAdvisor.tierFor(4_096L))
        assertEquals(RamTier.HIGH, RamTierAdvisor.tierFor(8_192L))

        assertEquals("vosk-small-en-us-0.15", RamTierAdvisor.recommend(2_048L)?.id)
        assertEquals("vosk-en-us-0.22-lgraph", RamTierAdvisor.recommend(4_096L)?.id)
        assertEquals("vosk-en-us-0.22-lgraph", RamTierAdvisor.recommend(8_192L)?.id)
        assertEquals("whisper-small-en", RamTierAdvisor.recommend(8_192L, family = EngineFamily.WHISPER)?.id)
    }

    @Test
    fun dueDateParser_and_wavCodec_handleExtremeInputsWithoutCrash() {
        val base = LocalDate.of(2026, 3, 1)
        val clampedDays = DueDateParser.parse("due in 99999999 days", base)
        val clampedWeeks = DueDateParser.parse("due in 99999999 weeks", base)
        assertNotNull(clampedDays)
        assertNotNull(clampedWeeks)
        assertTrue(clampedDays!! <= base.plusDays(3_650))
        assertTrue(clampedWeeks!! <= base.plusWeeks(520))

        assertTrue(WaveformMath.msToByteOffset(Long.MAX_VALUE) >= 0L)
        assertEquals(0L, WaveformMath.msToByteOffset(-500L))

        val missing = File(tempFolder.root, "missing.wav")
        assertEquals(0, WavCodec.readWindow(missing, 0L, 1_000L).size)
        val truncated = tempFolder.newFile("short.wav").apply { writeBytes(ByteArray(12)) }
        assertEquals(0, WavCodec.readWindow(truncated, 0L, 1_000L).size)
    }

    private fun scriptToTranscript(tapeId: Long, script: DemoScript, createdAtMillis: Long): TapeTranscript {
        val tape =
            Tape(
                id = tapeId,
                title = script.title,
                kind = script.kind,
                status = TapeStatus.TRANSCRIBED,
                createdAtMillis = createdAtMillis,
                durationMs = script.durationMs,
                audioPath = null,
                isDemo = true,
            )
        val segments =
            script.lines.mapIndexed { index, line ->
                TranscriptSegment(
                    id = tapeId * 100L + index,
                    tapeId = tapeId,
                    startMs = line.offsetMs,
                    endMs = line.offsetMs + line.durationMs,
                    text = line.text,
                )
            }
        val bookmarks =
            script.bookmarks.mapIndexed { index, bm ->
                Bookmark(id = tapeId * 100L + index, tapeId = tapeId, positionMs = bm.positionMs, label = bm.label)
            }
        return TapeTranscript(tape = tape, segments = segments, bookmarks = bookmarks)
    }
}
