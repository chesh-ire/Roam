package com.example.roam.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun RoamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalRoamSpacing provides RoamSpacing()) {
        MaterialTheme(
            colorScheme = if (darkTheme) RoamDarkColors else RoamLightColors,
            typography = RoamTypography,
            content = content,
        )
    }
}

/** Access to Roam-specific tokens that Material does not model. */
object RoamTheme {
    val spacing: RoamSpacing
        @Composable @ReadOnlyComposable
        get() = LocalRoamSpacing.current
}
