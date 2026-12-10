package com.example.roam.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Raw palette. Screens use [androidx.compose.material3.MaterialTheme.colorScheme], never these directly. */
internal object RoamPalette {
    val Moss = Color(0xFF4A5D3A)
    val MossLight = Color(0xFFB7C9A3)
    val Clay = Color(0xFFA0522D)
    val ClayLight = Color(0xFFF0B48F)
    val Paper = Color(0xFFFAF7F0)
    val Ink = Color(0xFF1F1D1A)
    val InkMuted = Color(0xFF4D4842)
    val Night = Color(0xFF151412)
    val NightSurface = Color(0xFF22201D)
    val Parchment = Color(0xFFEAE4D8)
}

internal val RoamLightColors = lightColorScheme(
    primary = RoamPalette.Moss,
    onPrimary = RoamPalette.Paper,
    secondary = RoamPalette.Clay,
    onSecondary = RoamPalette.Paper,
    background = RoamPalette.Paper,
    onBackground = RoamPalette.Ink,
    surface = RoamPalette.Paper,
    onSurface = RoamPalette.Ink,
    onSurfaceVariant = RoamPalette.InkMuted,
)

internal val RoamDarkColors = darkColorScheme(
    primary = RoamPalette.MossLight,
    onPrimary = RoamPalette.Night,
    secondary = RoamPalette.ClayLight,
    onSecondary = RoamPalette.Night,
    background = RoamPalette.Night,
    onBackground = RoamPalette.Parchment,
    surface = RoamPalette.NightSurface,
    onSurface = RoamPalette.Parchment,
    onSurfaceVariant = RoamPalette.MossLight,
)
