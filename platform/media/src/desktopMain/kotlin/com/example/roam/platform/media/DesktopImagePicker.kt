package com.example.roam.platform.media

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ImageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "tif", "tiff", "heic", "heif")

/** A native file-open dialog filtered to images, allowing multiple selection. */
internal class DesktopImagePicker : ImagePicker {
    override suspend fun pickImages(maxItems: Int): List<PickedImage> = withContext(Dispatchers.Default) {
        val dialog = FileDialog(null as Frame?, "Add photographs", FileDialog.LOAD).apply {
            isMultipleMode = maxItems > 1
            setFilenameFilter { _, name -> isImage(name) }
        }
        dialog.isVisible = true // blocks until the user chooses or cancels
        dialog.files.orEmpty()
            .filter { it.isFile && isImage(it.name) } // Windows ignores the filename filter
            .take(maxItems.coerceAtLeast(1))
            .map { it.toPickedImage() }
    }

    private fun File.toPickedImage(): PickedImage {
        val extension = extension.lowercase(Locale.ROOT).ifEmpty { "jpg" }
        return PickedImage(absolutePath, imageMimeTypeFor(extension), extension)
    }

    private fun isImage(name: String) = name.substringAfterLast('.', "").lowercase(Locale.ROOT) in ImageExtensions
}
