package com.example.roam

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.navigation.RoamRoute
import com.example.roam.feature.capture.CaptureScreen
import com.example.roam.feature.collections.CollectionsScreen
import com.example.roam.feature.home.HomeScreen
import com.example.roam.feature.journal.JournalScreen
import com.example.roam.feature.search.SearchScreen
import com.example.roam.feature.settings.SettingsScreen

@Composable
fun App() {
    // Replaced by a real navigation host in a later step.
    val route by remember { mutableStateOf<RoamRoute>(RoamRoute.Home) }

    RoamTheme {
        when (route) {
            RoamRoute.Home -> HomeScreen()
            RoamRoute.Journal -> JournalScreen()
            RoamRoute.Capture -> CaptureScreen()
            RoamRoute.Collections -> CollectionsScreen()
            RoamRoute.Search -> SearchScreen()
            RoamRoute.Settings -> SettingsScreen()
        }
    }
}
