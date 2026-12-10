package com.example.roam.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "ROAM",
        message = "A field journal for the curious.",
        modifier = modifier,
    )
}
