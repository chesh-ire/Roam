package com.example.roam.feature.capture

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun CaptureScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "Capture",
        message = "Photos, notes and places start here.",
        modifier = modifier,
    )
}
