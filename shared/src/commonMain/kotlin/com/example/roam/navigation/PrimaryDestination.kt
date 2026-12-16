package com.example.roam.navigation

import com.example.roam.core.navigation.RoamRoute

/** Destinations with a permanent slot in the bottom bar and the sidebar, in display order. */
internal enum class PrimaryDestination(val route: RoamRoute, val label: String) {
    Home(RoamRoute.Home, "Home"),
    Journal(RoamRoute.Journal, "Journal"),
    Collections(RoamRoute.Collections, "Collections"),
    Search(RoamRoute.Search, "Search"),
}
