package com.example.roam.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.roam.core.navigation.RoamRoute

/** Owns the app's only navigation controller and connects it to the shell and the host. */
@Composable
internal fun RoamNavigation() {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val current = currentEntry?.destination

    RoamScaffold(
        selectedPrimary = PrimaryDestination.entries.firstOrNull { current.isOn(it.route) },
        isSettingsSelected = current.isOn(RoamRoute.Settings),
        canGoBack = current.isOn(RoamRoute.Settings) || current.isOn(RoamRoute.Capture),
        onSelectPrimary = navController::selectPrimary,
        onOpenSettings = { navController.openOnTop(RoamRoute.Settings) },
        onCapture = { navController.openOnTop(RoamRoute.Capture) },
        onBack = navController::goBack,
    ) { modifier ->
        RoamNavHost(navController = navController, modifier = modifier)
    }
}
