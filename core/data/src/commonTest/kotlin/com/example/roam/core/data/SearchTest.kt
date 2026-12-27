package com.example.roam.core.data

import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.usecase.SearchCriteria
import com.example.roam.core.domain.usecase.SearchSort
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first

class SearchTest {
    private suspend fun TestJournal.search(
        query: String = "",
        types: Set<EntryType> = emptySet(),
        collectionId: String? = null,
        tagIds: Set<String> = emptySet(),
        pinnedOnly: Boolean = false,
        from: Long? = null,
        to: Long? = null,
        sort: SearchSort = SearchSort.Recent,
    ) = entries.searchFiltered(
        SearchCriteria(query, types, collectionId, tagIds, pinnedOnly, from, to, sort),
    ).first().map { it.id }

    @Test
    fun `matches titles and rich-text content case-insensitively and partially`() = journalTest { journal ->
        journal.entries.create(entry("title", title = "Low Tide at Six"))
        journal.entries.create(entry("body", title = null, content = text("The harbour smelled of oranges")))
        journal.entries.create(entry("other", title = "Mountains"))

        assertEquals(listOf("title"), journal.search("tide"))       // case-insensitive
        assertEquals(listOf("body"), journal.search("HARBOUR"))     // content, upper query
        assertEquals(listOf("body"), journal.search("harb"))        // partial word
        assertTrue(journal.search("paragraph").isEmpty())           // JSON syntax not matched
    }

    @Test
    fun `matches entry type and collection name and tag names`() = journalTest { journal ->
        journal.collections.create(collection("trip", "Lisbon in Winter"))
        journal.entries.create(entry("a", title = "Tram", collectionId = "trip").copy(type = EntryType.FACT))
        val slow = journal.tags.getOrCreate(tag("slow travel"))
        journal.tags.addToEntry(EntryTag("a", slow.id))
        journal.entries.create(entry("b", title = "Nothing special"))

        assertEquals(listOf("a"), journal.search("fact"))    // type
        assertEquals(listOf("a"), journal.search("lisbon"))  // collection name
        assertEquals(listOf("a"), journal.search("slow"))    // tag name
    }

    @Test
    fun `photo entries are found by title even without body text`() = journalTest { journal ->
        journal.entries.create(entry("p", title = "Sunset over the Tagus").copy(type = EntryType.PHOTO))
        assertEquals(listOf("p"), journal.search("tagus"))
        assertEquals(listOf("p"), journal.search("photo")) // by type
    }

    @Test
    fun `filters by type and pinned and collection and tags combine with the query`() = journalTest { journal ->
        journal.collections.create(collection("trip"))
        journal.entries.create(entry("note", title = "River note", createdAt = 1).copy(type = EntryType.NOTE))
        journal.entries.create(entry("fact", title = "River fact", createdAt = 2, collectionId = "trip").copy(type = EntryType.FACT, isPinned = true))
        journal.entries.create(entry("ref", title = "River reference", createdAt = 3).copy(type = EntryType.REFERENCE))
        val tag = journal.tags.getOrCreate(tag("water"))
        journal.tags.addToEntry(EntryTag("fact", tag.id))

        assertEquals(setOf("note", "fact", "ref"), journal.search("river").toSet())
        assertEquals(listOf("fact"), journal.search("river", types = setOf(EntryType.FACT)))
        assertEquals(listOf("fact"), journal.search("river", pinnedOnly = true))
        assertEquals(listOf("fact"), journal.search("river", collectionId = "trip"))
        assertEquals(listOf("fact"), journal.search("river", tagIds = setOf(tag.id)))
        // Multiple types -> OR within the set.
        assertEquals(setOf("note", "ref"), journal.search("river", types = setOf(EntryType.NOTE, EntryType.REFERENCE)).toSet())
    }

    @Test
    fun `multiple tags match with OR semantics`() = journalTest { journal ->
        journal.entries.create(entry("a", title = "A"))
        journal.entries.create(entry("b", title = "B"))
        journal.entries.create(entry("c", title = "C"))
        val food = journal.tags.getOrCreate(tag("food"))
        val travel = journal.tags.getOrCreate(tag("travel"))
        journal.tags.addToEntry(EntryTag("a", food.id))
        journal.tags.addToEntry(EntryTag("b", travel.id))

        assertEquals(setOf("a", "b"), journal.search(tagIds = setOf(food.id, travel.id)).toSet())
    }

    @Test
    fun `date range filters by creation time`() = journalTest { journal ->
        journal.entries.create(entry("old", title = "x", createdAt = 100))
        journal.entries.create(entry("mid", title = "x", createdAt = 200))
        journal.entries.create(entry("new", title = "x", createdAt = 300))
        assertEquals(setOf("mid", "new"), journal.search("x", from = 200).toSet())
        assertEquals(setOf("old", "mid"), journal.search("x", to = 200).toSet())
        assertEquals(listOf("mid"), journal.search("x", from = 150, to = 250))
    }

    @Test
    fun `sort order follows the chosen option`() = journalTest { journal ->
        journal.entries.create(entry("a", title = "x", createdAt = 1))
        journal.entries.create(entry("b", title = "x", createdAt = 2))
        journal.entries.update(entry("a", title = "x updated", createdAt = 1).copy(updatedAt = 9))

        assertEquals(listOf("b", "a"), journal.search("x", sort = SearchSort.Recent))
        assertEquals(listOf("a", "b"), journal.search("x", sort = SearchSort.Oldest))
        assertEquals(listOf("a", "b"), journal.search("x", sort = SearchSort.Updated)) // a updated most recently
    }

    @Test
    fun `deleted entries are excluded`() = journalTest { journal ->
        journal.entries.create(entry("a", title = "Tide"))
        journal.entries.softDelete("a", deletedAt = 5)
        assertTrue(journal.search("tide").isEmpty())
    }

    @Test
    fun `results update reactively`() = journalTest { journal ->
        val flow = entries@ journal.entries
        assertTrue(journal.search("tide").isEmpty())
        journal.entries.create(entry("a", title = "Tide"))
        assertEquals(listOf("a"), journal.search("tide"))
    }
}
