package com.example.roam.platform.filesystem

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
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
            source.copyTo(File(directory, name), overwrite = true)
            ExportOutcome.Shared
        }
}
