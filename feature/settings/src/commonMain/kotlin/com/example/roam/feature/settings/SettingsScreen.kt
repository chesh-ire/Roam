package com.example.roam.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "Settings",
        message = "Preferences will live here.",
        modifier = modifier,
    )
}
