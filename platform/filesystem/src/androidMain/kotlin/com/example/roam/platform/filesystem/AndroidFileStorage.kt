package com.example.roam.platform.filesystem

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Stores files under the app's private `filesDir`, which the system clears on uninstall. */
internal class AndroidFileStorage(private val context: Context) : FileStorage {
    private val root: File get() = context.filesDir

    override suspend fun write(relativePath: String, bytes: ByteArray) = withContext(Dispatchers.IO) {
        resolve(relativePath).apply { parentFile?.mkdirs() }.writeBytes(bytes)
    }

    override suspend fun read(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        resolve(relativePath).takeIf { it.exists() }?.readBytes()
    }

    override suspend fun exists(relativePath: String): Boolean =
        withContext(Dispatchers.IO) { resolve(relativePath).exists() }

    override suspend fun delete(relativePath: String): Boolean =
        withContext(Dispatchers.IO) { resolve(relativePath).delete() }

    override suspend fun importUnique(sourceUri: String, directory: String, extension: String): String =
        withContext(Dispatchers.IO) {
            val relativePath = uniqueRelativePath(directory, extension)
            val destination = resolve(relativePath).apply { parentFile?.mkdirs() }
            try {
                openSource(sourceUri).use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
            } catch (e: Exception) {
                destination.delete() // leave nothing partial behind
                throw MediaImportException("Could not import $sourceUri", e)
            }
            relativePath
        }

    override fun absolutePath(relativePath: String): String = resolve(relativePath).absolutePath

    override suspend fun directorySize(relativeDirectory: String): Long = withContext(Dispatchers.IO) {
        resolve(relativeDirectory).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun resolve(relativePath: String) = File(root, relativePath)

    private fun openSource(sourceUri: String) = when {
        sourceUri.startsWith("content://") || sourceUri.startsWith("file://") ->
            context.contentResolver.openInputStream(Uri.parse(sourceUri))
                ?: throw FileNotFoundException(sourceUri)
        else -> File(sourceUri).inputStream()
    }
}
