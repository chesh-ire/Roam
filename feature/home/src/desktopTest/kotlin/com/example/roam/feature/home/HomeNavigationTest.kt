package com.example.roam.feature.home

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.example.roam.core.common.LoadState
import com.example.roam.core.designsystem.theme.RoamTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class HomeNavigationTest {
    private fun ready(vararg recent: HomeEntry) =
        HomeUiState(feed = LoadState.Ready(HomeFeed(pinned = emptyList(), recent = recent.toList())))

    @Test
    fun `tapping an entry opens it, and New entry captures`() = runComposeUiTest {
        var opened: String? = null
        var captured = false
        val entry = HomeEntry("e1", "Low tide at six", "The harbour", "Fact · 25 December 2026", pinned = false)
        setContent {
            RoamTheme {
                HomeScreen(ready(entry), onOpenEntry = { opened = it }, onCapture = { captured = true })
            }
        }
        onNodeWithText("Low tide at six").performClick()
        assertEquals("e1", opened)
        onNodeWithText("New entry").performClick()
        assertEquals(true, captured)
    }

    @Test
    fun `the empty state starts the first entry`() = runComposeUiTest {
        var captured = false
        setContent {
            RoamTheme {
                HomeScreen(
                    HomeUiState(feed = LoadState.Ready(HomeFeed(emptyList(), emptyList()))),
                    onOpenEntry = {},
                    onCapture = { captured = true },
                )
            }
        }
        onNodeWithText("Start your first entry").performClick()
        assertEquals(true, captured)
    }
}
