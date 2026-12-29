package com.example.roam.platform.filesystem

import java.io.File
import java.net.URI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Stores files under the per-user application data directory, beside the desktop database. */
internal class DesktopFileStorage(private val root: File = defaultMediaRoot()) : FileStorage {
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
                source(sourceUri).inputStream().use { input ->
                    destination.outputStream().use { output -> input.copyTo(output) }
                }
            } catch (e: Exception) {
                destination.delete()
                throw MediaImportException("Could not import $sourceUri", e)
            }
            relativePath
        }

    override fun absolutePath(relativePath: String): String = resolve(relativePath).absolutePath

    override suspend fun directorySize(relativeDirectory: String): Long = withContext(Dispatchers.IO) {
        resolve(relativeDirectory).walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun resolve(relativePath: String) = File(root, relativePath)

    private fun source(sourceUri: String): File =
        if (sourceUri.startsWith("file:")) File(URI(sourceUri)) else File(sourceUri)

    companion object {
        fun defaultMediaRoot(): File {
            val home = System.getProperty("user.home")
            val os = System.getProperty("os.name").lowercase()
            val base = when {
                "mac" in os -> File(home, "Library/Application Support/Roam")
                "win" in os -> File(System.getenv("APPDATA") ?: home, "Roam")
                else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "Roam")
            }
            return File(base, "media")
        }
    }
}
