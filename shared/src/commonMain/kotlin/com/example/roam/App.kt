package com.example.roam

import androidx.compose.runtime.Composable
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.navigation.RoamNavigation

@Composable
fun App() {
    RoamTheme {
        RoamNavigation()
    }
}
