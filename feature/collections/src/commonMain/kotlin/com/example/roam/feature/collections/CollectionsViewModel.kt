package com.example.roam.feature.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.platform.filesystem.FileStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A collection as shown in the list: its details, cover and how many entries it holds. */
data class CollectionCard(
    val id: String,
    val name: String,
    val description: String?,
    val coverPath: String?,
    val entryCount: Int,
)

/** @property nameError set after a failed create, cleared on the next attempt. */
data class CollectionsUiState(
    val collections: LoadState<List<CollectionCard>> = LoadState.Loading,
    val nameError: String? = null,
)

class CollectionsViewModel(
    observeCollections: ObserveCollections,
    collectionsRepo: CollectionRepository,
    private val fileStorage: FileStorage,
    private val createCollection: CreateCollection,
) : ViewModel() {
    private val errors = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CollectionsUiState> = combine(
        combine(observeCollections(), collectionsRepo.observeEntryCounts(), collectionsRepo.observeCovers(), ::toCards)
            .asLoadState(),
        errors,
    ) { cards, error -> CollectionsUiState(collections = cards, nameError = error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionsUiState())

    /** Creates a collection; [onCreated] receives its id, or nothing if the name was rejected. */
    fun create(name: String, description: String?, onCreated: (String) -> Unit) {
        errors.value = null
        viewModelScope.launch {
            val result = try {
                createCollection(name, description)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            when {
                result is DomainResult.Success -> onCreated(result.value.id)
                result == DomainResult.Failure(DomainError.BlankName) -> errors.value = "A collection needs a name."
                else -> errors.value = "The collection couldn't be created."
            }
        }
    }

    /** Forgets a rejected name, so that the next dialog does not open with its error. */
    fun clearError() {
        errors.value = null
    }

    private fun toCards(collections: List<Collection>, counts: Map<String, Int>, covers: Map<String, String>) =
        collections.map { collection ->
            CollectionCard(
                id = collection.id,
                name = collection.name,
                description = collection.description,
                coverPath = covers[collection.id]?.let { fileStorage.absolutePath(it) },
                entryCount = counts[collection.id] ?: 0,
            )
        }
}
