package com.example.roam.feature.journal.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.GetEntryById
import com.example.roam.core.domain.usecase.NewEntry
import com.example.roam.core.domain.usecase.ObserveCollections
import com.example.roam.core.domain.usecase.UpdateEntry
import com.example.roam.feature.journal.attachment.AttachmentEditor
import com.example.roam.feature.journal.attachment.AttachmentsState
import com.example.roam.feature.journal.editor.EntryEditorUiState.Phase
import com.example.roam.feature.journal.richtext.RichTextDraft
import com.example.roam.feature.journal.tag.TagChip
import com.example.roam.feature.journal.tag.TagEditor
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * Edits one entry and saves it after each pause in typing. All state is confined to the main thread.
 *
 * @param entryId the entry to edit, or null to write a new one. A new entry is only created once
 * it has something in it.
 */
class EntryEditorViewModel(
    entryId: String?,
    private val savedState: SavedStateHandle,
    private val getEntryById: GetEntryById,
    private val createEntry: CreateEntry,
    private val updateEntry: UpdateEntry,
    private val saves: EntrySaves,
    private val attachmentEditor: AttachmentEditor,
    private val tagEditor: TagEditor,
    observeCollections: ObserveCollections,
) : ViewModel() {
    /** The images attached to this entry, imported and reordered as the user works. */
    val attachments: StateFlow<AttachmentsState> = attachmentEditor.state
    val isCameraAvailable: Boolean get() = attachmentEditor.isCameraAvailable

    /** The tags on this entry. */
    val tags: StateFlow<List<TagChip>> = tagEditor.state

    /** Collections the user can file this entry under. */
    val collections: StateFlow<List<Collection>> =
        observeCollections().catch { emit(emptyList()) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The collection this entry belongs to, or null. */
    var collectionId by mutableStateOf<String?>(null)
        private set
    // Compose state rather than part of the flow: a text field must see its own change at once, and
    // a flow delivers it later, which drops characters during fast typing.
    var title by mutableStateOf("")
        private set
    var body by mutableStateOf(RichTextDraft())
        private set

    private val _uiState = MutableStateFlow(EntryEditorUiState())
    val uiState: StateFlow<EntryEditorUiState> = _uiState.asStateFlow()

    /** The entry as last saved, and the document its content was read from or written as. */
    private var stored: JournalEntry? = null
    private var storedDocument: RichTextDocument? = null

    private var revision = 0
    private var savedRevision = 0
    private var autosave: Job? = null

    // One save at a time, so a second save finds the entry the first one created. Shared with the
    // attachments, so that removing a photo waits for a save that is storing it.
    private val saving = attachmentEditor.writes

    init {
        // A new entry that was already saved is remembered if Android recreates the process.
        val existingId = savedState.get<String>(KEY_ENTRY_ID) ?: entryId
        if (existingId != null) load(existingId)
    }

    fun onTitleChange(value: String) {
        val line = value.replace('\n', ' ')
        if (line == title) return
        title = line
        onEdited()
    }

    fun onBodyChange(draft: RichTextDraft) {
        val changed = !draft.hasSameContentAs(body)
        body = draft
        if (changed) onEdited()
    }

    fun onTypeChange(type: EntryType) {
        if (type == _uiState.value.type) return
        _uiState.update { it.copy(type = type) }
        onEdited()
    }

    /** Opens the system photo picker and imports the chosen images. */
    fun onAddPhotos() = withAttachments { attachmentEditor.addFromLibrary() }

    fun onCapturePhoto() = withAttachments { attachmentEditor.capture() }

    fun onCaptionChange(id: String, caption: String) {
        attachmentEditor.setCaption(id, caption)
        onEdited()
    }

    fun onMovePhoto(fromIndex: Int, toIndex: Int) {
        attachmentEditor.move(fromIndex, toIndex)
        onEdited()
    }

    fun onRemovePhoto(id: String) {
        // Outlives the editor, so that leaving right away cannot keep the file but drop the photo.
        saves.launch { attachmentEditor.remove(id) }
        onEdited()
    }

    fun onCollectionChange(id: String?) {
        if (id == collectionId) return
        collectionId = id
        onEdited()
    }

    fun onAddTag(name: String) {
        tagEditor.add(name)
        onEdited()
    }

    fun onRemoveTag(normalized: String) {
        tagEditor.remove(normalized)
        onEdited()
    }

    private fun withAttachments(block: suspend () -> Unit) {
        viewModelScope.launch {
            val before = attachments.value.images
            block()
            // Attachments count toward a meaningful entry, so save; a cancelled picker changed nothing.
            if (attachments.value.images != before) onEdited()
        }
    }

    /** Saves now. [EntryEditorUiState.result] is set if that works, or if there was nothing to save. */
    fun done() {
        saves.launch {
            if (save()) _uiState.update { it.copy(result = EditorResult(stored?.id)) }
        }
    }

    /** Saves now without finishing, for when the screen may be about to go away. */
    fun flush() {
        autosave?.cancel()
        if (revision != savedRevision) saves.launch { save() }
    }

    override fun onCleared() = flush()

    private fun load(id: String) {
        _uiState.update { it.copy(phase = Phase.Loading) }
        viewModelScope.launch {
            val result = try {
                getEntryById(id).also {
                    // Before the editor opens: a save with tags or photos not loaded yet would take
                    // them for removed.
                    if (it is DomainResult.Success) {
                        attachmentEditor.load(id)
                        tagEditor.load(id)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(phase = Phase.Failed) }
                return@launch
            }
            when (result) {
                is DomainResult.Failure -> _uiState.update { it.copy(phase = Phase.NotFound) }
                is DomainResult.Success -> show(result.value)
            }
        }
    }

    private fun show(entry: JournalEntry) {
        val decoded = entry.content?.let(RichTextCodec::decode)
        stored = entry
        title = entry.title.orEmpty()
        if (decoded is RichTextDecodeResult.Success) {
            body = RichTextDraft.from(decoded.document)
            storedDocument = body.toDocument()
        }
        _uiState.update {
            it.copy(
                phase = Phase.Ready,
                type = entry.type,
                isBodyEditable = decoded == null || decoded is RichTextDecodeResult.Success,
            )
        }
        collectionId = entry.collectionId
    }

    private fun onEdited() {
        revision++
        _uiState.update { it.copy(saveState = SaveState.Unsaved) }
        autosave?.cancel()
        autosave = viewModelScope.launch {
            delay(AUTOSAVE_DELAY)
            saves.launch { save() }
        }
    }

    /** Returns whether everything written so far is stored. */
    private suspend fun save(): Boolean = saving.withLock {
        if (revision == savedRevision) return true
        val current = stored
        // A photo on its own is enough to make an entry worth keeping.
        if (current == null && title.isBlank() && body.text.isBlank() && attachmentEditor.state.value.isEmpty) {
            _uiState.update { it.copy(saveState = SaveState.Idle) }
            return true
        }

        val saveRevision = revision
        val document = body.toDocument()
        val type = _uiState.value.type
        _uiState.update { it.copy(saveState = SaveState.Saving) }
        val result = try {
            if (current == null) {
                // New entry and its images are written in one transaction.
                createEntry(
                    NewEntry(
                        type = type,
                        title = title,
                        content = RichTextCodec.encode(document),
                        collectionId = collectionId,
                        attachments = attachmentEditor.asNewAttachments(),
                    ),
                )
            } else {
                // Text that was not edited keeps its stored form, including text this version cannot read.
                val keepsContent = !_uiState.value.isBodyEditable || document == storedDocument
                val content = if (keepsContent) current.content else RichTextCodec.encode(document)
                updateEntry(current.copy(title = title, content = content, type = type, collectionId = collectionId))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (result !is DomainResult.Success) {
            val isEmpty = result == DomainResult.Failure(DomainError.EmptyEntry)
            _uiState.update { it.copy(saveState = if (isEmpty) SaveState.Empty else SaveState.Failed) }
            return false
        }
        // The entry row now exists, and is remembered before anything else can fail: a retry that did
        // not know about it would create the entry a second time.
        stored = result.value
        storedDocument = document
        savedState[KEY_ENTRY_ID] = result.value.id
        // A brand-new entry already stored its images in the same
        // transaction, so it just adopts them; an edited one applies its additions, captions, order
        // and removals.
        try {
            if (current == null) attachmentEditor.adoptCreated(result.value.id) else attachmentEditor.persist(result.value.id)
            tagEditor.persist(result.value.id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.update { it.copy(saveState = SaveState.Failed) }
            return false
        }
        savedRevision = saveRevision
        // Text typed while saving is still waiting for its own save.
        _uiState.update { it.copy(saveState = if (revision == saveRevision) SaveState.Saved else SaveState.Unsaved) }
        return true
    }

    internal companion object {
        val AUTOSAVE_DELAY = 800.milliseconds
        private const val KEY_ENTRY_ID = "savedEntryId"
    }
}
