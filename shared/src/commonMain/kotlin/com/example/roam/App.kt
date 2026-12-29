package com.example.roam

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.navigation.RoamNavigation
import org.koin.compose.koinInject

@Composable
fun App() {
    val preferences = koinInject<PreferencesRepository>()
    val state by preferences.preferences.collectAsState()
    val darkTheme = when (state.theme) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    RoamTheme(darkTheme = darkTheme) {
        RoamNavigation()
    }
}
