package com.example.roam.feature.journal

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.theme.RoamTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class JournalNavigationTest {
    @Test
    fun `tapping a timeline entry opens it, and New entry captures`() = runComposeUiTest {
        var opened: String? = null
        var captured = false
        val section = TimelineSection(
            key = "2026-12-25",
            label = "Today",
            entries = listOf(EntrySummary("e1", "Low tide at six", "The harbour", "Fact", pinned = false)),
        )
        setContent {
            RoamTheme {
                JournalScreen(
                    LoadState.Ready(listOf(section)),
                    onOpenEntry = { opened = it },
                    onCapture = { captured = true },
                )
            }
        }
        onNodeWithText("Low tide at six").performClick()
        assertEquals("e1", opened)
        onNodeWithText("New entry").performClick()
        assertEquals(true, captured)
    }

    @Test
    fun `the empty timeline starts an entry`() = runComposeUiTest {
        var captured = false
        setContent {
            RoamTheme { JournalScreen(LoadState.Ready(emptyList()), onOpenEntry = {}, onCapture = { captured = true }) }
        }
        onNodeWithText("Start an entry").performClick()
        assertEquals(true, captured)
    }
}
