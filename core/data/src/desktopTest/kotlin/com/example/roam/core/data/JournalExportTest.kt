package com.example.roam.core.data

import com.example.roam.core.common.AppInfo
import com.example.roam.core.data.export.ZipJournalExporter
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.richtext.RichTextBlock.Heading
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan
import com.example.roam.platform.filesystem.FileStorage
import java.io.File
import java.util.zip.ZipFile
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class JournalExportTest {
    private val root = createTempDirectory("roam-export-test").toFile()
    private val storage: FileStorage = object : FileStorage {
        override suspend fun write(relativePath: String, bytes: ByteArray) {
            File(root, relativePath).apply { parentFile?.mkdirs() }.writeBytes(bytes)
        }
        override suspend fun read(relativePath: String) = File(root, relativePath).takeIf { it.exists() }?.readBytes()
        override suspend fun exists(relativePath: String) = File(root, relativePath).exists()
        override suspend fun delete(relativePath: String) = File(root, relativePath).delete()
        override suspend fun importUnique(sourceUri: String, directory: String, extension: String) = ""
        override fun absolutePath(relativePath: String) = File(root, relativePath).absolutePath
        override suspend fun directorySize(relativeDirectory: String) = 0L
    }
    private val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(1_700_000_000_000) }

    private fun exporter(journal: TestJournal) = ZipJournalExporter(
        journal.entries, journal.collections, journal.tags, journal.attachments,
        storage, AppInfo("9.9"), clock, Dispatchers.Unconfined,
    )

    private fun openArchive(relativePath: String) = ZipFile(File(root, relativePath))

    private fun ZipFile.text(name: String) = getInputStream(getEntry(name)).readBytes().decodeToString()

    @Test
    fun `exports manifest, entries, collections, tags, relationships and preserves rich text`() = journalTest { journal ->
        journal.collections.create(collection("trip", "Lisbon in Winter"))
        val document = RichTextDocument(
            listOf(
                Heading(2, listOf(RichTextSpan("Tides"))),
                Paragraph(listOf(RichTextSpan("Low at "), RichTextSpan("six", setOf(RichTextMark.Bold)))),
            ),
        )
        journal.entries.create(
            entry("e1", title = "Low tide", content = RichTextCodec.encode(document), collectionId = "trip").copy(
                type = EntryType.FACT, createdAt = 1_000, updatedAt = 2_000, isPinned = true,
            ),
        )
        journal.entries.create(entry("deleted", title = "Gone"))
        journal.entries.softDelete("deleted", deletedAt = 5)
        val tag = journal.tags.getOrCreate(tag("slow travel"))
        journal.tags.addToEntry(EntryTag("e1", tag.id))

        val result = exporter(journal).export()
        assertEquals(1, result.entryCount) // deleted excluded

        openArchive(result.archiveRelativePath).use { zip ->
            // Manifest
            val manifest = Json.parseToJsonElement(zip.text("manifest.json")).jsonObject
            assertEquals("roam-journal-export", manifest["format"]!!.jsonPrimitive.content)
            assertEquals("1", manifest["schemaVersion"]!!.jsonPrimitive.content)
            assertEquals("9.9", manifest["appVersion"]!!.jsonPrimitive.content)
            assertEquals("1700000000000", manifest["exportedAt"]!!.jsonPrimitive.content)

            // journal.json round-trips the entry, including its exact rich-text content and ids/timestamps.
            val data = Json.parseToJsonElement(zip.text("journal.json")).jsonObject
            val entry = data["entries"]!!.jsonArray.single().jsonObject
            assertEquals("e1", entry["id"]!!.jsonPrimitive.content)
            assertEquals("1000", entry["createdAt"]!!.jsonPrimitive.content)
            assertEquals("trip", entry["collectionId"]!!.jsonPrimitive.content)
            val restored = RichTextCodec.decode(entry["content"]!!.jsonPrimitive.content)
            assertEquals(RichTextDecodeResult.Success(document), restored)
            assertEquals("Lisbon in Winter", data["collections"]!!.jsonArray.single().jsonObject["name"]!!.jsonPrimitive.content)
            assertEquals("slow travel", data["tags"]!!.jsonArray.single().jsonObject["normalizedName"]!!.jsonPrimitive.content)
            val entryTag = data["entryTags"]!!.jsonArray.single().jsonObject
            assertEquals("e1" to tag.id, entryTag["entryId"]!!.jsonPrimitive.content to entryTag["tagId"]!!.jsonPrimitive.content)

            // Markdown is readable and keeps formatting.
            val md = zip.text("entries/entry-e1.md")
            assertTrue("# Low tide" in md)
            assertTrue("## Tides" in md)
            assertTrue("Low at **six**" in md)
            assertTrue("Collection: trip" in md)
        }
    }

    @Test
    fun `copies media with relative paths and ordering, reporting missing files`() = journalTest { journal ->
        journal.entries.create(entry("e1", title = "Photos"))
        storage.let { } // media files live under the storage root
        File(root, "media/a.jpg").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(1, 2, 3))
        journal.attachments.add(
            listOf(
                attachment("att-b", "e1", 1).copy(localPath = "media/missing.jpg", caption = "Second"),
                attachment("att-a", "e1", 0).copy(localPath = "media/a.jpg", caption = "First"),
            ),
        )

        val result = exporter(journal).export()
        assertEquals(1, result.mediaCount)
        assertEquals(listOf("media/image-att-b.jpg"), result.missingMedia)

        openArchive(result.archiveRelativePath).use { zip ->
            // Present file is copied; missing one is not, but both keep metadata in order.
            assertEquals(listOf<Byte>(1, 2, 3), zip.getInputStream(zip.getEntry("media/image-att-a.jpg")).readBytes().toList())
            assertEquals(null, zip.getEntry("media/image-att-b.jpg"))
            val entry = Json.parseToJsonElement(zip.text("journal.json")).jsonObject["entries"]!!.jsonArray.single().jsonObject
            val atts = entry["attachments"]!!.jsonArray
            assertEquals(listOf("att-a", "att-b"), atts.map { it.jsonObject["id"]!!.jsonPrimitive.content }) // sortOrder
            assertEquals(listOf("true", "false"), atts.map { it.jsonObject["available"]!!.jsonPrimitive.content })
            // The missing one is noted in Markdown, not linked as an image.
            val md = zip.text("entries/entry-e1.md")
            assertTrue("![First](../media/image-att-a.jpg)" in md)
            assertTrue("Second (file unavailable)" in md)
        }
    }

    @Test
    fun `an empty journal still produces a valid archive`() = journalTest { journal ->
        val result = exporter(journal).export()
        assertTrue(result.isEmpty)
        openArchive(result.archiveRelativePath).use { zip ->
            assertTrue(zip.getEntry("manifest.json") != null && zip.getEntry("journal.json") != null)
            val data = Json.parseToJsonElement(zip.text("journal.json")).jsonObject
            assertTrue(data["entries"]!!.jsonArray.isEmpty())
        }
    }

    @Test
    fun `a large export completes and every media file is intact`() = journalTest { journal ->
        val big = ByteArray(200_000) { (it % 251).toByte() }
        repeat(30) { i ->
            journal.entries.create(entry("e$i", title = "Entry $i"))
            File(root, "media/$i.jpg").apply { parentFile.mkdirs() }.writeBytes(big)
            journal.attachments.add(listOf(attachment("att-$i", "e$i", 0).copy(localPath = "media/$i.jpg")))
        }
        val result = exporter(journal).export()
        assertEquals(30, result.mediaCount)
        openArchive(result.archiveRelativePath).use { zip ->
            repeat(30) { i ->
                assertEquals(big.toList(), zip.getInputStream(zip.getEntry("media/image-att-$i.jpg")).readBytes().toList())
            }
        }
    }
}
