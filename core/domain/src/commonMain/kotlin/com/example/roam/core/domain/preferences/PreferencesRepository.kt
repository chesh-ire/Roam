package com.example.roam.core.domain.preferences

import com.example.roam.core.domain.usecase.SearchSort
import kotlinx.coroutines.flow.StateFlow

/** Stores app preferences locally and exposes them reactively. */
interface PreferencesRepository {
    val preferences: StateFlow<AppPreferences>

    fun setTheme(theme: ThemePreference)

    fun setJournalSort(sort: SearchSort)
}
