package com.example.roam.core.data

import com.example.roam.core.common.AppInfo
import com.example.roam.core.data.export.ZipJournalExporter
import com.example.roam.core.data.export.ZipJournalImporter
import com.example.roam.core.domain.export.ImportConflictPolicy
import com.example.roam.core.domain.export.ImportError
import com.example.roam.core.domain.export.ImportInspection
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextSpan
import com.example.roam.platform.filesystem.FileStorage
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first

class JournalImportTest {
    private val root = createTempDirectory("roam-import-test").toFile()
    private var nextId = 0
    private val ids = IdGenerator { "gen-${nextId++}" }
    private val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(1_700_000_000_000) }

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

    @AfterTest
    fun tearDown() = root.deleteRecursively().let {}

    private fun importer(journal: TestJournal) = ZipJournalImporter(journal.database, storage, ids, Dispatchers.Unconfined)
    private fun exporter(journal: TestJournal) = ZipJournalExporter(
        journal.entries, journal.collections, journal.tags, journal.attachments, storage, AppInfo("1.0"), clock, Dispatchers.Unconfined,
    )

    /** Writes a tiny custom zip for validation tests. */
    private fun zipWith(vararg files: Pair<String, ByteArray>): String {
        val file = File(root, "custom-${nextId++}.zip")
        ZipOutputStream(file.outputStream()).use { zos ->
            files.forEach { (name, bytes) -> zos.putNextEntry(ZipEntry(name)); zos.write(bytes); zos.closeEntry() }
        }
        return file.absolutePath
    }

    private fun manifest(format: String = "roam-journal-export", schema: Int = 1) =
        """{"format":"$format","schemaVersion":$schema,"exportedAt":1,"appVersion":"1.0","entryCount":0,"mediaCount":0}""".toByteArray()

    private val emptyJournal = """{"entries":[],"collections":[],"tags":[],"entryTags":[]}""".toByteArray()

    // --- Validation ---

    @Test
    fun `rejects a file that is not a zip`() = journalTest { journal ->
        val notZip = File(root, "x.zip").apply { writeText("hello") }.absolutePath
        assertEquals(ImportError.NotAnArchive, (importer(journal).inspect(notZip) as ImportInspection.Invalid).error)
    }

    @Test
    fun `rejects missing manifest, missing journal, bad format and future schema`() = journalTest { journal ->
        val imp = importer(journal)
        assertError(ImportError.MissingManifest, imp.inspect(zipWith("journal.json" to emptyJournal)))
        assertError(ImportError.MissingJournal, imp.inspect(zipWith("manifest.json" to manifest())))
        assertError(ImportError.UnknownFormat, imp.inspect(zipWith("manifest.json" to manifest(format = "something-else"), "journal.json" to emptyJournal)))
        assertError(ImportError.UnsupportedVersion, imp.inspect(zipWith("manifest.json" to manifest(schema = 99), "journal.json" to emptyJournal)))
        assertError(ImportError.Malformed, imp.inspect(zipWith("manifest.json" to manifest(), "journal.json" to "{ not json".toByteArray())))
    }

    @Test
    fun `rejects path traversal in media references`() = journalTest { journal ->
        val journalJson = """{"entries":[{"id":"e1","title":"x","type":"NOTE","content":null,"collectionId":null,"sourceUrl":null,"locationName":null,"createdAt":1,"updatedAt":1,"isPinned":false,"attachments":[{"id":"a1","mediaPath":"../../etc/passwd","mimeType":"image/jpeg","caption":null,"sortOrder":0,"createdAt":1,"available":true}]}],"collections":[],"tags":[],"entryTags":[]}"""
        assertError(ImportError.UnsafePaths, importer(journal).inspect(zipWith("manifest.json" to manifest(), "journal.json" to journalJson.toByteArray())))
    }

    // --- Round trip & restore ---

    @Test
    fun `exports then imports into a fresh journal, preserving ids, content and relationships`() = journalTest { source ->
        source.collections.create(collection("trip", "Lisbon"))
        val document = RichTextDocument(listOf(Paragraph(listOf(RichTextSpan("Low tide")))))
        source.entries.create(entry("e1", title = "Tide", content = RichTextCodec.encode(document), collectionId = "trip"))
        File(root, "media/orig.jpg").apply { parentFile.mkdirs() }.writeBytes(byteArrayOf(7, 7, 7))
        source.attachments.add(listOf(attachment("att1", "e1", 0).copy(localPath = "media/orig.jpg", caption = "Shore")))
        val tag = source.tags.getOrCreate(tag("slow travel"))
        source.tags.addToEntry(EntryTag("e1", tag.id))

        val archive = storage.absolutePath(exporter(source).export().archiveRelativePath)

        journalTest2 { target ->
            val preview = (importer(target).inspect(archive) as ImportInspection.Valid).preview
            assertEquals(1, preview.entryCount); assertEquals(1, preview.attachmentCount)
            assertEquals(1, preview.collectionCount); assertEquals(1, preview.tagCount)

            val result = importer(target).import(archive, ImportConflictPolicy.ImportAsNew)
            assertEquals(1, result.importedEntries); assertEquals(1, result.importedMedia)

            // Ids preserved (fresh journal, no clashes), content intact, relationships restored.
            val restored = target.entries.getById("e1")!!
            assertEquals("Tide", restored.title)
            assertEquals("trip", restored.collectionId)
            assertEquals(RichTextCodec.decode(restored.content!!), RichTextCodec.decode(source.entries.getById("e1")!!.content!!))
            val restoredAttachment = target.attachments.getForEntry("e1").single()
            assertEquals("Shore", restoredAttachment.caption)
            assertEquals(listOf<Byte>(7, 7, 7), storage.read(restoredAttachment.localPath)!!.toList()) // file copied
            assertEquals(listOf(tag.id), target.tags.observeForEntry("e1").first().map { it.id })
        }
    }

    @Test
    fun `re-importing keeps existing entries and imports conflicts under new ids`() = journalTest { journal ->
        journal.collections.create(collection("trip", "Lisbon"))
        journal.entries.create(entry("e1", title = "Original", collectionId = "trip"))
        val tag = journal.tags.getOrCreate(tag("food"))
        journal.tags.addToEntry(EntryTag("e1", tag.id))
        val archive = storage.absolutePath(exporter(journal).export().archiveRelativePath)

        // Skip policy: the existing entry stays, nothing duplicated.
        val skip = importer(journal).import(archive, ImportConflictPolicy.KeepExisting)
        assertEquals(0, skip.importedEntries); assertEquals(1, skip.skippedEntries)
        assertEquals("Original", journal.entries.getById("e1")?.title)

        // ImportAsNew: the conflicting entry comes in under a new id; the dedupable tag is reused.
        val asNew = importer(journal).import(archive, ImportConflictPolicy.ImportAsNew)
        assertEquals(1, asNew.importedEntries)
        assertEquals(0, asNew.importedTags) // "food" already exists -> reused, not duplicated
        assertEquals(2, journal.entries.observeAll().first().size) // original + new copy
        assertEquals(1, journal.tags.observeAll().first().size)
        // The new copy still carries the tag and belongs to a (new) collection, with relationships intact.
        val copy = journal.entries.observeAll().first().first { it.id != "e1" }
        assertEquals(listOf(tag.id), journal.tags.observeForEntry(copy.id).first().map { it.id })
        assertTrue(copy.collectionId != null && copy.collectionId != "trip")
    }

    @Test
    fun `missing media is reported and the entry imports without the file`() = journalTest { source ->
        source.entries.create(entry("e1", title = "Photos"))
        // The attachment exists in metadata but its file will be absent from the archive.
        source.attachments.add(listOf(attachment("att1", "e1", 0).copy(localPath = "media/gone.jpg")))
        val archive = storage.absolutePath(exporter(source).export().archiveRelativePath)

        journalTest2 { target ->
            val preview = (importer(target).inspect(archive) as ImportInspection.Valid).preview
            assertEquals(1, preview.missingMedia.size)
            val result = importer(target).import(archive, ImportConflictPolicy.ImportAsNew)
            assertEquals(0, result.importedMedia); assertEquals(1, result.missingMedia)
            assertEquals(1, target.entries.observeAll().first().size) // entry still imported
            assertTrue(target.attachments.getForEntry("e1").isEmpty()) // no file -> no attachment row
        }
    }

    @Test
    fun `a transaction failure rolls back the database and deletes copied media`() = journalTest { journal ->
        journal.entries.create(entry("existing", title = "Keep me"))
        val mediaBefore = File(root, "media").listFiles()?.size ?: 0

        // A hand-built archive with two entries sharing an id triggers a PK violation mid-transaction.
        val dupEntry = { id: String -> """{"id":"$id","title":"Dup","type":"NOTE","content":null,"collectionId":null,"sourceUrl":null,"locationName":null,"createdAt":1,"updatedAt":1,"isPinned":false,"attachments":[{"id":"a-$id","mediaPath":"media/$id.jpg","mimeType":"image/jpeg","caption":null,"sortOrder":0,"createdAt":1,"available":true}]}""" }
        val journalJson = """{"entries":[${dupEntry("dup")},${dupEntry("dup")}],"collections":[],"tags":[],"entryTags":[]}"""
        val archive = zipWith(
            "manifest.json" to manifest(),
            "journal.json" to journalJson.toByteArray(),
            "media/dup.jpg" to byteArrayOf(1, 2),
        )

        val threw = runCatching { importer(journal).import(archive, ImportConflictPolicy.ImportAsNew) }.isFailure
        assertTrue(threw)
        // Database rolled back: only the pre-existing entry remains, untouched.
        assertEquals(listOf("existing"), journal.entries.observeAll().first().map { it.id })
        // Media copied for this import was cleaned up.
        assertEquals(mediaBefore, File(root, "media").listFiles()?.size ?: 0)
    }

    private fun assertError(expected: ImportError, inspection: ImportInspection) =
        assertEquals(expected, (inspection as ImportInspection.Invalid).error)
}
