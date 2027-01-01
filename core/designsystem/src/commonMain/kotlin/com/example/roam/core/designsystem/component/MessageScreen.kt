package com.example.roam.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.roam.core.designsystem.theme.RoamTheme

/** Full-screen centred title and message, used for intro and empty states. */
@Composable
fun MessageScreen(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = RoamTheme.colors.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeContentPadding()
                .padding(horizontal = RoamTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, Modifier.semantics { heading() }, style = RoamTheme.typography.display, textAlign = TextAlign.Center)
            Text(
                text = message,
                style = RoamTheme.typography.body,
                color = RoamTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
