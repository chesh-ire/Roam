package com.example.roam.core.data

import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.richtext.RichTextBlock.Heading
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.produceIn

class JournalEntryRepositoryTest {
    @Test
    fun `every field round trips for every type`() = journalTest { journal ->
        journal.collections.create(collection("trip"))
        for (type in EntryType.entries) {
            val full = entry(type.name, content = text("Low tide"), collectionId = "trip", isPinned = true).copy(
                type = type,
                sourceUrl = "https://example.com",
                locationName = "Lisbon",
                createdAt = 1_790_000_000_000,
                updatedAt = 1_790_000_000_001,
            )
            journal.entries.create(full)
            assertEquals(full, journal.entries.getById(full.id))
        }
        val empty = entry("empty", title = null)
        journal.entries.create(empty)
        assertEquals(empty, journal.entries.getById("empty"))
        assertNull(journal.entries.getById("missing"))
    }

    @Test
    fun `update replaces the fields`() = journalTest { journal ->
        journal.entries.create(entry("a", title = "Old"))
        val changed = entry("a", title = null, content = text("New"), isPinned = true).copy(
            type = EntryType.FACT,
            updatedAt = 9,
        )
        journal.entries.update(changed)
        assertEquals(changed, journal.entries.getById("a"))
        assertTrue(journal.entries.search("old").first().isEmpty())
        assertEquals(listOf(changed), journal.entries.search("new").first())
    }

    @Test
    fun `entry and attachments are created together or not at all`() = journalTest { journal ->
        journal.entries.create(entry("a"), listOf(attachment("1", "a", 0), attachment("2", "a", 1)))
        assertEquals(listOf("1", "2"), journal.attachments.getForEntry("a").map { it.id })

        assertFails { journal.entries.create(entry("b"), listOf(attachment("3", "b"), attachment("1", "b"))) }
        assertNull(journal.entries.getById("b"))
        assertNull(journal.attachments.getById("3"))
    }

    @Test
    fun `entry cannot point to a missing collection`() = journalTest { journal ->
        assertFails { journal.entries.create(entry("a", collectionId = "missing")) }
    }

    @Test
    fun `pinned entries come first and then the newest`() = journalTest { journal ->
        journal.entries.create(entry("old", createdAt = 1))
        journal.entries.create(entry("pinned", createdAt = 2, isPinned = true))
        journal.entries.create(entry("tie-a", createdAt = 3))
        journal.entries.create(entry("tie-b", createdAt = 3))
        assertEquals(listOf("pinned", "tie-b", "tie-a", "old"), journal.entries.observeAll().first().map { it.id })
    }

    @Test
    fun `soft delete hides the entry but keeps its data`() = journalTest { journal ->
        journal.collections.create(collection("trip"))
        journal.entries.create(entry("a", collectionId = "trip"), listOf(attachment("1", "a")))
        journal.collections.update(collection("trip", cover = "1"))
        val food = journal.tags.getOrCreate(tag("food"))
        journal.tags.addToEntry(EntryTag("a", food.id))

        journal.entries.softDelete("a", deletedAt = 5)

        assertNull(journal.entries.getById("a"))
        assertNull(journal.entries.observeById("a").first())
        assertTrue(journal.entries.observeAll().first().isEmpty())
        assertTrue(journal.entries.observeByCollection("trip").first().isEmpty())
        assertTrue(journal.entries.search("a").first().isEmpty())
        assertNull(journal.collections.getById("trip")?.coverAttachmentId)
        assertEquals(1, journal.attachments.getForEntry("a").size)
        assertEquals(listOf(food), journal.tags.observeForEntry("a").first())
    }

    @Test
    fun `saving a stale copy does not restore a deleted entry`() = journalTest { journal ->
        journal.entries.create(entry("a"))
        journal.entries.softDelete("a", deletedAt = 5)
        journal.entries.update(entry("a", title = "Stale"))
        assertNull(journal.entries.getById("a"))
    }

    @Test
    fun `search matches what the reader sees`() = journalTest { journal ->
        journal.entries.create(entry("title", title = "Évora 100% cork_oak", createdAt = 2))
        journal.entries.create(entry("text", title = null, content = text("The road to ÉVORA"), createdAt = 1))

        suspend fun search(query: String) = journal.entries.search(query).first().map { it.id }
        assertEquals(listOf("title", "text"), search("évora"))
        assertEquals(listOf("title"), search("100%"))
        assertEquals(listOf("title"), search("CORK_"))
        assertTrue(search("0_").isEmpty())
        assertTrue(search("paragraph").isEmpty())
    }

    @Test
    fun `rich text survives storage`() = journalTest { journal ->
        val document = RichTextDocument(
            listOf(Heading(1, listOf(RichTextSpan("Tides", setOf(RichTextMark.Bold, RichTextMark.Italic))))),
        )
        journal.entries.create(entry("a", content = RichTextCodec.encode(document)))
        val stored = journal.entries.getById("a")!!.content!!
        assertEquals(RichTextDecodeResult.Success(document), RichTextCodec.decode(stored))
    }

    @Test
    fun `corrupt rows do not break the journal`() = journalTest { journal ->
        journal.entries.create(entry("good", createdAt = 1))
        journal.entries.create(entry("bad", createdAt = 2))
        journal.driver.execute(
            null, "UPDATE journal_entry SET content = '{broken', type = 'HOLOGRAM' WHERE id = 'bad'", 0,
        )
        val (bad, good) = journal.entries.observeAll().first()
        assertEquals("good", good.id)
        assertEquals(EntryType.NOTE, bad.type)
        assertEquals(RichTextDecodeResult.Malformed, RichTextCodec.decode(bad.content!!))
        journal.entries.update(bad.copy(isPinned = true))
        assertEquals("{broken", journal.entries.getById("bad")?.content)
    }

    @Test
    fun `observers see each change`() = journalTest { journal ->
        val all = journal.entries.observeAll().produceIn(backgroundScope)
        val one = journal.entries.observeById("a").produceIn(backgroundScope)
        val found = journal.entries.search("tide").produceIn(backgroundScope)
        assertEquals(emptyList(), all.receive())
        assertNull(one.receive())
        assertEquals(emptyList(), found.receive())

        val created = entry("a", title = "Tide")
        journal.entries.create(created)
        assertEquals(listOf(created), all.receive())
        assertEquals(created, one.receive())
        assertEquals(listOf(created), found.receive())

        val renamed = created.copy(title = "Harbour")
        journal.entries.update(renamed)
        assertEquals(listOf(renamed), all.receive())
        assertEquals(renamed, one.receive())
        assertEquals(emptyList(), found.receive())

        journal.entries.softDelete("a", deletedAt = 5)
        assertEquals(emptyList(), all.receive())
        assertNull(one.receive())
    }
}
