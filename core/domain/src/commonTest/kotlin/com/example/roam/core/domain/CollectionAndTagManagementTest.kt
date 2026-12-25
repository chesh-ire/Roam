package com.example.roam.core.domain

import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.AssignEntryToCollection
import com.example.roam.core.domain.usecase.CreateCollection
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.CreateTag
import com.example.roam.core.domain.usecase.DeleteCollection
import com.example.roam.core.domain.usecase.DeleteTag
import com.example.roam.core.domain.usecase.NewEntry
import com.example.roam.core.domain.usecase.ObserveEntriesByTag
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import com.example.roam.core.domain.usecase.RenameTag
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class CollectionAndTagManagementTest {
    private val journal = FakeJournal()
    private val createEntry = CreateEntry(journal.entries, journal.collections, journal.clock)
    private val createCollection = CreateCollection(journal.collections, journal.clock)
    private val deleteCollection = DeleteCollection(journal.collections)
    private val assign = AssignEntryToCollection(journal.entries, journal.collections, journal.clock)
    private val createTag = CreateTag(journal.tags)
    private val renameTag = RenameTag(journal.tags)
    private val deleteTag = DeleteTag(journal.tags)
    private val addTag = AddTagToEntry(journal.entries, journal.tags)
    private val removeTag = RemoveTagFromEntry(journal.entries, journal.tags)
    private val entriesByTag = ObserveEntriesByTag(journal.entries)

    private suspend fun entry(title: String) = createEntry(NewEntry(EntryType.NOTE, title = title)).value().id

    // Collections

    @Test
    fun `deleting a collection unassigns its entries but keeps them`() = runTest {
        val trip = createCollection("Lisbon").value()
        val id = entry("Tide")
        assign(id, trip.id).value()
        assertEquals(listOf(id), journal.entries.observeByCollection(trip.id).first().map { it.id })

        deleteCollection(trip.id)
        assertEquals(null, journal.collections.getById(trip.id))
        assertEquals(id, journal.entries.getById(id)?.id) // entry kept
        assertEquals(null, journal.entries.getById(id)?.collectionId) // unassigned
    }

    @Test
    fun `assigning moves an entry between collections and can clear it`() = runTest {
        val a = createCollection("A").value()
        val b = createCollection("B").value()
        val id = entry("Tide")

        assign(id, a.id).value()
        assign(id, b.id).value()
        assertEquals(b.id, journal.entries.getById(id)?.collectionId)
        assertEquals(emptyList(), journal.entries.observeByCollection(a.id).first())

        assign(id, null).value()
        assertEquals(null, journal.entries.getById(id)?.collectionId)
        assertEquals(DomainResult.Failure(DomainError.CollectionNotFound), assign(id, "missing"))
        assertEquals(DomainResult.Failure(DomainError.EntryNotFound), assign("missing", a.id))
    }

    @Test
    fun `entry counts update reactively`() = runTest {
        val trip = createCollection("Lisbon").value()
        assertTrue(journal.collections.observeEntryCounts().first().isEmpty())
        val id = entry("Tide")
        assign(id, trip.id).value()
        assertEquals(mapOf(trip.id to 1), journal.collections.observeEntryCounts().first())
    }

    // Tags

    @Test
    fun `creating and renaming normalizes and prevents duplicates`() = runTest {
        val slow = createTag(" Slow  Travel ").value()
        assertEquals("Slow Travel" to "slow travel", slow.name to slow.normalizedName)
        assertEquals(slow, createTag("slow travel").value()) // reuse, no duplicate

        val food = createTag("Food").value()
        val renamed = renameTag(food.id, " cuisine ").value()
        assertEquals("cuisine", renamed.normalizedName)
        assertEquals("cuisine", journal.tagRows.value.getValue(food.id).normalizedName)

        assertEquals(DomainResult.Failure(DomainError.DuplicateName), renameTag(food.id, "SLOW travel"))
        assertEquals(DomainResult.Failure(DomainError.BlankName), renameTag(food.id, "   "))
        // Renaming to its own current name is allowed.
        assertEquals("cuisine", renameTag(food.id, "Cuisine").value().normalizedName)
    }

    @Test
    fun `an entry can carry several tags without duplicates and browse by tag`() = runTest {
        val one = entry("One")
        val two = entry("Two")
        addTag(one, "food").value()
        addTag(one, "food").value() // duplicate relationship ignored
        addTag(one, "travel").value()
        addTag(two, "food").value()

        assertEquals(2, journal.tags.observeForEntry(one).first().size)
        assertEquals(1, journal.entryTagRows.value.count { it.entryId == one && journal.tagRows.value.values.first { t -> t.id == it.tagId }.normalizedName == "food" })

        val food = journal.tags.observeAll().first().first { it.normalizedName == "food" }
        assertEquals(setOf(one, two), entriesByTag(food.id).first().map { it.id }.toSet())

        removeTag(one, food.id).value()
        assertEquals(listOf("travel"), journal.tags.observeForEntry(one).first().map { it.normalizedName })
        assertEquals(listOf(two), entriesByTag(food.id).first().map { it.id })
    }

    @Test
    fun `deleting a tag removes it from entries and from browsing`() = runTest {
        val id = entry("One")
        val food = addTag(id, "food").value()
        assertEquals(listOf(id), entriesByTag(food.id).first().map { it.id })

        deleteTag(food.id)
        assertTrue(journal.tags.observeForEntry(id).first().isEmpty())
        assertTrue(entriesByTag(food.id).first().isEmpty())
        assertTrue(journal.tags.observeAll().first().isEmpty())
    }
}
