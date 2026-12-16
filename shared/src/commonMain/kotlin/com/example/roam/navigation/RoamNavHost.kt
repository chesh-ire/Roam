package com.example.roam.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.roam.core.navigation.RoamRoute
import com.example.roam.feature.capture.CaptureScreen
import com.example.roam.feature.collections.CollectionsScreen
import com.example.roam.feature.home.HomeScreen
import com.example.roam.feature.journal.JournalScreen
import com.example.roam.feature.search.SearchScreen
import com.example.roam.feature.settings.SettingsScreen

/** Connects each [RoamRoute] to the entry point its feature module exposes. */
@Composable
internal fun RoamNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = RoamRoute.Home,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        composable<RoamRoute.Home> { HomeScreen() }
        composable<RoamRoute.Journal> { JournalScreen() }
        composable<RoamRoute.Collections> { CollectionsScreen() }
        composable<RoamRoute.Search> { SearchScreen() }
        composable<RoamRoute.Settings> { SettingsScreen() }
        composable<RoamRoute.Capture> { CaptureScreen() }
    }
}
