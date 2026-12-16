package com.example.roam.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import com.example.roam.core.navigation.RoamRoute

internal fun NavDestination?.isOn(route: RoamRoute): Boolean =
    this?.hierarchy?.any { it.hasRoute(route::class) } == true

/**
 * Switches primary destination. Home stays at the root, so back from any other primary
 * destination returns to Home, and each destination's state is saved and restored.
 */
internal fun NavController.selectPrimary(destination: PrimaryDestination) {
    // Settings and Capture sit on top of a primary destination and are not part of its saved state.
    while (currentDestination.isOn(RoamRoute.Settings) || currentDestination.isOn(RoamRoute.Capture)) {
        if (!popBackStack()) break
    }
    if (currentDestination.isOn(destination.route)) return

    if (destination == PrimaryDestination.Home) {
        // Home is always on the back stack: return to it rather than navigating to a new one.
        popBackStack(RoamRoute.Home, inclusive = false, saveState = true)
    } else {
        navigate(destination.route) {
            popUpTo(RoamRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}

/** Opens [route] on top of the current destination, so back returns there. */
internal fun NavController.openOnTop(route: RoamRoute) {
    navigate(route) { launchSingleTop = true }
}

/** Goes back unless already at the root, which would leave an empty host. */
internal fun NavController.goBack() {
    if (previousBackStackEntry != null) popBackStack()
}
