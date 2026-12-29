package com.example.roam.feature.journal

import com.example.roam.core.domain.preferences.AppPreferences
import com.example.roam.core.domain.preferences.PreferencesRepository
import com.example.roam.core.domain.preferences.ThemePreference
import com.example.roam.core.domain.usecase.SearchSort
import kotlinx.coroutines.flow.MutableStateFlow

class FakePreferences(initial: AppPreferences = AppPreferences()) : PreferencesRepository {
    override val preferences = MutableStateFlow(initial)
    override fun setTheme(theme: ThemePreference) { preferences.value = preferences.value.copy(theme = theme) }
    override fun setJournalSort(sort: SearchSort) { preferences.value = preferences.value.copy(journalSort = sort) }
}
