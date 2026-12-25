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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val MEDIA_DIRECTORY = "media"
private const val MAX_IMAGES = 20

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

    val isCameraAvailable: Boolean get() = cameraCapture.isAvailable

    /** Loads an existing entry's stored images. */
    suspend fun load(entryId: String) {
        val stored = attachments.getForEntry(entryId).map { it.toDraft() }
        _state.update { it.copy(images = stored) }
    }

    suspend fun addFromLibrary() = import { imagePicker.pickImages(MAX_IMAGES - _state.value.images.size) }

    suspend fun capture() = import { listOfNotNull(cameraCapture.capturePhoto()) }

    private suspend fun import(pick: suspend () -> List<PickedImage>) {
        if (_state.value.images.size >= MAX_IMAGES) return
        _state.update { it.copy(isWorking = true, importFailed = false) }
        val picked = try {
            pick()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList() // treat a picker error as a cancellation
        }
        // Copy each selection; a single bad file is skipped and reported, the rest are kept.
        val imported = picked.mapNotNull { copyIntoStorage(it) }
        _state.update {
            it.copy(
                images = (it.images + imported).take(MAX_IMAGES),
                isWorking = false,
                importFailed = imported.size < picked.size,
            )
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

    /** Removes an image. A persisted image's file is deleted only after its database row is gone. */
    suspend fun remove(id: String) {
        val image = _state.value.images.find { it.id == id } ?: return
        _state.update { it.copy(images = it.images.filterNot { image -> image.id == id }) }
        if (image.persisted) {
            attachments.delete(image.id)
        }
        fileStorage.delete(image.relativePath)
    }

    /** New images as [NewAttachment]s, so a new entry can store them in one transaction with itself. */
    fun asNewAttachments(): List<NewAttachment> =
        _state.value.images.map { NewAttachment(it.relativePath, it.mimeType, it.caption.ifBlank { null }) }

    /**
     * Writes the current images for an existing [entryId]: inserts new ones, updates changed
     * captions, and applies the order. Reload afterwards marks everything persisted.
     */
    suspend fun persist(entryId: String) {
        val now = clock.now().toEpochMilliseconds()
        val images = _state.value.images
        val stored = attachments.getForEntry(entryId).associateBy { it.id }

        val toAdd = images.withIndex().filterNot { it.value.persisted }.map { (index, draft) ->
            Attachment(draft.id, entryId, draft.relativePath, draft.mimeType, draft.caption.ifBlank { null }, index, now)
        }
        if (toAdd.isNotEmpty()) attachments.add(toAdd)

        images.filter { it.persisted }.forEach { draft ->
            val row = stored[draft.id] ?: return@forEach
            if (row.caption != draft.caption.ifBlank { null }) {
                attachments.update(row.copy(caption = draft.caption.ifBlank { null }))
            }
        }
        if (images.isNotEmpty()) attachments.reorder(entryId, images.map { it.id })
        load(entryId)
    }

    /**
     * Adopts the rows a brand-new entry stored in its own transaction, matching by the unique
     * relative path, and keeps any images added since (which the next save will persist). Avoids the
     * data loss a full reload would cause if an image arrived during creation.
     */
    suspend fun adoptCreated(entryId: String) {
        val stored = attachments.getForEntry(entryId).associateBy { it.localPath }
        _state.update { state ->
            state.copy(
                images = state.images.map { draft ->
                    val row = stored[draft.relativePath]
                    if (!draft.persisted && row != null) draft.copy(id = row.id, persisted = true) else draft
                },
            )
        }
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
