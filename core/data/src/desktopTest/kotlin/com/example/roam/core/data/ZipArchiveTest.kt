package com.example.roam.core.data

import com.example.roam.core.data.export.ZipArchive
import java.io.File
import java.util.zip.ZipFile
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import okio.buffer
import okio.openZip

class ZipArchiveTest {
    private val directory = createTempDirectory("roam-zip-test").toFile()

    @AfterTest
    fun tearDown() = directory.deleteRecursively().let {}

    @Test
    fun `archives with more than 65535 files are complete`() {
        val count = 70_000 // a classic ZIP counts entries in 16 bits
        val file = File(directory, "many.zip")
        FileSystem.SYSTEM.sink(file.toOkioPath()).buffer().use { sink ->
            val zip = ZipArchive(sink)
            repeat(count) { zip.put("entries/$it.md", byteArrayOf(it.toByte())) }
            zip.finish()
        }
        ZipFile(file).use { assertEquals(count, it.size()) }
        val listed = FileSystem.SYSTEM.openZip(file.toOkioPath()).list("/entries".let { with(okio.Path) { it.toPath() } })
        assertEquals(count, listed.size)
    }
}
