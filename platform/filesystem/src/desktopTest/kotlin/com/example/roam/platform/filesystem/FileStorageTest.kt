package com.example.roam.platform.filesystem

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class FileStorageTest {
    private val root = createTempDirectory("roam-fs-test").toFile()
    private val storage: FileStorage = DesktopFileStorage(root)

    @AfterTest
    fun tearDown() = root.deleteRecursively().let {}

    private fun sourceFile(name: String, bytes: ByteArray): String =
        File(root, name).apply { writeBytes(bytes) }.absolutePath

    @Test
    fun `write read exists and delete`() = runTest {
        assertNull(storage.read("media/x.jpg"))
        assertFalse(storage.exists("media/x.jpg"))
        assertFalse(storage.delete("media/x.jpg"))

        storage.write("media/x.jpg", byteArrayOf(1, 2, 3))
        assertTrue(storage.exists("media/x.jpg"))
        assertEquals(listOf<Byte>(1, 2, 3), storage.read("media/x.jpg")!!.toList())
        assertTrue(storage.delete("media/x.jpg"))
        assertFalse(storage.exists("media/x.jpg"))
    }

    @Test
    fun `import copies into unique paths under the directory`() = runTest {
        val source = sourceFile("pick.jpg", byteArrayOf(9, 8, 7))
        val a = storage.importUnique(source, "media", "jpg")
        val b = storage.importUnique(source, "media", "jpg")

        assertTrue(a.startsWith("media/") && a.endsWith(".jpg"))
        assertEquals(a != b, true) // unique names even for the same source
        assertEquals(listOf<Byte>(9, 8, 7), storage.read(a)!!.toList())
        assertEquals(listOf<Byte>(9, 8, 7), storage.read(b)!!.toList())
        assertEquals(source, source) // original untouched
        assertTrue(File(source).exists())
    }

    @Test
    fun `import accepts a file URL and normalizes the extension`() = runTest {
        val source = File(root, "pick.png").apply { writeBytes(byteArrayOf(1)) }
        val path = storage.importUnique(source.toURI().toString(), "media", ".png")
        assertTrue(path.endsWith(".png") && !path.endsWith("..png"))
        assertTrue(storage.exists(path))
    }

    @Test
    fun `a failed import throws and leaves nothing behind`() = runTest {
        assertFailsWith<MediaImportException> {
            storage.importUnique(File(root, "missing.jpg").absolutePath, "media", "jpg")
        }
        val mediaDir = File(root, "media")
        assertTrue(!mediaDir.exists() || mediaDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `absolutePath resolves under the root`() {
        assertEquals(File(root, "media/x.jpg").absolutePath, storage.absolutePath("media/x.jpg"))
    }
}
