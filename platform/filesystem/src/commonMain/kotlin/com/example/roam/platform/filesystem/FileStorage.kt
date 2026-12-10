package com.example.roam.platform.filesystem

/**
 * App-private file storage. All `path` arguments are relative to the app's storage
 * root (for example `media/2026/entry-42.jpg`); implementations decide where that root lives.
 */
interface FileStorage {
    suspend fun write(path: String, bytes: ByteArray)

    /** Returns null if no file exists at [path]. */
    suspend fun read(path: String): ByteArray?

    suspend fun exists(path: String): Boolean

    /** Returns true if a file was deleted. */
    suspend fun delete(path: String): Boolean

    /** Copies content from a platform URI (e.g. a picked photo) into app storage at [destinationPath]. */
    suspend fun importFrom(sourceUri: String, destinationPath: String)
}
