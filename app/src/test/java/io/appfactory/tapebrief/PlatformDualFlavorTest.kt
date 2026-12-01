package io.appfactory.tapebrief

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.tapebrief.domain.audio.WavCodec
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.demo.DemoAudioSynth
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.stt.ModelCatalog
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.EntitlementSource
import io.appfactory.tapebrief.platform.LocalPreviewEntitlementRepository
import io.appfactory.tapebrief.platform.PlatformProviders
import io.appfactory.tapebrief.platform.recorder.RecordingSession
import io.appfactory.tapebrief.platform.stt.DemoBenchEngine
import io.appfactory.tapebrief.platform.stt.ModelStore
import io.appfactory.tapebrief.platform.stt.TranscriptionJob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PlatformDualFlavorTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun localPreviewEntitlementRepository_togglesAndPersists() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val repo = LocalPreviewEntitlementRepository(context, scope)
            repo.refreshEntitlements()
            assertEquals(AppTier.FREE, repo.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)

            repo.setPreviewTier(AppTier.PRO)
            assertEquals(AppTier.PRO, repo.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)

            val reloaded = LocalPreviewEntitlementRepository(context, scope)
            reloaded.refreshEntitlements()
            assertEquals(AppTier.PRO, reloaded.tier.value)
            assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, reloaded.source.value)

            reloaded.setPreviewTier(AppTier.FREE)
            assertEquals(AppTier.FREE, reloaded.tier.value)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun accountAuthRepository_signInAndSignOutSucceedInPreview() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authRepo = PlatformProviders.createAccountAuthRepository(context)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)

        val result = authRepo.signIn(null)
        assertTrue(result.isSuccess)
        val signedIn = authRepo.accountState.value as AccountState.SignedIn
        assertTrue(signedIn.isPreviewSession)
        assertTrue(signedIn.uid.isNotBlank())
        assertTrue(signedIn.provider.isNotBlank())

        authRepo.signOut()
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun modelStore_installsResolvesVoskAndWhisperPathsAndDeletes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = ModelStore(context)
        val voskSpec = ModelCatalog.byId("vosk-small-en-us-0.15")!!
        val whisperSpec = ModelCatalog.byId("whisper-base-en")!!

        assertFalse(store.isInstalled(voskSpec))
        assertNull(store.modelPath(voskSpec))

        store.partFile(voskSpec).apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(128) { 1 })
        }
        assertEquals(128L, store.partialBytes(voskSpec))

        val nestedVosk = File(store.dir(voskSpec), "vosk-model-small-en-us-0.15")
        File(nestedVosk, "am").mkdirs()
        File(nestedVosk, "am/final.mdl").writeBytes(ByteArray(64) { 2 })
        store.markInstalled(voskSpec)

        assertTrue(store.isInstalled(voskSpec))
        assertTrue(voskSpec in store.installed())
        assertEquals(nestedVosk.absolutePath, store.modelPath(voskSpec)?.absolutePath)

        val whisperBin = File(store.dir(whisperSpec), "ggml-base.en.bin").apply {
            parentFile?.mkdirs()
            writeBytes(ByteArray(256) { 3 })
        }
        store.markInstalled(whisperSpec)
        assertEquals(whisperBin.absolutePath, store.modelPath(whisperSpec)?.absolutePath)
        assertTrue(store.usedBytes() >= 128L + 64L + 256L)

        store.delete(voskSpec)
        assertFalse(store.isInstalled(voskSpec))
        assertEquals(0L, store.partialBytes(voskSpec))
        assertNull(store.modelPath(voskSpec))
        store.delete(whisperSpec)
    }

    @Test
    fun demoBenchEngine_transcribesSynthesizedWav() = runBlocking {
        val script = DemoScripts.memo
        val samples = ShortArray((script.durationMs * WaveformMath.SAMPLE_RATE / 1_000L).toInt())
        DemoAudioSynth(script).read(samples)
        val wavFile = File(tempFolder.root, "memo.wav")
        WavCodec.writeWav(samples, wavFile)
        assertTrue(wavFile.exists())

        val engine = DemoBenchEngine()
        var progress = 0f
        val segments =
            engine.transcribe(
                TranscriptionJob(
                    wav = wavFile,
                    durationMs = script.durationMs,
                    silences = emptyList(),
                    demoKey = "${DemoBenchEngine.BENCH_PREFIX}${script.key}",
                ),
            ) { progress = it }

        assertEquals(1f, progress, 0.001f)
        assertEquals(script.lines.size, segments.size)
        assertEquals(script.lines.first().text, segments.first().text)
        assertNotNull(segments.lastOrNull())
    }

    @Test
    fun recordingSession_tracksLifecycleAndCapsLevelsAt120() {
        val session = RecordingSession()
        session.begin(tapeId = 7L, title = "Bio 101", kind = TapeKind.LECTURE, isBench = false)
        assertTrue(session.state.value.active)
        assertEquals(7L, session.state.value.tapeId)

        for (i in 1..150) {
            session.appendLevel((i % 10) / 10f, i * 100L)
        }
        assertEquals(120, session.state.value.recentLevels.size)
        assertEquals(15_000L, session.state.value.elapsedMs)
        assertEquals(0.1f, session.state.value.recentLevels.first(), 0.001f)
        assertEquals(0.0f, session.state.value.recentLevels.last(), 0.001f)

        session.setPaused(true)
        assertTrue(session.state.value.paused)

        session.updateMetadata("Bio 101 · Lab", TapeKind.MEETING)
        assertEquals("Bio 101 · Lab", session.state.value.title)
        assertEquals(TapeKind.MEETING, session.state.value.kind)

        session.addBookmark(Bookmark(id = 1L, tapeId = 7L, positionMs = 5_000L, label = "Quiz"))
        assertEquals(1, session.state.value.bookmarks.size)

        session.finish()
        assertFalse(session.state.value.active)
        assertNull(session.state.value.tapeId)
        assertTrue(session.state.value.recentLevels.isEmpty())
        assertTrue(session.state.value.bookmarks.isEmpty())
    }
}
