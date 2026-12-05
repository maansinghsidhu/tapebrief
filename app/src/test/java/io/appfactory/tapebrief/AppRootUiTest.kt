package io.appfactory.tapebrief

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.printToString
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.AppRoot
import io.appfactory.tapebrief.ui.theme.TapeBriefTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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
        }
        File(context.filesDir, "tapes").deleteRecursively()
    }

    @After
    fun tearDown() {
        container.tapePlayer.release()
        runBlocking(Dispatchers.IO) {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.database.clearAllTables()
        }
    }

    @Test
    fun appRoot_emptyDeck_loadsDemoGeneratesBriefAndNavigatesTabs() {
        composeRule.setContent {
            TapeBriefTheme {
                AppRoot(container = container)
            }
        }

        assertEmptyDeckVisible()
        loadDemoLectureAndGenerateBrief()
        navigateToDeckIfCompact()
        assertVaultAndSettingsTabs()
    }

    private fun assertEmptyDeckVisible() {
        composeRule.onNodeWithText("TapeBrief").assertIsDisplayed()
        composeRule.onNodeWithText("Nothing listens unless you press REC.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Record memo or lecture").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Load demo lecture & meeting").performScrollTo().assertIsDisplayed()
    }

    private fun loadDemoLectureAndGenerateBrief() {
        composeRule.onNodeWithText("Load demo lecture & meeting").performScrollTo().performClick()
        waitForText("ECON 101", substring = true)
        composeRule.onAllNodesWithText("ECON 101", substring = true).onFirst().assertIsDisplayed()

        waitForText("Good morning", substring = true)
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Opportunity cost", substring = true))
        composeRule.onNodeWithText("Opportunity cost", substring = true).performClick()

        composeRule.onNodeWithText("Brief", substring = true).performClick()
        composeRule.onNodeWithText("Enable Pro Preview", substring = true).performScrollTo().performClick()

        waitForText("Generate Brief")
        composeRule.onNodeWithText("Generate Brief").performClick()

        waitForText("Regenerate")
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Executive summary"))
        composeRule.onNodeWithText("Executive summary").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Action items"))
        composeRule.onNodeWithText("Action items").assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Copy Anki TSV"))
        composeRule.onNodeWithText("Copy Anki TSV").performClick()
        waitForText("flashcards (Anki TSV)", substring = true)
    }

    private fun navigateToDeckIfCompact() {
        val backNodes = composeRule.onAllNodesWithContentDescription("Back to Deck").fetchSemanticsNodes()
        if (backNodes.isNotEmpty()) {
            composeRule.onAllNodesWithContentDescription("Back to Deck").onFirst().performClick()
        }
    }

    private fun assertVaultAndSettingsTabs() {
        composeRule.onNodeWithText("Vault").performClick()
        waitForText("Voice Vault")
        composeRule.onNodeWithText("Voice Vault").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        waitForText("Studio Settings")
        composeRule.onNodeWithText("Studio Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Plan & Studio Tier").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Offline Speech Model Hub").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Material You dynamic colors").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Studio Daylight").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Distribution:", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(5_000L)
        waitForNoText("Brief generated", "Pro Preview enabled", "Demo lecture", "Anki TSV")
        composeRule.onNodeWithText("Developer / Preview").performScrollTo().performClick()
        waitForText("Pro Studio Preview")
        composeRule.onNodeWithText("Pro Studio Preview").performScrollTo().assertIsDisplayed()
    }

    private fun waitForNoText(vararg substrings: String) {
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            substrings.all { text ->
                composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty()
            }
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        runCatching {
            composeRule.waitUntil(timeoutMillis = 15_000L) {
                composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
            }
        }.onFailure { err ->
            val tree = runCatching { composeRule.onRoot().printToString() }.getOrDefault("<unavailable>")
            throw AssertionError("Timed out waiting for text '$text' (substring=$substring)\n$tree", err)
        }
    }
}
