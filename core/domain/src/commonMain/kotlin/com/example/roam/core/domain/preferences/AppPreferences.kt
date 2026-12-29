package com.example.roam.core.domain.preferences

import com.example.roam.core.domain.usecase.SearchSort

/** Which colour scheme to show. [System] follows the device appearance. */
enum class ThemePreference { System, Light, Dark }

/**
 * The user's local app preferences, with first-run defaults. Reuses [SearchSort] so the journal's
 * default order shares the same vocabulary as search.
 */
data class AppPreferences(
    val theme: ThemePreference = ThemePreference.System,
    val journalSort: SearchSort = SearchSort.Recent,
)
