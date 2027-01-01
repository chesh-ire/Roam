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

/** @param onDarkThemeChanged tells the platform which theme is in use, to match what it draws around the app. */
@Composable
fun App(onDarkThemeChanged: (Boolean) -> Unit = {}) {
    val preferences = koinInject<PreferencesRepository>()
    val state by preferences.preferences.collectAsState()
    val darkTheme = when (state.theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    LaunchedEffect(darkTheme) { onDarkThemeChanged(darkTheme) }
    RoamTheme(darkTheme = darkTheme) {
        RoamNavigation()
    }
}
