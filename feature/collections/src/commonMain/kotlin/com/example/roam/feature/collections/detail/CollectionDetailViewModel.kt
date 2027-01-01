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
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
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
    /** Why the last change was not made, or null. */
    val error: String? = null,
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
    computation: CoroutineContext = Dispatchers.Default, // decoding entry text is not for the main thread
) : ViewModel() {
    private val local = MutableStateFlow(LocalState())

    private data class LocalState(val isDeleted: Boolean = false, val nameError: String? = null, val error: String? = null)

    // Flow.map runs suspending, so the cover attachment is resolved to a path as the collection changes.
    private val collectionFlow: Flow<CollectionView?> = collections.observeAll().map { all ->
        all.find { it.id == collectionId }?.toView()
    }

    val uiState: StateFlow<CollectionDetailUiState> = combine(
        combine(
            collectionFlow,
            entries.observeByCollection(collectionId).map { list -> list.map { it.toCard() } }.flowOn(computation),
            ::Pair,
        ).asLoadState(),
        local,
    ) { content, localState ->
        CollectionDetailUiState(
            collection = when (content) {
                is LoadState.Ready -> LoadState.Ready(content.value.first)
                LoadState.Loading -> LoadState.Loading
                LoadState.Failed -> LoadState.Failed
            },
            entries = (content as? LoadState.Ready)?.value?.second.orEmpty(),
            isDeleted = localState.isDeleted,
            nameError = localState.nameError,
            error = localState.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CollectionDetailUiState())

    /** Saves the details; [onSaved] is called only if that worked, so that the dialog can stay open. */
    fun edit(name: String, description: String?, onSaved: () -> Unit = {}) {
        clearNameError()
        viewModelScope.launch {
            val result = runCatchingDomain { update { it.copy(name = name, description = description) } }
            when {
                result is DomainResult.Success -> onSaved()
                result == DomainResult.Failure(DomainError.BlankName) ->
                    local.update { it.copy(nameError = "A collection needs a name.") }
                else -> local.update { it.copy(nameError = "The collection couldn't be saved. Try again.") }
            }
        }
    }

    /** Forgets a rejected name, so that the next dialog does not open with its error. */
    fun clearNameError() = local.update { it.copy(nameError = null) }

    fun setCover(attachmentId: String?) = perform("The cover couldn't be changed. Try again.") {
        update { it.copy(coverAttachmentId = attachmentId) }
    }

    fun delete() = perform("The collection couldn't be deleted. Try again.") {
        deleteCollection(collectionId)
        local.update { it.copy(isDeleted = true) }
        DomainResult.Success(Unit)
    }

    fun removeEntry(entryId: String) =
        perform("The entry couldn't be removed. Try again.") { assignEntry(entryId, null) }

    fun addEntry(entryId: String) =
        perform("The entry couldn't be added. Try again.") { assignEntry(entryId, collectionId) }

    private suspend fun update(change: (Collection) -> Collection): DomainResult<Collection> {
        val current = collections.getById(collectionId) ?: return DomainResult.Failure(DomainError.CollectionNotFound)
        return updateCollection(change(current))
    }

    private fun perform(error: String, action: suspend () -> DomainResult<*>) {
        local.update { it.copy(error = null) }
        viewModelScope.launch {
            if (runCatchingDomain(action) !is DomainResult.Success) local.update { it.copy(error = error) }
        }
    }

    /** Entries not already in this collection, for the add picker. */
    suspend fun addableEntries(): List<EntryCard> =
        entries.observeAll().first().filter { it.collectionId != collectionId }.map { it.toCard() }

    /** Photos of this collection's entries, offered as cover choices. */
    suspend fun coverCandidates(): List<CoverCandidate> =
        entries.observeByCollection(collectionId).first().flatMap { entry ->
            attachments.getForEntry(entry.id).map { CoverCandidate(it.id, fileStorage.absolutePath(it.localPath)) }
        }

    private suspend fun runCatchingDomain(block: suspend () -> DomainResult<*>): DomainResult<*>? = try {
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
