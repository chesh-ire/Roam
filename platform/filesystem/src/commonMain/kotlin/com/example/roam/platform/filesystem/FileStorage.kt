package com.example.roam.platform.filesystem

/**
 * App-private file storage. Every `relativePath` is relative to the app's storage root
 * (for example `media/5f3c-….jpg`); implementations decide where that root lives, and it may move
 * between app updates, so only relative paths are persisted.
 */
interface FileStorage {
    suspend fun write(relativePath: String, bytes: ByteArray)

    /** Returns null if no file exists at [relativePath]. */
    suspend fun read(relativePath: String): ByteArray?

    suspend fun exists(relativePath: String): Boolean

    /** Returns true if a file was deleted, false if there was nothing there. */
    suspend fun delete(relativePath: String): Boolean

    /**
     * Copies the bytes at [sourceUri] (a picker URI, file URL or path) into [directory] under a
     * freshly generated unique name ending in `.[extension]`, and returns the new relative path.
     *
     * The copy is all-or-nothing: on any failure it throws [MediaImportException] and leaves no
     * partial file behind, so a failed import cannot orphan a file.
     */
    suspend fun importUnique(sourceUri: String, directory: String, extension: String): String

    /** The absolute filesystem path a stored [relativePath] resolves to, for image loaders. */
    fun absolutePath(relativePath: String): String

    /** The total size in bytes of the files stored under [relativeDirectory], or 0 if it is empty. */
    suspend fun directorySize(relativeDirectory: String): Long
}

/** A selected image could not be copied into app storage (missing, unreadable or write failed). */
class MediaImportException(message: String, cause: Throwable? = null) : Exception(message, cause)
