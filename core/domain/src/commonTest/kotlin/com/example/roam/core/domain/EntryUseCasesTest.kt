package com.example.roam.core.domain

import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.isValidId
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextSpan
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.DeleteEntry
import com.example.roam.core.domain.usecase.GetEntryById
import com.example.roam.core.domain.usecase.NewAttachment
import com.example.roam.core.domain.usecase.NewEntry
import com.example.roam.core.domain.usecase.ObserveEntries
import com.example.roam.core.domain.usecase.SearchEntries
import com.example.roam.core.domain.usecase.UpdateEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class EntryUseCasesTest {
    private val journal = FakeJournal()
    private val createEntry = CreateEntry(journal.entries, journal.collections, journal.clock)
    private val updateEntry = UpdateEntry(journal.entries, journal.attachments, journal.collections, journal.clock)
    private val deleteEntry = DeleteEntry(journal.entries, journal.clock)
    private val getEntryById = GetEntryById(journal.entries)
    private val observeEntries = ObserveEntries(journal.entries)
    private val searchEntries = SearchEntries(journal.entries)

    private val photo = NewAttachment("media/a.jpg", "image/jpeg")

    @Test
    fun `only canonical UUIDs are valid ids`() {
        assertTrue(isValidId(IdGenerator.Uuids.newId()))
        assertTrue(isValidId(MISSING_ID))
        for (id in listOf("", "entry-1", MISSING_ID.uppercase(), MISSING_ID.replace("-", ""), " $MISSING_ID")) {
            assertFalse(isValidId(id), id)
        }
    }

    @Test
    fun `entry with an invalid id is rejected`() = runTest {
        val create = CreateEntry(journal.entries, journal.collections, journal.clock, ids = { "not-a-uuid" })
        assertFailure(DomainError.InvalidId, create(NewEntry(EntryType.NOTE, title = "Tide")))
        assertTrue(journal.entryRows.value.isEmpty())
    }

    @Test
    fun `title or content or attachment alone is enough`() = runTest {
        createEntry(NewEntry(EntryType.THOUGHT, title = "Tide")).value()
        createEntry(NewEntry(EntryType.NOTE, content = text("Low at six"))).value()
        createEntry(NewEntry(EntryType.PHOTO, attachments = listOf(photo))).value()
        assertEquals(3, journal.entryRows.value.size)
    }

    @Test
    fun `entry with nothing in it is rejected`() = runTest {
        assertFailure(DomainError.EmptyEntry, createEntry(NewEntry(EntryType.NOTE)))
        // Metadata does not make an entry meaningful and neither does an empty document.
        assertFailure(
            DomainError.EmptyEntry,
            createEntry(NewEntry(EntryType.NOTE, title = "  ", content = text(" "), locationName = "Lisbon")),
        )
    }

    @Test
    fun `content that is not a rich text document is rejected`() = runTest {
        assertFailure(
            DomainError.InvalidContent,
            createEntry(NewEntry(EntryType.NOTE, title = "Tide", content = "<p>Low at six</p>")),
        )
    }

    @Test
    fun `blank fields are stored as null`() = runTest {
        val entry = createEntry(
            NewEntry(EntryType.NOTE, title = " Tide ", content = text(""), sourceUrl = " ", locationName = ""),
        ).value()
        assertEquals("Tide", entry.title)
        assertNull(entry.content)
        assertNull(entry.sourceUrl)
        assertNull(entry.locationName)
    }

    @Test
    fun `photo entry keeps several attachments in order`() = runTest {
        val entry = createEntry(
            NewEntry(EntryType.PHOTO, attachments = listOf(photo, photo.copy(localPath = "media/b.jpg"))),
        ).value()
        val stored = journal.attachments.getForEntry(entry.id)
        assertEquals(listOf("media/a.jpg" to 0, "media/b.jpg" to 1), stored.map { it.localPath to it.sortOrder })
        assertTrue(stored.all { isValidId(it.id) && it.createdAt == entry.createdAt })
    }

    @Test
    fun `attachment must be a typed file inside app storage`() = runTest {
        for (invalid in listOf("", "/var/a.jpg", "file:///a.jpg").map { photo.copy(localPath = it) } +
            photo.copy(mimeType = "")) {
            assertFailure(
                DomainError.InvalidAttachment,
                createEntry(NewEntry(EntryType.PHOTO, title = "Tide", attachments = listOf(invalid))),
            )
        }
    }

    @Test
    fun `collection is optional but must exist when given`() = runTest {
        assertNull(createEntry(NewEntry(EntryType.NOTE, title = "Loose")).value().collectionId)
        assertFailure(
            DomainError.CollectionNotFound,
            createEntry(NewEntry(EntryType.NOTE, title = "Lost", collectionId = MISSING_ID)),
        )

        val trip = CreateCollection(journal.collections, journal.clock)("Lisbon").value()
        val entry = createEntry(NewEntry(EntryType.NOTE, title = "Kept", collectionId = trip.id)).value()
        assertEquals(listOf(entry), observeEntries(trip.id).first())
        assertFailure(DomainError.CollectionNotFound, updateEntry(entry.copy(collectionId = MISSING_ID)))
        assertNull(updateEntry(entry.copy(collectionId = null)).value().collectionId)
    }

    @Test
    fun `update controls the timestamps`() = runTest {
        val entry = createEntry(NewEntry(EntryType.NOTE, title = "Tide")).value()
        assertEquals(1_000L to 1_000L, entry.createdAt to entry.updatedAt)

        journal.now = 2_000
        val updated = updateEntry(entry.copy(title = "High tide", createdAt = 5, updatedAt = 5, deletedAt = 5)).value()
        assertEquals(entry.copy(title = "High tide", updatedAt = 2_000), updated)
        assertEquals(updated, getEntryById(entry.id).value())
    }

    @Test
    fun `update may empty the text only while an attachment remains`() = runTest {
        val note = createEntry(NewEntry(EntryType.NOTE, title = "Tide")).value()
        assertFailure(DomainError.EmptyEntry, updateEntry(note.copy(title = "")))
        assertEquals(note, getEntryById(note.id).value())

        val captioned = createEntry(NewEntry(EntryType.PHOTO, title = "Tide", attachments = listOf(photo))).value()
        assertNull(updateEntry(captioned.copy(title = "")).value().title)
    }

    @Test
    fun `content from a newer app survives an update unchanged`() = runTest {
        val newer = """{"version":99,"blocks":[{"type":"map"}]}"""
        val entry = createEntry(NewEntry(EntryType.NOTE, content = newer)).value()
        assertEquals(newer, updateEntry(entry.copy(isPinned = true)).value().content)
    }

    @Test
    fun `damaged stored content does not block other edits`() = runTest {
        val entry = createEntry(NewEntry(EntryType.NOTE, title = "Tide")).value()
        val damaged = entry.copy(content = "{broken")
        journal.entries.update(damaged)
        assertEquals("{broken", updateEntry(damaged.copy(isPinned = true)).value().content)
        assertFailure(DomainError.InvalidContent, updateEntry(damaged.copy(content = "{worse")))
    }

    @Test
    fun `deleted entry is hidden but kept`() = runTest {
        val entry = createEntry(NewEntry(EntryType.NOTE, title = "Tide")).value()
        journal.now = 3_000
        deleteEntry(entry.id).value()

        assertEquals(3_000, journal.entryRows.value.getValue(entry.id).deletedAt)
        assertTrue(observeEntries().first().isEmpty())
        assertFailure(DomainError.EntryNotFound, getEntryById(entry.id))
        assertFailure(DomainError.EntryNotFound, updateEntry(entry))
        assertFailure(DomainError.EntryNotFound, deleteEntry(entry.id))
    }

    @Test
    fun `search trims the query and a blank one matches nothing`() = runTest {
        val entry = createEntry(NewEntry(EntryType.NOTE, content = text("Low tide at six"))).value()
        assertEquals(listOf(entry), searchEntries("  TIDE ").first())
        assertTrue(searchEntries("paragraph").first().isEmpty())
        assertTrue(searchEntries("  ").first().isEmpty())
    }

    private fun text(text: String) =
        RichTextCodec.encode(RichTextDocument(listOf(Paragraph(listOf(RichTextSpan(text))))))

    private fun assertFailure(error: DomainError, result: DomainResult<*>) =
        assertEquals(DomainResult.Failure(error), result)

    private companion object {
        const val MISSING_ID = "3f2b8c1e-5d4a-4b6f-9e7a-0c1d2e3f4a5b"
    }
}
