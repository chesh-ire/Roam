package com.example.roam.platform.media

import android.content.Context
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import java.io.File
import java.io.IOException
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opens the system document picker filtered to ZIPs and copies the choice into the app cache. */
internal class AndroidArchivePicker(private val context: Context) : ArchivePicker {
    override suspend fun pickArchive(): String? {
        val uri = awaitResult(
            registryKey("pickArchive"),
            OpenDocument(),
            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
        ) ?: return null
        return withContext(Dispatchers.IO) { copyToCache(uri) }
    }

    private fun copyToCache(uri: Uri): String {
        val directory = File(context.cacheDir, "import").apply { mkdirs() }
        directory.listFiles()?.forEach { it.delete() } // left from an earlier import
        val destination = File(directory, "${Uuid.random()}.zip")
        try {
            val source = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
            source.use { input -> destination.outputStream().use { output -> input.copyTo(output) } }
            return destination.absolutePath
        } catch (e: Exception) {
            destination.delete()
            throw e // reported to the user, unlike a cancelled choice
        }
    }
}
