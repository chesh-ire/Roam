package com.example.roam.platform.media

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A native open dialog filtered to ZIP archives. */
internal class DesktopArchivePicker : ArchivePicker {
    override suspend fun pickArchive(): String? = withContext(Dispatchers.Default) {
        val dialog = FileDialog(null as Frame?, "Import journal", FileDialog.LOAD).apply {
            setFilenameFilter { _, name -> name.endsWith(".zip", ignoreCase = true) }
            isVisible = true
        }
        val directory = dialog.directory ?: return@withContext null
        val name = dialog.file ?: return@withContext null
        File(directory, name).absolutePath
    }
}
