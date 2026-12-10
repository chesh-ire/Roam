package com.example.roam.feature.journal

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun JournalScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "Journal",
        message = "Your entries will appear here.",
        modifier = modifier,
    )
}
