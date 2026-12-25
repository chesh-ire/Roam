package com.example.roam.feature.journal.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.common.LoadState
import com.example.roam.core.common.asLoadState
import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.usecase.DeleteEntry
import com.example.roam.core.domain.usecase.UpdateEntry
import com.example.roam.feature.journal.caption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import com.example.roam.platform.filesystem.FileStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntryDetailUiState(
    /** Ready with null if there is no such entry. */
    val entry: LoadState<EntryDetail?> = LoadState.Loading,
    val isBusy: Boolean = false,
    val isDeleted: Boolean = false,
    val error: ActionError? = null,
)

enum class ActionError { Pin, Delete }

/**
 * @property content null if the entry has no text.
 * @property photos the entry's images in order, with absolute paths for the loader.
 */
data class EntryDetail(
    val title: String?,
    val content: RichTextDecodeResult?,
    val caption: String,
    val collectionName: String?,
    val isPinned: Boolean,
    val photos: List<DetailPhoto>,
)

data class DetailPhoto(val path: String, val caption: String?)

class EntryDetailViewModel(
    private val entryId: String,
    private val entries: JournalEntryRepository,
    private val collections: CollectionRepository,
    private val attachments: AttachmentRepository,
    private val fileStorage: FileStorage,
    private val updateEntry: UpdateEntry,
    private val deleteEntry: DeleteEntry,
) : ViewModel() {
    private val actions = MutableStateFlow(EntryDetailUiState())

    private val detail: Flow<EntryDetail?> = combine(
        entries.observeById(entryId),
        attachments.observeForEntry(entryId),
    ) { entry, images -> entry?.toDetail(images) }

    val uiState: StateFlow<EntryDetailUiState> = combine(
        detail.asLoadState(),
        actions,
    ) { entry, actions -> actions.copy(entry = entry) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EntryDetailUiState())

    fun togglePin() = perform(ActionError.Pin) {
        val entry = entries.getById(entryId) ?: return@perform false
        updateEntry(entry.copy(isPinned = !entry.isPinned)) is DomainResult.Success
    }

    fun delete() = perform(ActionError.Delete) {
        val result = deleteEntry(entryId)
        // Already gone is as good as deleted.
        val isGone = result is DomainResult.Success || result == DomainResult.Failure(DomainError.EntryNotFound)
        if (isGone) actions.update { it.copy(isDeleted = true) }
        isGone
    }

    /** Runs one action at a time, ignoring taps while another is in progress. */
    private fun perform(error: ActionError, action: suspend () -> Boolean) {
        if (actions.value.isBusy || actions.value.isDeleted) return
        actions.update { it.copy(isBusy = true, error = null) }
        viewModelScope.launch {
            val succeeded = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            actions.update { it.copy(isBusy = false, error = error.takeIf { !succeeded }) }
        }
    }

    private suspend fun JournalEntry.toDetail(images: List<Attachment>) = EntryDetail(
        title = title,
        content = content?.let(RichTextCodec::decode),
        caption = caption(),
        collectionName = collectionId?.let { collections.getById(it) }?.name,
        isPinned = isPinned,
        photos = images.map { DetailPhoto(fileStorage.absolutePath(it.localPath), it.caption) },
    )
}
