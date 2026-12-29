package com.example.roam.core.data

import com.example.roam.core.data.preferences.SettingsPreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.core.domain.usecase.SearchSort
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class SettingsPreferencesRepositoryTest {
    @Test
    fun `first run uses the defaults`() = runTest {
        val prefs = SettingsPreferencesRepository(MapSettings())
        assertEquals(ThemePreference.System, prefs.preferences.value.theme)
        assertEquals(SearchSort.Recent, prefs.preferences.value.journalSort)
    }

    @Test
    fun `setting theme and sort persists and updates reactively`() = runTest {
        val settings = MapSettings()
        val prefs = SettingsPreferencesRepository(settings)
        prefs.setTheme(ThemePreference.Dark)
        prefs.setJournalSort(SearchSort.Oldest)
        assertEquals(ThemePreference.Dark, prefs.preferences.first().theme)
        assertEquals(SearchSort.Oldest, prefs.preferences.value.journalSort)

        // A new repository over the same store restores what was saved.
        val restored = SettingsPreferencesRepository(settings)
        assertEquals(ThemePreference.Dark, restored.preferences.value.theme)
        assertEquals(SearchSort.Oldest, restored.preferences.value.journalSort)
    }

    @Test
    fun `invalid stored values fall back to the defaults`() = runTest {
        val settings = MapSettings()
        settings.putString("pref_theme", "Purple")
        settings.putString("pref_journal_sort", "Sideways")
        val prefs = SettingsPreferencesRepository(settings)
        assertEquals(ThemePreference.System, prefs.preferences.value.theme)
        assertEquals(SearchSort.Recent, prefs.preferences.value.journalSort)
    }
}
