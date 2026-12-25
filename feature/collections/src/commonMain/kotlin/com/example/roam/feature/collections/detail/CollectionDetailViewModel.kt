package com.example.roam.feature.collections.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.usecase.AssignEntryToCollection
import com.example.roam.core.domain.usecase.DeleteCollection
import com.example.roam.core.domain.usecase.UpdateCollection
import com.example.roam.feature.collections.EntryCard
import com.example.roam.feature.collections.toCard
import com.example.roam.platform.filesystem.FileStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollectionView(
    val name: String,
    val description: String?,
    val coverPath: String?,
)

/** A photo that could become the collection cover: the attachment id and where it lives. */
data class CoverCandidate(val attachmentId: String, val path: String)

data class CollectionDetailUiState(
    /** Ready with null once the collection has been deleted or is missing. */
    val collection: LoadState<CollectionView?> = LoadState.Loading,
    val entries: List<EntryCard> = emptyList(),
    val isDeleted: Boolean = false,
    val nameError: String? = null,
)

class CollectionDetailViewModel(
    private val collectionId: String,
    private val collections: CollectionRepository,
    private val entries: JournalEntryRepository,
    private val attachments: AttachmentRepository,
    private val fileStorage: FileStorage,
    private val updateCollection: UpdateCollection,
    private val deleteCollection: DeleteCollection,
    private val assignEntry: AssignEntryToCollection,
) : ViewModel() {
    private val local = MutableStateFlow(LocalState())

    private data class LocalState(val isDeleted: Boolean = false, val nameError: String? = null)

    // Flow.map runs suspending, so the cover attachment is resolved to a path as the collection changes.
    private val collectionFlow: Flow<CollectionView?> = collections.observeAll().map { all ->
        all.find { it.id == collectionId }?.toView()
    }

    val uiState: StateFlow<CollectionDetailUiState> = combine(
        collectionFlow.asLoadState(),
        entries.observeByCollection(collectionId).map { list -> list.map { it.toCard() } },
        local,
    ) { collection, cards, localState ->
        CollectionDetailUiState(collection, cards, localState.isDeleted, localState.nameError)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionDetailUiState())

    fun edit(name: String, description: String?) {
        local.update { it.copy(nameError = null) }
        viewModelScope.launch {
            val current = collections.getById(collectionId) ?: return@launch
            val result = runCatchingDomain { updateCollection(current.copy(name = name, description = description)) }
            if (result is DomainResult.Failure && result.error == DomainError.BlankName) {
                local.update { it.copy(nameError = "A collection needs a name.") }
            }
        }
    }

    fun setCover(attachmentId: String?) {
        viewModelScope.launch {
            val current = collections.getById(collectionId) ?: return@launch
            runCatchingDomain { updateCollection(current.copy(coverAttachmentId = attachmentId)) }
        }
    }

    fun delete() {
        viewModelScope.launch {
            deleteCollection(collectionId)
            local.update { it.copy(isDeleted = true) }
        }
    }

    fun removeEntry(entryId: String) = viewModelScope.launch { assignEntry(entryId, null) }.let {}

    fun addEntry(entryId: String) = viewModelScope.launch { assignEntry(entryId, collectionId) }.let {}

    /** Entries not already in this collection, for the add picker. */
    suspend fun addableEntries(): List<EntryCard> =
        entries.observeAll().first().filter { it.collectionId != collectionId }.map { it.toCard() }

    /** Photos of this collection's entries, offered as cover choices. */
    suspend fun coverCandidates(): List<CoverCandidate> =
        entries.observeByCollection(collectionId).first().flatMap { entry ->
            attachments.getForEntry(entry.id).map { CoverCandidate(it.id, fileStorage.absolutePath(it.localPath)) }
        }

    private suspend fun <T> runCatchingDomain(block: suspend () -> DomainResult<T>): DomainResult<T>? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private suspend fun Collection.toView() = CollectionView(
        name = name,
        description = description,
        coverPath = coverAttachmentId?.let { attachments.getById(it) }?.let { fileStorage.absolutePath(it.localPath) },
    )
}
