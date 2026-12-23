package com.example.roam.core.data

import com.example.roam.core.domain.model.EntryTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn

class RelatedRepositoriesTest {
    // Attachments

    @Test
    fun `attachments can be added and changed and removed`() = journalTest { journal ->
        journal.entries.create(entry("a"))
        journal.attachments.add(listOf(attachment("1", "a", 0), attachment("2", "a", 1)))
        val captioned = attachment("1", "a").copy(caption = "Harbour", localPath = "media/new.jpg")
        journal.attachments.update(captioned)
        assertEquals(captioned, journal.attachments.getById("1"))

        journal.attachments.delete("1")
        assertNull(journal.attachments.getById("1"))
        assertEquals(listOf("2"), journal.attachments.getForEntry("a").map { it.id })
    }

    @Test
    fun `attachments need an entry and are added all or nothing`() = journalTest { journal ->
        journal.entries.create(entry("a"))
        assertFails { journal.attachments.add(listOf(attachment("1", "a"), attachment("2", "missing"))) }
        assertTrue(journal.attachments.getForEntry("a").isEmpty())
    }

    @Test
    fun `reordering is stored and leaves other entries alone`() = journalTest { journal ->
        journal.entries.create(entry("a"), listOf("1", "2", "3").mapIndexed { i, id -> attachment(id, "a", i) })
        journal.entries.create(entry("b"), listOf(attachment("4", "b", 7)))
        val observed = journal.attachments.observeForEntry("a").produceIn(backgroundScope)
        observed.receive()

        journal.attachments.reorder("a", listOf("3", "1", "2", "4"))
        assertEquals(listOf("3" to 0, "1" to 1, "2" to 2), observed.receive().map { it.id to it.sortOrder })
        assertEquals(7, journal.attachments.getById("4")?.sortOrder)
    }

    @Test
    fun `deleting an attachment clears it as a cover and notifies`() = journalTest { journal ->
        journal.entries.create(entry("a"), listOf(attachment("1", "a")))
        journal.collections.create(collection("trip", cover = "1"))
        val observed = journal.collections.observeAll().produceIn(backgroundScope)
        assertEquals("1", observed.receive().single().coverAttachmentId)

        journal.attachments.delete("1")
        assertNull(observed.receive().single().coverAttachmentId)
    }

    // Collections

    @Test
    fun `collections can be created and changed and listed by name`() = journalTest { journal ->
        journal.collections.create(collection("1", "porto"))
        journal.collections.create(collection("2", "Lisbon"))
        val changed = collection("1", "Azores").copy(description = "Islands", updatedAt = 4)
        journal.collections.update(changed)
        assertEquals(changed, journal.collections.getById("1"))
        journal.collections.create(collection("3", "braga"))
        assertEquals(listOf("Azores", "braga", "Lisbon"), journal.collections.observeAll().first().map { it.name })
        assertFails { journal.collections.create(collection("4", cover = "missing")) }
    }

    @Test
    fun `deleting a collection keeps its entries and notifies`() = journalTest { journal ->
        journal.collections.create(collection("trip"))
        journal.entries.create(entry("in", collectionId = "trip", createdAt = 2))
        journal.entries.create(entry("out", createdAt = 1))
        val inTrip = journal.entries.observeByCollection("trip").produceIn(backgroundScope)
        val all = journal.entries.observeAll().produceIn(backgroundScope)
        assertEquals(listOf("in"), inTrip.receive().map { it.id })
        all.receive()

        journal.collections.delete("trip")
        assertNull(journal.collections.getById("trip"))
        assertTrue(inTrip.receive().isEmpty())
        assertEquals(listOf("in" to null, "out" to null), all.receive().map { it.id to it.collectionId })
    }

    // Tags

    @Test
    fun `equivalent tags are stored once`() = journalTest { journal ->
        val first = journal.tags.getOrCreate(tag("1", "Slow Travel"))
        assertEquals(first, journal.tags.getOrCreate(tag("2", "slow  travel")))
        val food = journal.tags.getOrCreate(tag("3", "Food"))
        assertEquals(listOf(food, first), journal.tags.observeAll().first())
    }

    @Test
    fun `entry has a tag at most once`() = journalTest { journal ->
        journal.entries.create(entry("a"))
        journal.entries.create(entry("b"))
        val food = journal.tags.getOrCreate(tag("food"))
        repeat(2) { journal.tags.addToEntry(EntryTag("a", food.id)) }
        journal.tags.addToEntry(EntryTag("b", food.id))
        assertEquals(listOf(food), journal.tags.observeForEntry("a").first())

        repeat(2) { journal.tags.removeFromEntry(EntryTag("a", food.id)) }
        assertTrue(journal.tags.observeForEntry("a").first().isEmpty())
        assertEquals(listOf(food), journal.tags.observeForEntry("b").first())
        assertFails { journal.tags.addToEntry(EntryTag("a", "missing")) }
    }

    @Test
    fun `deleting a tag removes it from entries and notifies`() = journalTest { journal ->
        journal.entries.create(entry("a"))
        val food = journal.tags.getOrCreate(tag("food"))
        journal.tags.addToEntry(EntryTag("a", food.id))
        val observed = journal.tags.observeForEntry("a").produceIn(backgroundScope)
        assertEquals(listOf(food), observed.receive())

        journal.tags.delete(food.id)
        assertTrue(observed.receive().isEmpty())
        assertTrue(journal.tags.observeAll().first().isEmpty())
    }

    // Foreign keys: nothing hard-deletes entries yet, so check the schema directly.

    @Test
    fun `removing an entry row cascades to its attachments and tags`() = journalTest { journal ->
        journal.entries.create(entry("a"), listOf(attachment("1", "a")))
        journal.collections.create(collection("trip", cover = "1"))
        val food = journal.tags.getOrCreate(tag("food"))
        journal.tags.addToEntry(EntryTag("a", food.id))

        journal.driver.execute(null, "DELETE FROM journal_entry WHERE id = 'a'", 0)
        assertNull(journal.attachments.getById("1"))
        assertTrue(journal.tags.observeForEntry("a").first().isEmpty())
        assertEquals(listOf(food), journal.tags.observeAll().first())
        assertNull(journal.collections.getById("trip")?.coverAttachmentId)
    }
}
