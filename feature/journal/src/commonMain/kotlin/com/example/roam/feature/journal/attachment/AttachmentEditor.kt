package com.example.roam.feature.journal.attachment

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.usecase.NewAttachment
import com.example.roam.platform.filesystem.FileStorage
import com.example.roam.platform.filesystem.MediaImportException
import com.example.roam.platform.media.CameraCapture
import com.example.roam.platform.media.ImagePicker
import com.example.roam.platform.media.PickedImage
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MEDIA_DIRECTORY = "media"
internal const val MAX_IMAGES = 20

/** One image in the editor. [persisted] is true once it has a row in the database. */
data class DraftAttachment(
    val id: String,
    val relativePath: String,
    val absolutePath: String,
    val mimeType: String,
    val caption: String,
    val persisted: Boolean,
)

data class AttachmentsState(
    val images: List<DraftAttachment> = emptyList(),
    val isWorking: Boolean = false,
    /** Set when the last import failed; cleared on the next action. */
    val importFailed: Boolean = false,
) {
    val isEmpty: Boolean get() = images.isEmpty()
}

/**
 * Owns the images being edited for one entry. Imports copy the picked bytes into app storage
 * immediately, so a picker URI expiring later cannot lose a photo. Metadata is written through
 * [AttachmentRepository]; files are only deleted once their database row is gone, so there are no
 * orphaned references.
 *
 * An image keeps the same id from import to storage, and saving only ever marks images as persisted.
 * So whatever the user changes while a save is running stays, and the next save picks it up.
 */
class AttachmentEditor(
    private val imagePicker: ImagePicker,
    private val cameraCapture: CameraCapture,
    private val fileStorage: FileStorage,
    private val attachments: AttachmentRepository,
    private val ids: IdGenerator,
    private val clock: Clock,
) {
    private val _state = MutableStateFlow(AttachmentsState())
    val state: StateFlow<AttachmentsState> = _state.asStateFlow()

    /**
     * Held while the entry is being saved, and by [remove]. Otherwise a photo removed during a save
     * could lose its file just before the save stores a row that points to it.
     */
    val writes = Mutex()

    val isCameraAvailable: Boolean get() = cameraCapture.isAvailable

    /** Loads an existing entry's stored images. */
    suspend fun load(entryId: String) {
        val stored = attachments.getForEntry(entryId).map { it.toDraft() }
        _state.update { it.copy(images = stored) }
    }

    suspend fun addFromLibrary() = import { imagePicker.pickImages(MAX_IMAGES - _state.value.images.size) }

    suspend fun capture() = import { listOfNotNull(cameraCapture.capturePhoto()) }

    private suspend fun import(pick: suspend () -> List<PickedImage>) {
        val room = MAX_IMAGES - _state.value.images.size
        if (room <= 0 || _state.value.isWorking) return
        _state.update { it.copy(isWorking = true, importFailed = false) }
        val imported = mutableListOf<DraftAttachment>()
        try {
            val picked = pick()
            // Copy each selection; a single bad file is skipped and reported, the rest are kept.
            for (image in picked.take(room)) {
                currentCoroutineContext().ensureActive()
                // One copy always runs to its end: cancelled midway, it could finish without telling
                // us the path, and the file would be lost in storage.
                withContext(NonCancellable) { copyIntoStorage(image) }?.let(imported::add)
            }
            currentCoroutineContext().ensureActive()
            _state.update { it.copy(images = it.images + imported, importFailed = imported.size < picked.size) }
        } catch (e: CancellationException) {
            withContext(NonCancellable) { imported.forEach { fileStorage.delete(it.relativePath) } }
            throw e
        } catch (_: Exception) {
            _state.update { it.copy(importFailed = true) } // the picker or camera could not be opened
        } finally {
            _state.update { it.copy(isWorking = false) }
        }
    }

    private suspend fun copyIntoStorage(picked: PickedImage): DraftAttachment? = try {
        val relativePath = fileStorage.importUnique(picked.uri, MEDIA_DIRECTORY, picked.fileExtension)
        DraftAttachment(
            id = ids.newId(),
            relativePath = relativePath,
            absolutePath = fileStorage.absolutePath(relativePath),
            mimeType = picked.mimeType ?: "image/jpeg",
            caption = "",
            persisted = false,
        )
    } catch (_: MediaImportException) {
        null
    }

    fun setCaption(id: String, caption: String) = _state.update { state ->
        state.copy(images = state.images.map { if (it.id == id) it.copy(caption = caption) else it })
    }

    fun move(fromIndex: Int, toIndex: Int) = _state.update { state ->
        val images = state.images.toMutableList()
        if (fromIndex !in images.indices || toIndex !in images.indices) return@update state
        images.add(toIndex, images.removeAt(fromIndex))
        state.copy(images = images)
    }

    /**
     * Removes an image at once from the editor, then from storage: its file is deleted only after its
     * database row is gone. If the row cannot be deleted the image comes back.
     */
    suspend fun remove(id: String) {
        val index = _state.value.images.indexOfFirst { it.id == id }
        if (index < 0) return
        val image = _state.value.images[index]
        _state.update { it.copy(images = it.images.filterNot { image -> image.id == id }) }
        writes.withLock {
            try {
                // Also for an image not marked as persisted: a save may have stored it just now.
                attachments.delete(id)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { state ->
                    state.copy(images = state.images.toMutableList().apply { add(index.coerceAtMost(size), image) })
                }
                return
            }
            fileStorage.delete(image.relativePath)
        }
    }

    /** New images as [NewAttachment]s, so a new entry can store them in one transaction with itself. */
    fun asNewAttachments(): List<NewAttachment> =
        _state.value.images.map { NewAttachment(it.relativePath, it.mimeType, it.caption.ifBlank { null }, it.id) }

    /**
     * Writes the current images for an existing [entryId]: inserts new ones, updates changed
     * captions, and applies the order. Call while holding [writes].
     */
    suspend fun persist(entryId: String) {
        val now = clock.now().toEpochMilliseconds()
        val images = _state.value.images
        val stored = attachments.getForEntry(entryId).associateBy { it.id }

        val toAdd = images.withIndex().filterNot { it.value.id in stored }.map { (index, draft) ->
            Attachment(draft.id, entryId, draft.relativePath, draft.mimeType, draft.caption.ifBlank { null }, index, now)
        }
        if (toAdd.isNotEmpty()) attachments.add(toAdd)

        images.forEach { draft ->
            val row = stored[draft.id] ?: return@forEach
            if (row.caption != draft.caption.ifBlank { null }) {
                attachments.update(row.copy(caption = draft.caption.ifBlank { null }))
            }
        }
        if (images.isNotEmpty()) attachments.reorder(entryId, images.map { it.id })
        markPersisted(images.map { it.id }.toSet())
    }

    /**
     * Marks the images a brand-new entry stored in its own transaction as persisted. Any added since
     * are left for the next save. Call while holding [writes].
     */
    suspend fun adoptCreated(entryId: String) =
        markPersisted(attachments.getForEntry(entryId).map { it.id }.toSet())

    private fun markPersisted(ids: Set<String>) = _state.update { state ->
        state.copy(images = state.images.map { if (it.id in ids) it.copy(persisted = true) else it })
    }

    /** Deletes the files of images that were never saved. For abandoning a never-saved entry. */
    suspend fun discardUnsaved() {
        _state.value.images.filterNot { it.persisted }.forEach { fileStorage.delete(it.relativePath) }
        _state.update { it.copy(images = it.images.filter { image -> image.persisted }) }
    }

    private fun Attachment.toDraft() = DraftAttachment(
        id = id,
        relativePath = localPath,
        absolutePath = fileStorage.absolutePath(localPath),
        mimeType = mimeType,
        caption = caption.orEmpty(),
        persisted = true,
    )
}
