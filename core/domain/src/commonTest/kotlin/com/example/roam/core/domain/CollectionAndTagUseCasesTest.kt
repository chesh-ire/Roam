package com.example.roam.core.domain

import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.NewAttachment
import com.example.roam.core.domain.usecase.NewEntry
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import com.example.roam.core.domain.usecase.UpdateCollection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class CollectionAndTagUseCasesTest {
    private val journal = FakeJournal()
    private val createEntry = CreateEntry(journal.entries, journal.collections, journal.clock)
    private val createCollection = CreateCollection(journal.collections, journal.clock)
    private val updateCollection = UpdateCollection(journal.collections, journal.attachments, journal.clock)
    private val addTag = AddTagToEntry(journal.entries, journal.tags)
    private val removeTag = RemoveTagFromEntry(journal.entries, journal.tags)

    @Test
    fun `collection needs a name`() = runTest {
        assertEquals(DomainResult.Failure(DomainError.BlankName), createCollection(" "))
        val trip = createCollection(" Lisbon ", " ").value()
        assertEquals("Lisbon" to null, trip.name to trip.description)
        assertEquals(DomainResult.Failure(DomainError.BlankName), updateCollection(trip.copy(name = "")))
    }

    @Test
    fun `updating a collection keeps its creation time`() = runTest {
        val trip = createCollection("Lisbon").value()
        journal.now = 2_000
        val updated = updateCollection(trip.copy(name = "Porto", createdAt = 5)).value()
        assertEquals(trip.copy(name = "Porto", updatedAt = 2_000), updated)
        assertEquals(
            DomainResult.Failure(DomainError.CollectionNotFound),
            updateCollection(trip.copy(id = "missing")),
        )
    }

    @Test
    fun `collection cover must be an existing attachment`() = runTest {
        val trip = createCollection("Lisbon").value()
        assertEquals(
            DomainResult.Failure(DomainError.AttachmentNotFound),
            updateCollection(trip.copy(coverAttachmentId = "missing")),
        )
        createEntry(NewEntry(EntryType.PHOTO, attachments = listOf(NewAttachment("a.jpg", "image/jpeg")))).value()
        val cover = journal.attachmentRows.value.keys.single()
        assertEquals(cover, updateCollection(trip.copy(coverAttachmentId = cover)).value().coverAttachmentId)
    }

    @Test
    fun `tag names normalize case and whitespace`() {
        for (name in listOf("slow travel", " Slow  Travel ", "SLOW\tTRAVEL\n")) {
            assertEquals("slow travel", Tag.normalize(name))
        }
        assertEquals("Slow Travel", Tag.displayName(" Slow  Travel "))
    }

    @Test
    fun `equivalent tag names reuse one tag`() = runTest {
        val first = entryId("One")
        val second = entryId("Two")
        val tag = addTag(first, "Slow Travel").value()

        assertEquals(tag, addTag(first, " slow  travel").value())
        assertEquals(tag, addTag(second, "SLOW TRAVEL").value())
        assertEquals(1, journal.tagRows.value.size)
        assertEquals(2, journal.entryTagRows.value.size)
        assertEquals("Slow Travel", tag.name)
    }

    @Test
    fun `tagging needs a name and an existing entry`() = runTest {
        assertEquals(DomainResult.Failure(DomainError.BlankName), addTag(entryId("One"), "  "))
        assertEquals(DomainResult.Failure(DomainError.EntryNotFound), addTag("missing", "food"))
        assertEquals(DomainResult.Failure(DomainError.EntryNotFound), removeTag("missing", "tag"))
        assertTrue(journal.tagRows.value.isEmpty())
    }

    @Test
    fun `removing a tag affects only that entry`() = runTest {
        val first = entryId("One")
        val second = entryId("Two")
        val tag = addTag(first, "food").value()
        addTag(second, "food").value()

        removeTag(first, tag.id).value()
        assertTrue(journal.tags.observeForEntry(first).first().isEmpty())
        assertEquals(listOf(tag), journal.tags.observeForEntry(second).first())
    }

    private suspend fun entryId(title: String) = createEntry(NewEntry(EntryType.NOTE, title = title)).value().id
}
