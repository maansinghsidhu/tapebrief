package io.appfactory.tapebrief

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import io.appfactory.tapebrief.data.local.BookmarkEntity
import io.appfactory.tapebrief.data.local.BriefEntity
import io.appfactory.tapebrief.data.local.SegmentEntity
import io.appfactory.tapebrief.data.local.TapeDatabase
import io.appfactory.tapebrief.data.local.TapeEntity
import io.appfactory.tapebrief.data.repository.StudioBackupRepository
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.platform.PlatformProviders
import io.appfactory.tapebrief.ui.AppRoot
import io.appfactory.tapebrief.ui.theme.TapeBriefTheme
import io.appfactory.tapebrief.ui.viewmodels.SettingsViewModel
import io.appfactory.tapebrief.ui.viewmodels.StudioViewModelFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File

@RunWith(RobolectricTestRunner::class)
class AuthAndSubscriptionFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        runCatching {
            WorkManagerTestInitHelper.initializeTestWorkManager(
                context,
                Configuration.Builder().build(),
            )
        }
        container = AppContainer(context)
        runBlocking(Dispatchers.IO) {
            container.database.clearAllTables()
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.accountAuthRepository.signOut()
        }
        File(context.filesDir, "tapes").deleteRecursively()
        container.tapeFiles.exportDir(context.cacheDir).deleteRecursively()
    }

    @After
    fun tearDown() {
        container.tapePlayer.release()
        runBlocking(Dispatchers.IO) {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.accountAuthRepository.signOut()
            container.database.clearAllTables()
        }
        container.tapeFiles.exportDir(context.cacheDir).deleteRecursively()
    }

    @Test
    fun studioBackupRepository_roundTripDeduplicatesAndEnforcesMaxBytes() = runBlocking {
        val db = TapeDatabase.inMemory(context)
        try {
            val dao = db.tapeDao()
            val backupRepo = StudioBackupRepository(database = db)
            seedSampleStudioTapes(dao)

            val fullBackup = backupRepo.buildJsonBackup(maxBytes = null).getOrThrow()
            val (rawJson, exportedCount) = fullBackup
            assertEquals(2, exportedCount)

            val oneTapeBudget = rawJson.toByteArray(Charsets.UTF_8).size - 20
            val trimmedBackup = backupRepo.buildJsonBackup(maxBytes = oneTapeBudget).getOrThrow()
            assertEquals(1, trimmedBackup.second)
            assertTrue(trimmedBackup.first.toByteArray(Charsets.UTF_8).size <= oneTapeBudget)

            val tooSmall = backupRepo.buildJsonBackup(maxBytes = 16)
            assertTrue(tooSmall.isFailure)

            db.clearAllTables()
            assertTrue(dao.allTapes().isEmpty())

            val restoredFirst = backupRepo.restoreFromJson(rawJson).getOrThrow()
            assertEquals(2, restoredFirst)
            assertRestoredStudioData(dao)

            val restoredSecond = backupRepo.restoreFromJson(rawJson).getOrThrow()
            assertEquals(0, restoredSecond)
            assertEquals(2, dao.allTapes().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun accountAuthRepository_deleteAccountRunsCloudCleanupBeforeSignOut() = runBlocking {
        val authRepo = PlatformProviders.createAccountAuthRepository(context)
        val signInResult = authRepo.signIn(null)
        assertTrue(signInResult.isSuccess)
        assertTrue(authRepo.accountState.value is AccountState.SignedIn)

        var failedCleanupUid = ""
        val failedDelete =
            authRepo.deleteAccount { uid ->
                failedCleanupUid = uid
                Result.failure(IllegalStateException("Simulated cloud cleanup failure"))
            }
        assertTrue(failedDelete.isFailure)
        assertTrue(failedCleanupUid.isNotBlank())
        assertTrue(authRepo.accountState.value is AccountState.SignedIn)

        var wasSignedInDuringCleanup = false
        val successDelete =
            authRepo.deleteAccount { uid ->
                wasSignedInDuringCleanup = authRepo.accountState.value is AccountState.SignedIn
                assertEquals(failedCleanupUid, uid)
                Result.success(Unit)
            }
        assertTrue(successDelete.isSuccess)
        assertTrue(wasSignedInDuringCleanup)
        assertEquals(AccountState.SignedOut, authRepo.accountState.value)
    }

    @Test
    fun settingsViewModel_tierToggleRestoreSyncBackupAndCacheFlow() {
        val store = ViewModelStore()
        val factory = StudioViewModelFactory(container)
        val viewModel = ViewModelProvider(store, factory)[SettingsViewModel::class.java]
        val collectorScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        collectorScope.launch { viewModel.uiState.collect {} }

        try {
            waitUntil { viewModel.uiState.value.tier == AppTier.FREE }

            viewModel.setPreviewTier(AppTier.PRO)
            waitUntil { viewModel.uiState.value.tier == AppTier.PRO }

            viewModel.restorePurchases()
            waitUntil { viewModel.uiState.value.message == "Pro Studio access confirmed." }
            viewModel.consumeMessage()

            viewModel.setPreviewTier(AppTier.FREE)
            waitUntil { viewModel.uiState.value.tier == AppTier.FREE }

            viewModel.restorePurchases()
            waitUntil {
                viewModel.uiState.value.message?.contains("No active Play purchase found") == true
            }
            viewModel.consumeMessage()
            waitUntil { viewModel.uiState.value.message == null }

            viewModel.syncNow()
            waitUntil {
                !viewModel.uiState.value.isSyncBusy && viewModel.uiState.value.message != null
            }
            if (DistributionInfo.IS_FOSS) {
                assertTrue(viewModel.uiState.value.message?.contains("FOSS") == true)
            }
            viewModel.consumeMessage()
            waitUntil { viewModel.uiState.value.message == null }

            viewModel.exportLocalBackup()
            waitUntil {
                viewModel.uiState.value.message == "Prepared TapeBrief JSON backup for export."
            }
            val exportDir = container.tapeFiles.exportDir(context.cacheDir)
            assertTrue(exportDir.listFiles().orEmpty().isNotEmpty())
            viewModel.consumeMessage()
            waitUntil { viewModel.uiState.value.message == null }

            viewModel.clearTemporaryCache()
            waitUntil { viewModel.uiState.value.message?.startsWith("Cleared ") == true }
            assertTrue(exportDir.listFiles().orEmpty().isEmpty())
            viewModel.consumeMessage()
            waitUntil { viewModel.uiState.value.message == null }

            viewModel.clearTemporaryCache()
            waitUntil { viewModel.uiState.value.message == "Export cache is already clean." }
        } finally {
            collectorScope.cancel()
            store.clear()
        }
    }

    @Test
    fun settingsScreen_navigatesToSubscriptionTogglesPreviewAndOpensPrivacyPolicy() {
        composeRule.setContent {
            TapeBriefTheme {
                AppRoot(container = container)
            }
        }

        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Studio Settings")

        composeRule.onNodeWithText("Compare Tiers & Manage Plan").performScrollTo().performClick()
        waitForText("Plan & Studio Tier")

        composeRule.onNodeWithText("Free vs. Pro Studio").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Annual Studio").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Restore Purchases").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("FREE TIER").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Try Pro Studio Preview (Free)").performScrollTo().performClick()
        waitForText("PRO ACTIVE")
        composeRule.onNodeWithText("Switch Back to Free Tier").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Switch Back to Free Tier").performScrollTo().performClick()
        waitForText("FREE TIER")

        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        waitForText("On-Device Audio & Transcription")
        composeRule.onNodeWithText("On-Device Audio & Transcription").assertIsDisplayed()

        composeRule.onNodeWithText("Close").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("On-Device Audio & Transcription").fetchSemanticsNodes().isEmpty()
        }
    }

    private suspend fun seedSampleStudioTapes(dao: io.appfactory.tapebrief.data.local.TapeDao) {
        val firstId =
            dao.insertTape(
                TapeEntity(
                    title = "Design Review",
                    kind = TapeKind.MEETING.name,
                    status = TapeStatus.TRANSCRIBED.name,
                    createdAtMillis = 1_772_410_000_000L,
                    durationMs = 45_000L,
                    audioPath = null,
                    chunkDir = null,
                    waveformCsv = "0.2,0.7,0.4",
                    engineLabel = "On-device Vosk",
                ),
            )
        dao.insertSegments(
            listOf(
                SegmentEntity(
                    tapeId = firstId,
                    startMs = 0L,
                    endMs = 4_000L,
                    text = "Ship the offline studio backup codec this week.",
                ),
            ),
        )
        dao.insertBookmark(BookmarkEntity(tapeId = firstId, positionMs = 1_200L, label = "Decision"))
        dao.upsertBrief(
            BriefEntity(
                tapeId = firstId,
                json = """{"executiveSummary":[{"text":"Ship backup","sourceMs":0}]}""",
                generatedAtMillis = 1_772_410_050_000L,
                pendingActions = 1,
            ),
        )

        val secondId =
            dao.insertTape(
                TapeEntity(
                    title = "Physics Seminar",
                    kind = TapeKind.LECTURE.name,
                    status = TapeStatus.TRANSCRIBED.name,
                    createdAtMillis = 1_772_409_000_000L,
                    durationMs = 30_000L,
                    audioPath = null,
                    chunkDir = null,
                ),
            )
        dao.insertSegments(
            listOf(
                SegmentEntity(
                    tapeId = secondId,
                    startMs = 0L,
                    endMs = 3_000L,
                    text = "Conservation of momentum holds in closed systems.",
                ),
            ),
        )
    }

    private suspend fun assertRestoredStudioData(dao: io.appfactory.tapebrief.data.local.TapeDao) {
        val tapes = dao.allTapes()
        assertEquals(2, tapes.size)
        val design = tapes.first { it.title == "Design Review" }
        assertEquals(TapeStatus.TRANSCRIBED.name, design.status)
        assertEquals("0.2,0.7,0.4", design.waveformCsv)
        assertEquals(1, dao.segments(design.id).size)
        assertEquals(listOf("Decision"), dao.bookmarks(design.id).map { it.label })
        assertEquals(1, dao.brief(design.id)?.pendingActions)
    }

    private fun waitUntil(timeoutMs: Long = 8_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition()) {
            check(System.currentTimeMillis() < deadline) { "Timed out waiting for ViewModel state." }
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(15L)
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
