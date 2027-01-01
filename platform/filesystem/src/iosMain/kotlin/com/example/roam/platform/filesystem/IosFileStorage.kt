package com.example.roam.platform.filesystem

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

/** Stores files under the app container's Documents directory (per-app, backed up). */
@OptIn(ExperimentalForeignApi::class)
internal class IosFileStorage : FileStorage {
    private val fileManager = NSFileManager.defaultManager

    private val root: String =
        NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String

    override suspend fun write(relativePath: String, bytes: ByteArray) = withContext(Dispatchers.Default) {
        val path = absolutePath(relativePath)
        ensureParent(path)
        if (!bytes.toNSData().writeToFile(path, atomically = true)) {
            throw MediaImportException("Could not write $relativePath") // e.g. the disk is full
        }
    }

    override suspend fun read(relativePath: String): ByteArray? = withContext(Dispatchers.Default) {
        NSData.dataWithContentsOfFile(absolutePath(relativePath))?.toByteArray()
    }

    override suspend fun exists(relativePath: String): Boolean =
        withContext(Dispatchers.Default) { fileManager.fileExistsAtPath(absolutePath(relativePath)) }

    override suspend fun delete(relativePath: String): Boolean = withContext(Dispatchers.Default) {
        val path = absolutePath(relativePath)
        if (!fileManager.fileExistsAtPath(path)) false else fileManager.removeItemAtPath(path, error = null)
    }

    override suspend fun importUnique(sourceUri: String, directory: String, extension: String): String =
        withContext(Dispatchers.Default) {
            val relativePath = uniqueRelativePath(directory, extension)
            val destination = absolutePath(relativePath)
            ensureParent(destination)
            val source = sourcePath(sourceUri)
            val copied = fileManager.copyItemAtPath(source, toPath = destination, error = null)
            if (!copied) {
                fileManager.removeItemAtPath(destination, error = null)
                throw MediaImportException("Could not import $sourceUri")
            }
            relativePath
        }

    override fun absolutePath(relativePath: String): String = "$root/$relativePath"

    override suspend fun directorySize(relativeDirectory: String): Long = withContext(Dispatchers.Default) {
        val base = absolutePath(relativeDirectory)
        val enumerator = fileManager.enumeratorAtPath(base) ?: return@withContext 0L
        var total = 0L
        while (true) {
            val name = enumerator.nextObject() as? String ?: break
            val attrs = fileManager.attributesOfItemAtPath("$base/$name", error = null) ?: continue
            total += (attrs[platform.Foundation.NSFileSize] as? platform.Foundation.NSNumber)?.longLongValue ?: 0L
        }
        total
    }

    private fun ensureParent(path: String) {
        val parent = path.substringBeforeLast('/', missingDelimiterValue = "")
        if (parent.isNotEmpty()) {
            fileManager.createDirectoryAtPath(parent, withIntermediateDirectories = true, attributes = null, error = null)
        }
    }

    private fun sourcePath(sourceUri: String): String =
        if (sourceUri.startsWith("file:")) NSURL.URLWithString(sourceUri)?.path ?: sourceUri else sourceUri
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData =
    if (isEmpty()) NSData() // an empty array has no first element to point to
    else usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = size.toULong()) }

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
    return bytes
}
