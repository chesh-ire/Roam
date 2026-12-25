package com.example.roam.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.asLoadState
import com.example.roam.core.common.formatDate
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.richtext.plainText
import com.example.roam.core.domain.usecase.ObserveEntries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(observeEntries: ObserveEntries) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = observeEntries()
        .map { entries -> entries.take(RECENT_COUNT).map { it.toRecent() } }
        .asLoadState()
        .map { HomeUiState(recent = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun JournalEntry.toRecent() = RecentEntry(
        id = id,
        title = title ?: plainText?.lineSequence()?.firstOrNull { it.isNotBlank() } ?: "Untitled",
        date = formatDate(createdAt),
    )

    private companion object {
        const val RECENT_COUNT = 5
    }
}
