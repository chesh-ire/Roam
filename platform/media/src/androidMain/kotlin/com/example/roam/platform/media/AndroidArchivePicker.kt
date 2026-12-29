package com.example.roam.platform.media

import android.content.Context
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import java.io.File
import kotlin.uuid.Uuid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Opens the system document picker filtered to ZIPs and copies the choice into the app cache. */
internal class AndroidArchivePicker(private val context: Context) : ArchivePicker {
    override suspend fun pickArchive(): String? {
        val activity = MediaHost.activity ?: throw NoActivityException()
        val uri = activity.awaitResult(
            registryKey("pickArchive"),
            OpenDocument(),
            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"),
        ) ?: return null
        return withContext(Dispatchers.IO) { copyToCache(uri) }
    }

    private fun copyToCache(uri: Uri): String? {
        val directory = File(context.cacheDir, "import").apply { mkdirs() }
        val destination = File(directory, "${Uuid.random()}.zip")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            destination.absolutePath
        } catch (_: Exception) {
            destination.delete()
            null
        }
    }
}
