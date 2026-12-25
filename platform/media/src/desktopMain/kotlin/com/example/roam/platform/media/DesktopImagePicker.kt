package com.example.roam.platform.media

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ImageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "tiff", "heic", "heif")

/** A native file-open dialog filtered to images, allowing multiple selection. */
internal class DesktopImagePicker : ImagePicker {
    override suspend fun pickImages(maxItems: Int): List<PickedImage> = withContext(Dispatchers.Default) {
        val dialog = FileDialog(null as Frame?, "Add photographs", FileDialog.LOAD).apply {
            isMultipleMode = maxItems > 1
            setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase(Locale.ROOT) in ImageExtensions }
        }
        dialog.isVisible = true // blocks until the user chooses or cancels
        dialog.files.orEmpty()
            .filter { it.isFile }
            .take(maxItems.coerceAtLeast(1))
            .map { it.toPickedImage() }
    }

    private fun File.toPickedImage(): PickedImage {
        val extension = extension.lowercase(Locale.ROOT).ifEmpty { "jpg" }
        val mimeType = when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            else -> null
        }
        return PickedImage(absolutePath, mimeType, extension)
    }
}
