package com.example.roam.feature.collections.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.domain.usecase.ObserveEntriesByTag
import com.example.roam.core.domain.usecase.ObserveTags
import com.example.roam.feature.collections.EntryCard
import com.example.roam.feature.collections.toCard
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TagEntriesUiState(
    val tagName: String? = null,
    val entries: LoadState<List<EntryCard>> = LoadState.Loading,
)

class TagEntriesViewModel(
    private val tagId: String,
    observeTags: ObserveTags,
    observeEntriesByTag: ObserveEntriesByTag,
    computation: CoroutineContext = Dispatchers.Default, // decoding entry text is not for the main thread
) : ViewModel() {
    val uiState: StateFlow<TagEntriesUiState> = combine(
        observeTags().map { tags -> tags.find { it.id == tagId }?.name }.catch { emit(null) },
        observeEntriesByTag(tagId).map { list -> list.map { it.toCard() } }.flowOn(computation).asLoadState(),
    ) { name, entries -> TagEntriesUiState(name, entries) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TagEntriesUiState())
}
