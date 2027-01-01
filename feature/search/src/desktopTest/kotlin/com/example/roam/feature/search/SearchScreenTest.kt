package com.example.roam.feature.search

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.example.roam.core.designsystem.theme.RoamTheme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class SearchScreenTest {
    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `any word can be a recent search, including ones used inside the screen`() = runComposeUiTest {
        val viewModel = FakeSearch().viewModel()
        setContent { RoamTheme { SearchScreen(onOpenEntry = {}, viewModel = viewModel) } }
        onNode(hasSetTextAction()).performTextInput("input")
        onNode(hasSetTextAction()).performImeAction()
        onNodeWithText("Clear").performClick()
        waitUntilExactlyOneExists(hasText("input") and hasClickAction() and !hasSetTextAction())
    }
}
