package com.example.roam.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember

/**
 * Root theme. Provides Roam's tokens through [RoamTheme] and mirrors them into [MaterialTheme],
 * so Material components used by features match without per-call styling.
 */
@Composable
fun RoamTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) RoamDarkColors else RoamLightColors
    val typography = rememberRoamTypography()
    val shapes = LocalRoamShapes.current

    CompositionLocalProvider(
        LocalRoamColors provides colors,
        LocalRoamTypography provides typography,
    ) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toMaterial() },
            typography = remember(typography) { typography.toMaterial() },
            shapes = remember(shapes) { shapes.toMaterial() },
            content = content,
        )
    }
}

/** Design tokens for the current theme. */
object RoamTheme {
    val colors: RoamColors
        @Composable @ReadOnlyComposable
        get() = LocalRoamColors.current

    val typography: RoamTypography
        @Composable @ReadOnlyComposable
        get() = LocalRoamTypography.current

    val spacing: RoamSpacing
        @Composable @ReadOnlyComposable
        get() = LocalRoamSpacing.current

    val shapes: RoamShapes
        @Composable @ReadOnlyComposable
        get() = LocalRoamShapes.current

    val borders: RoamBorders
        @Composable @ReadOnlyComposable
        get() = LocalRoamBorders.current

    val elevation: RoamElevation
        @Composable @ReadOnlyComposable
        get() = LocalRoamElevation.current

    val iconSizes: RoamIconSizes
        @Composable @ReadOnlyComposable
        get() = LocalRoamIconSizes.current
}
