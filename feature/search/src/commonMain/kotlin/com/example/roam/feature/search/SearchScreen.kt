package com.example.roam.feature.search

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun SearchScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "Search",
        message = "Find any moment you have recorded.",
        modifier = modifier,
    )
}
