package com.example.roam.feature.journal.attachment

import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.platform.filesystem.FileStorage
import com.example.roam.platform.filesystem.MediaImportException
import com.example.roam.platform.media.CameraCapture
import com.example.roam.platform.media.ImagePicker
import com.example.roam.platform.media.PickedImage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory file storage: files are a path -> bytes map, so tests can assert what remains on disk. */
class FakeFileStorage : FileStorage {
    val files = MutableStateFlow(emptyMap<String, ByteArray>())
    private var counter = 0

    /** A source that [importUnique] can read; register one before importing from it. */
    val sources = mutableMapOf<String, ByteArray>()
    var failImport = false

    override suspend fun write(relativePath: String, bytes: ByteArray) =
        files.update { it + (relativePath to bytes) }

    override suspend fun read(relativePath: String): ByteArray? = files.value[relativePath]
    override suspend fun exists(relativePath: String): Boolean = relativePath in files.value
    override suspend fun delete(relativePath: String): Boolean {
        val had = relativePath in files.value
        files.update { it - relativePath }
        return had
    }

    override suspend fun importUnique(sourceUri: String, directory: String, extension: String): String {
        val bytes = sources[sourceUri]
        if (failImport || bytes == null) throw MediaImportException("no source for $sourceUri")
        val path = "$directory/${counter++}.$extension"
        files.update { it + (path to bytes) }
        return path
    }

    override fun absolutePath(relativePath: String): String = "/fake/$relativePath"
        override suspend fun directorySize(relativeDirectory: String) = 0L

    fun paths(): Set<String> = files.value.keys
}

/** Returns a fixed script of images once, then empty (a cancel). */
class FakeImagePicker(private val toReturn: MutableList<List<PickedImage>> = mutableListOf()) : ImagePicker {
    fun willReturn(vararg images: PickedImage) = toReturn.add(images.toList())
    override suspend fun pickImages(maxItems: Int): List<PickedImage> =
        if (toReturn.isEmpty()) emptyList() else toReturn.removeAt(0)
}

class FakeCamera(override val isAvailable: Boolean = true, private var next: PickedImage? = null) : CameraCapture {
    fun willCapture(image: PickedImage?) { next = image }
    override suspend fun capturePhoto(): PickedImage? = next.also { next = null }
}

/** A minimal AttachmentRepository that stores rows in memory and follows the sortOrder contract. */
class FakeAttachmentRepository : AttachmentRepository {
    val rows = MutableStateFlow(emptyMap<String, Attachment>())
    var failAdd = false

    override suspend fun add(attachments: List<Attachment>) {
        if (failAdd) throw RuntimeException("add failed")
        rows.update { current -> current + attachments.associateBy { it.id } }
    }

    override suspend fun update(attachment: Attachment) = rows.update { it + (attachment.id to attachment) }

    override suspend fun reorder(entryId: String, orderedIds: List<String>) = rows.update { current ->
        current + orderedIds.mapIndexedNotNull { index, id ->
            current[id]?.let { id to it.copy(sortOrder = index) }
        }
    }

    override suspend fun delete(id: String) = rows.update { it - id }
    override suspend fun getById(id: String): Attachment? = rows.value[id]
    override suspend fun getForEntry(entryId: String): List<Attachment> =
        rows.value.values.filter { it.entryId == entryId }.sortedBy { it.sortOrder }

    override fun observeForEntry(entryId: String): Flow<List<Attachment>> =
        rows.map { all -> all.values.filter { it.entryId == entryId }.sortedBy { it.sortOrder } }

    override suspend fun count() = rows.value.size
    override fun observeCovers(): Flow<Map<String, String>> = rows.map { all ->
        all.values.groupBy { it.entryId }.mapValues { (_, list) -> list.minBy { it.sortOrder }.localPath }
    }
}

fun image(uri: String, mime: String? = "image/jpeg", ext: String = "jpg") = PickedImage(uri, mime, ext)
