package com.example.roam.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.roam.core.navigation.RoamRoute
import com.example.roam.feature.collections.CollectionsScreen
import com.example.roam.feature.home.HomeScreen
import com.example.roam.feature.journal.JournalScreen
import com.example.roam.feature.journal.detail.EntryDetailScreen
import com.example.roam.feature.journal.editor.EntryEditorScreen
import com.example.roam.feature.search.SearchScreen
import com.example.roam.feature.settings.SettingsScreen

/** Connects each [RoamRoute] to the entry point its feature module exposes. */
@Composable
internal fun RoamNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val openEntry = { id: String -> navController.openOnTop(RoamRoute.EntryDetail(id)) }
    val openCapture = { navController.openOnTop(RoamRoute.Capture) }

    NavHost(
        navController = navController,
        startDestination = RoamRoute.Home,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
    ) {
        composable<RoamRoute.Home> { HomeScreen(onOpenEntry = openEntry, onCapture = openCapture) }
        composable<RoamRoute.Journal> { JournalScreen(onOpenEntry = openEntry, onCapture = openCapture) }
        composable<RoamRoute.Collections> { CollectionsScreen() }
        composable<RoamRoute.Search> { SearchScreen() }
        composable<RoamRoute.Settings> { SettingsScreen() }
        composable<RoamRoute.Capture> {
            EntryEditorScreen(entryId = null, onDone = { navController.leaveEditor(RoamRoute.Capture, it) })
        }
        composable<RoamRoute.EditEntry> { backStackEntry ->
            val route = backStackEntry.toRoute<RoamRoute.EditEntry>()
            EntryEditorScreen(entryId = route.entryId, onDone = { navController.leaveEditor(route, it) })
        }
        composable<RoamRoute.EntryDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<RoamRoute.EntryDetail>()
            EntryDetailScreen(
                entryId = route.entryId,
                onEdit = { navController.openOnTop(RoamRoute.EditEntry(route.entryId)) },
                onDeleted = { navController.popBackStack(route, inclusive = true) },
            )
        }
    }
}
