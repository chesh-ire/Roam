package com.example.roam.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Raw palette, and the only place hex values live. UI reads the semantic [RoamColors] instead. */
internal object RoamPalette {
    val Paper = Color(0xFFF4EFE5)
    val Ink = Color(0xFF27251F)
    val Clay = Color(0xFFA66F50)
    val Sage = Color(0xFF829080)
    val Muted = Color(0xFF8C877D)
    val Surface = Color(0xFFFBF8F1)
    val Border = Color(0xFFDED7CA)

    /** Muted, darkened until it is readable as small text (Muted itself is about 3:1 on Paper). */
    val Graphite = Color(0xFF6B665C)
    val Brick = Color(0xFF9B3D2E)
    val Fern = Color(0xFF4F6B4A)

    val Night = Color(0xFF151412)
    val NightSurface = Color(0xFF22201D)
    val NightBorder = Color(0xFF3A3732)
    val Parchment = Color(0xFFEAE4D8)
    val ParchmentMuted = Color(0xFFB5AEA1)
    val ClayLight = Color(0xFFF0B48F)
    val SageLight = Color(0xFFB7C9A3)
    val BrickLight = Color(0xFFE79A8B)
}

/**
 * Semantic colors.
 *
 * @property primary main actions and selection.
 * @property secondary warm accent for marks, focus and large glyphs; too light for small text.
 * @property tertiary decorative accent; never the only carrier of meaning.
 * @property textDisabled disabled content only, as it is below the contrast needed for reading.
 * @property border hairlines that separate content.
 * @property borderStrong outlines that identify a control.
 */
@Immutable
data class RoamColors(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val border: Color,
    val borderStrong: Color,
    val error: Color,
    val onError: Color,
    val success: Color,
    val onSuccess: Color,
    val isDark: Boolean,
)

internal val RoamLightColors = RoamColors(
    background = RoamPalette.Paper,
    surface = RoamPalette.Surface,
    primary = RoamPalette.Ink,
    onPrimary = RoamPalette.Surface,
    secondary = RoamPalette.Clay,
    onSecondary = RoamPalette.Surface,
    tertiary = RoamPalette.Sage,
    onTertiary = RoamPalette.Ink,
    textPrimary = RoamPalette.Ink,
    textSecondary = RoamPalette.Graphite,
    textDisabled = RoamPalette.Muted,
    border = RoamPalette.Border,
    borderStrong = RoamPalette.Muted,
    error = RoamPalette.Brick,
    onError = RoamPalette.Surface,
    success = RoamPalette.Fern,
    onSuccess = RoamPalette.Surface,
    isDark = false,
)

/** Provisional: keeps the app usable in system dark mode until dark is designed properly. */
internal val RoamDarkColors = RoamColors(
    background = RoamPalette.Night,
    surface = RoamPalette.NightSurface,
    primary = RoamPalette.Parchment,
    onPrimary = RoamPalette.Night,
    secondary = RoamPalette.ClayLight,
    onSecondary = RoamPalette.Night,
    tertiary = RoamPalette.SageLight,
    onTertiary = RoamPalette.Night,
    textPrimary = RoamPalette.Parchment,
    textSecondary = RoamPalette.ParchmentMuted,
    textDisabled = RoamPalette.Muted,
    border = RoamPalette.NightBorder,
    borderStrong = RoamPalette.Muted,
    error = RoamPalette.BrickLight,
    onError = RoamPalette.Night,
    success = RoamPalette.SageLight,
    onSuccess = RoamPalette.Night,
    isDark = true,
)

/** Maps Roam colors onto Material so that Material components inherit the same look. */
internal fun RoamColors.toMaterial(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = border,
        onPrimaryContainer = textPrimary,
        inversePrimary = secondary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = border,
        onSecondaryContainer = textPrimary,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = border,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = background,
        onSurfaceVariant = textSecondary,
        surfaceTint = surface,
        inverseSurface = textPrimary,
        inverseOnSurface = surface,
        error = error,
        onError = onError,
        errorContainer = surface,
        onErrorContainer = error,
        outline = borderStrong,
        outlineVariant = border,
        surfaceBright = surface,
        surfaceDim = background,
        surfaceContainerLowest = surface,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
    )
}

internal val LocalRoamColors = staticCompositionLocalOf { RoamLightColors }
