package io.appfactory.tapebrief

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.TapeDatabase
import io.appfactory.tapebrief.data.repository.BriefRepository
import io.appfactory.tapebrief.data.repository.DemoBenchSeeder
import io.appfactory.tapebrief.data.repository.RecordingStore
import io.appfactory.tapebrief.data.repository.StudioBackupCodec
import io.appfactory.tapebrief.data.repository.StudioBackupPayload
import io.appfactory.tapebrief.data.repository.StudioBackupRepository
import io.appfactory.tapebrief.data.repository.TapeBackupRecord
import io.appfactory.tapebrief.data.repository.TapeRepository
import io.appfactory.tapebrief.data.repository.VaultSearchRepository
import io.appfactory.tapebrief.domain.audio.ChunkedPcmWriter
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.brief.OnDeviceBriefEngine
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class TapeRepositoryAndStoreTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var db: TapeDatabase
    private lateinit var files: TapeFiles
    private lateinit var recordingStore: RecordingStore
    private lateinit var tapeRepository: TapeRepository
    private lateinit var vaultSearchRepository: VaultSearchRepository
    private lateinit var briefRepository: BriefRepository
    private lateinit var demoBenchSeeder: DemoBenchSeeder
    private var tick = 1_772_409_600_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = TapeDatabase.inMemory(context)
        files = TapeFiles(tempFolder.newFolder("tapes"))
        val clock = {
            tick += 1_000L
            tick
        }
        recordingStore = RecordingStore(dao = db.tapeDao(), files = files, clock = clock)
        tapeRepository = TapeRepository(dao = db.tapeDao(), files = files)
        vaultSearchRepository = VaultSearchRepository(dao = db.tapeDao())
        briefRepository =
            BriefRepository(
                dao = db.tapeDao(),
                tapeRepository = tapeRepository,
                briefGenerator = OnDeviceBriefEngine(ZoneOffset.UTC),
                clock = clock,
            )
        demoBenchSeeder = DemoBenchSeeder(dao = db.tapeDao(), files = files, clock = clock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun recordingStore_progressAndCrashRecovery() = runBlocking {
        val (idWithAudio, dirWithAudio) = recordingStore.createRecording(TapeKind.LECTURE, "Interrupted Lecture")
        recordingStore.updateProgress(idWithAudio, 2_000L, listOf(0.2f, 0.5f, 0.8f))
        val savedProgress = recordingStore.tapeEntity(idWithAudio)
        assertNotNull(savedProgress)
        assertEquals(2_000L, savedProgress?.durationMs)
        assertTrue(savedProgress?.waveformCsv?.isNotBlank() == true)

        val writer = ChunkedPcmWriter(files.chunkDir(dirWithAudio), chunkMs = 500L)
        writer.write(ShortArray(WaveformMath.SAMPLE_RATE) { 4_000 })
        writer.flush()
        writer.close()

        val (orphanId, _) = recordingStore.createRecording(TapeKind.MEMO, "Orphan Memo")

        val recovered = recordingStore.recoverInterrupted()
        assertEquals(listOf(idWithAudio), recovered)

        val recoveredTape = tapeRepository.tape(idWithAudio)
        assertNotNull(recoveredTape)
        assertEquals(TapeStatus.RECOVERED, recoveredTape?.status)
        assertTrue(recoveredTape?.durationMs == 1_000L)
        val wavFile = File(recoveredTape?.audioPath.orEmpty())
        assertTrue(wavFile.exists() && wavFile.length() > 44L)

        assertNull(recordingStore.tapeEntity(orphanId))
    }

    @Test
    fun tapeRepository_renameTranscriptBookmarksAndDelete() = runBlocking {
        val (id, tapeDir) = recordingStore.createRecording(TapeKind.MEMO, "Raw Memo")
        val writer = ChunkedPcmWriter(files.chunkDir(tapeDir), chunkMs = 500L)
        writer.write(ShortArray(WaveformMath.SAMPLE_RATE / 2) { 2_000 })
        writer.close()
        recordingStore.finalizeRecording(id)
        recordingStore.saveTranscript(
            id,
            listOf(TranscriptSegment(tapeId = id, startMs = 0L, endMs = 500L, text = "Hello studio.")),
            "TestEngine",
        )

        tapeRepository.rename(id, "  Renamed Memo  ")
        assertEquals("Renamed Memo", tapeRepository.tape(id)?.title)

        val bmId = recordingStore.addBookmark(id, 250L, "Key Note")
        val transcript = tapeRepository.transcript(id)
        assertNotNull(transcript)
        assertEquals(1, transcript?.segments?.size)
        assertEquals(listOf("Key Note"), transcript?.bookmarks?.map { it.label })

        recordingStore.deleteBookmark(bmId)
        assertTrue(tapeRepository.transcript(id)?.bookmarks.orEmpty().isEmpty())

        assertTrue(tapeDir.exists())
        tapeRepository.delete(id)
        assertNull(tapeRepository.tape(id))
        assertFalse(tapeDir.exists())
    }

    @Test
    fun vaultSearchRepository_searchesFtsAndBuildsCorpus() = runBlocking {
        val ids = demoBenchSeeder.loadDemoBench()
        assertEquals(3, ids.size)

        val hits = vaultSearchRepository.search("elasticity")
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.any { it.text.contains("elasticity", ignoreCase = true) })

        val corpus = vaultSearchRepository.vaultCorpus()
        assertEquals(3, corpus.size)
        assertTrue(corpus.all { it.segments.isNotEmpty() })
    }

    @Test
    fun briefRepository_generateAndToggleActionUpdatesCountsAndWidgetRows() = runBlocking {
        val ids = demoBenchSeeder.loadDemoBench()
        val meetingId = ids[1]
        val brief = briefRepository.generateBrief(meetingId)
        assertNotNull(brief)
        val totalActions = brief!!.actionItems.size
        assertTrue(totalActions > 0)
        assertEquals(totalActions, briefRepository.pendingActionCount())
        assertEquals(totalActions, briefRepository.widgetRows().first { it.id == meetingId }.pendingActions)

        briefRepository.toggleAction(meetingId, 0)
        val updated = briefRepository.observeBrief(meetingId).first()
        assertTrue(updated?.actionItems?.firstOrNull()?.done == true)
        assertEquals(totalActions - 1, briefRepository.pendingActionCount())
        assertEquals(totalActions - 1, briefRepository.widgetRows().first { it.id == meetingId }.pendingActions)
    }

    @Test
    fun demoBenchSeeder_loadDemoBenchIsIdempotent() = runBlocking {
        val firstIds = demoBenchSeeder.loadDemoBench()
        val secondIds = demoBenchSeeder.loadDemoBench()
        assertEquals(DemoScripts.all.size, firstIds.size)
        assertEquals(firstIds, secondIds)
        assertEquals(DemoScripts.all.size, db.tapeDao().allTapes().size)
    }

    @Test
    fun tapeFiles_and_recoverInterrupted_and_backupRestore_areCollisionAndBoundsSafe() = runBlocking {
        val dir1 = files.newTapeDir(12345L)
        val dir2 = files.newTapeDir(12345L)
        assertTrue(dir1.absolutePath != dir2.absolutePath)

        val (activeId, _) = recordingStore.createRecording(TapeKind.MEMO, "Active")
        val (staleId, _) = recordingStore.createRecording(TapeKind.MEMO, "Stale")
        recordingStore.recoverInterrupted(excludeTapeIds = setOf(activeId))
        assertNotNull(tapeRepository.tape(activeId))
        assertNull(tapeRepository.tape(staleId))

        val backupRepo = StudioBackupRepository(database = db)
        val extremePayload =
            StudioBackupPayload(
                exportedAtMs = 1_000L,
                tapes =
                listOf(
                    TapeBackupRecord(
                        title = "Restored",
                        kind = TapeKind.LECTURE.name,
                        status = TapeStatus.SAVED.name,
                        createdAtMillis = Long.MAX_VALUE,
                        durationMs = -500L,
                    ),
                ),
            )
        val count = backupRepo.restoreFromJson(StudioBackupCodec.encode(extremePayload)).getOrThrow()
        assertEquals(1, count)
        val restored = db.tapeDao().allTapes().first { it.title == "Restored" }
        assertTrue(restored.createdAtMillis in 0L..4_102_444_800_000L)
        assertEquals(0L, restored.durationMs)
    }
}
