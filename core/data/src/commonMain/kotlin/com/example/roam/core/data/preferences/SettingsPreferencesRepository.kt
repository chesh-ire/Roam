package com.example.roam.core.data.preferences

import com.example.roam.core.domain.preferences.AppPreferences
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.core.domain.usecase.SearchSort
import com.russhwolf.settings.ObservableSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val KEY_THEME = "pref_theme"
private const val KEY_JOURNAL_SORT = "pref_journal_sort"

/**
 * Preferences stored in the platform key/value store. Reads are seeded once into a [StateFlow] and
 * each setter writes through and updates it, so the UI observes changes immediately. Unknown or
 * invalid stored values fall back to the defaults rather than throwing.
 */
internal class SettingsPreferencesRepository(
    private val settings: ObservableSettings,
) : PreferencesRepository {
    private val _preferences = MutableStateFlow(
        AppPreferences(
            theme = settings.getStringOrNull(KEY_THEME).toThemeOrDefault(),
            journalSort = settings.getStringOrNull(KEY_JOURNAL_SORT).toSortOrDefault(),
        ),
    )
    override val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    override fun setTheme(theme: ThemePreference) {
        settings.putString(KEY_THEME, theme.name)
        _preferences.update { it.copy(theme = theme) }
    }

    override fun setJournalSort(sort: SearchSort) {
        settings.putString(KEY_JOURNAL_SORT, sort.name)
        _preferences.update { it.copy(journalSort = sort) }
    }

    private fun String?.toThemeOrDefault(): ThemePreference =
        ThemePreference.entries.firstOrNull { it.name == this } ?: ThemePreference.System

    private fun String?.toSortOrDefault(): SearchSort =
        SearchSort.entries.firstOrNull { it.name == this } ?: SearchSort.Recent
}
