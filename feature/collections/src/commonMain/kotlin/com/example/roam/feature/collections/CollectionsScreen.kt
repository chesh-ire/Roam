package com.example.roam.feature.collections

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.roam.core.designsystem.component.MessageScreen

@Composable
fun CollectionsScreen(modifier: Modifier = Modifier) {
    MessageScreen(
        title = "Collections",
        message = "Group entries into trips and themes.",
        modifier = modifier,
    )
}
