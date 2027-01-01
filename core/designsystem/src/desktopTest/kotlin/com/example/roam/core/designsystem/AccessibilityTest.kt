package com.example.roam.core.designsystem

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.component.RoamTag
import com.example.roam.core.designsystem.component.RoamTextField
import com.example.roam.core.designsystem.theme.RoamTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What assistive tech is told about components whose looks alone do not say it. */
@OptIn(ExperimentalTestApi::class)
class AccessibilityTest {
    @Test
    fun `a selected tag says so`() = runComposeUiTest {
        setContent { RoamTheme { RoamTag("Lisbon", onClick = {}, selected = true) } }
        onNodeWithText("Lisbon").assertIsSelected()
    }

    @Test
    fun `removing a tag is a named action`() = runComposeUiTest {
        var removed = 0
        setContent { RoamTheme { RoamTag("Lisbon", onRemove = { removed++ }) } }
        onNodeWithContentDescription("Remove Lisbon").performClick()
        assertEquals(1, removed)
    }

    @Test
    fun `a field without a label keeps its name once filled`() = runComposeUiTest {
        setContent { RoamTheme { RoamTextField("Harbour", {}, placeholder = "Add a caption") } }
        onNode(hasSetTextAction()).assertContentDescriptionEquals("Add a caption")
    }

    @Test
    fun `a tappable tag reserves a full touch target`() = runComposeUiTest {
        setContent {
            RoamTheme {
                androidx.compose.foundation.layout.Column {
                    RoamTag("Lisbon", onClick = {})
                    androidx.compose.material3.Text("below")
                }
            }
        }
        assertTrue(onNodeWithText("below").getBoundsInRoot().top >= 48.dp)
    }
}
