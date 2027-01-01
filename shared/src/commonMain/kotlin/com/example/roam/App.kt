package com.example.roam

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.navigation.RoamNavigation
import org.koin.compose.koinInject

/**
 * @param onThemeChanged tells the platform which theme is in use, to match what it draws around the
 * app: whether it is dark, and whether the user chose it in Settings rather than following the system.
 */
@Composable
fun App(onThemeChanged: (isDark: Boolean, isChosen: Boolean) -> Unit = { _, _ -> }) {
    val preferences = koinInject<PreferencesRepository>()
    val state by preferences.preferences.collectAsState()
    val darkTheme = when (state.theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    val isChosen = state.theme != ThemePreference.System
    LaunchedEffect(darkTheme, isChosen) { onThemeChanged(darkTheme, isChosen) }
    RoamTheme(darkTheme = darkTheme) {
        RoamNavigation()
    }
}
