package com.example.roam.platform.filesystem

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Offers a native Save dialog and copies the archive to the chosen location. */
internal class DesktopDocumentExporter : DocumentExporter {
    override suspend fun share(absolutePath: String, suggestedName: String, mimeType: String): ExportOutcome =
        withContext(Dispatchers.IO) {
            val source = File(absolutePath)
            if (!source.exists()) return@withContext ExportOutcome.Unavailable
            val dialog = FileDialog(null as Frame?, "Export journal", FileDialog.SAVE).apply {
                file = suggestedName
                isVisible = true
            }
            val directory = dialog.directory ?: return@withContext ExportOutcome.Cancelled
            val name = dialog.file ?: return@withContext ExportOutcome.Cancelled
            val destination = File(directory, name)
            try {
                source.copyTo(destination, overwrite = true)
            } catch (e: IOException) {
                destination.delete() // never leave something that looks like a complete backup
                throw e
            }
            source.delete() // the user has their copy, and nothing else reads this one
            ExportOutcome.Shared
        }
}
