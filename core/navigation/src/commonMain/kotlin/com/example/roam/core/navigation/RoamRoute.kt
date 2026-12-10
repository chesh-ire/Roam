package com.example.roam.core.navigation

/**
 * Every destination in Roam. Features reference routes from here instead of
 * depending on each other, so cross-feature navigation never couples feature modules.
 */
sealed interface RoamRoute {
    data object Home : RoamRoute
    data object Journal : RoamRoute
    data object Capture : RoamRoute
    data object Collections : RoamRoute
    data object Search : RoamRoute
    data object Settings : RoamRoute
}
