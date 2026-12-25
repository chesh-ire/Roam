package com.example.roam.core.domain.repository

import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.Tag
import kotlinx.coroutines.flow.Flow

/** Stores tags and which entries carry them. Lists are ordered by `normalizedName`. */
interface TagRepository {
    /**
     * Returns the stored tag with the same `normalizedName` as [tag], or stores [tag] if there is
     * none. Atomic, so concurrent calls cannot create duplicates.
     */
    suspend fun getOrCreate(tag: Tag): Tag

    /** The stored tag with this `normalizedName`, or null. */
    suspend fun findByNormalizedName(normalizedName: String): Tag?

    /** Renames a tag in place, keeping its id and its links to entries. */
    suspend fun rename(id: String, name: String, normalizedName: String)

    /** Deletes the tag and removes it from every entry. */
    suspend fun delete(id: String)

    /** Does nothing if the entry already has the tag. */
    suspend fun addToEntry(entryTag: EntryTag)

    /** Does nothing if the entry does not have the tag. */
    suspend fun removeFromEntry(entryTag: EntryTag)

    fun observeAll(): Flow<List<Tag>>

    fun observeForEntry(entryId: String): Flow<List<Tag>>
}
