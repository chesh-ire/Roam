package com.example.roam.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.roam.App
import com.example.roam.core.database.DatabaseDriverFactory
import com.example.roam.core.database.DesktopDatabaseDriverFactory
import com.example.roam.di.initKoin
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalTestApi::class)
class RoamNavigationTest {
    private var windowWidth by mutableStateOf(Compact)

    private val databaseDirectory = createTempDirectory("roam-nav-test").toFile()

    @BeforeTest
    fun setUp() {
        initKoin {
            modules(module {
                single<DatabaseDriverFactory> { DesktopDatabaseDriverFactory(databaseDirectory) }
            })
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        databaseDirectory.deleteRecursively()
    }

    @Test
    fun `every primary destination is reachable and becomes selected`() = runApp {
        assertOn(HOME)
        for ((label, message) in listOf(
            "Journal" to JOURNAL, "Collections" to COLLECTIONS, "Search" to SEARCH, "Home" to HOME,
            "Search" to SEARCH, "Journal" to JOURNAL,
        )) {
            tap(label)
            assertOn(message)
            onNode(hasText(label) and hasClickAction()).assertIsSelected()
        }
    }

    @Test
    fun `back from settings and capture returns to the originating destination`() = runApp {
        tap("Journal")
        tap("Settings")
        assertOn(SETTINGS)
        tap("Back")
        assertOn(JOURNAL)
        capture()
        assertOn(CAPTURE)
        tap("Back")
        assertOn(JOURNAL)
    }

    @Test
    fun `sidebar leaves screens opened on top and does not restore them`() = runApp(Wide) {
        tap("Settings")
        onNode(hasText("Settings") and hasClickAction()).assertIsSelected()
        tap("Home")
        assertOn(HOME)

        tap("Journal")
        capture()
        tap("Settings")
        capture()
        tap("Back")
        assertOn(SETTINGS)
        tap("Search")
        assertOn(SEARCH)
        tap("Journal")
        assertOn(JOURNAL)
    }

    @Test
    fun `medium window shows a rail that reaches every destination including settings`() = runApp(Medium) {
        assertOn(HOME)
        tap("Journal")
        assertOn(JOURNAL)
        onNode(hasText("Journal") and hasClickAction()).assertIsSelected()
        // Settings lives in the rail at this width, not behind a top-bar action.
        tap("Settings")
        assertOn(SETTINGS)
        tap("Back")
        assertOn(JOURNAL)
    }

    @Test
    fun `resizing across all three tiers keeps the back stack`() = runApp {
        tap("Journal")
        tap("Settings")
        windowWidth = Medium
        waitForIdle()
        assertOn(SETTINGS)
        windowWidth = Wide
        waitForIdle()
        assertOn(SETTINGS)
        windowWidth = Compact
        waitForIdle()
        assertOn(SETTINGS)
        tap("Back")
        assertOn(JOURNAL)
    }

    @Test
    fun `resizing between bottom bar and sidebar keeps the back stack`() = runApp {
        tap("Journal")
        tap("Settings")
        windowWidth = Wide
        waitForIdle()
        assertOn(SETTINGS)
        windowWidth = Compact
        waitForIdle()
        assertOn(SETTINGS)
        tap("Back")
        assertOn(JOURNAL)
    }

    private fun runApp(width: Dp = Compact, block: ComposeUiTest.() -> Unit) = runComposeUiTest {
        windowWidth = width
        setContent { Box(Modifier.requiredSize(windowWidth, 700.dp)) { App() } }
        block()
    }

    private fun ComposeUiTest.tap(label: String) {
        onNode(hasText(label) and hasClickAction()).click()
    }

    private fun ComposeUiTest.capture() {
        onNodeWithContentDescription("Capture").click()
    }

    // performClick() dispatches input on the test thread, but NavController requires the UI thread,
    // which is where real clicks arrive. Semantics actions run there.
    private fun SemanticsNodeInteraction.click() {
        performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun ComposeUiTest.assertOn(message: String) {
        // Screens read the database first, off the UI thread.
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(message).fetchSemanticsNodes().size == 1 }
        onNodeWithText(message).assertIsDisplayed()
    }

    private companion object {
        val Compact = 400.dp
        val Medium = 700.dp
        val Wide = 1000.dp

        // Placeholder messages, each unique to its screen.
        const val HOME = "A field journal for the curious."
        const val JOURNAL = "Your journal is open"
        const val COLLECTIONS = "Chapters of your journal"
        const val SEARCH = "Rediscover anything"
        const val SETTINGS = "Export"
        const val CAPTURE = "Begin with a thought."
    }
}
