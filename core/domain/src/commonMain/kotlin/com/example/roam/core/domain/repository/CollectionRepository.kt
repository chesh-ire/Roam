package com.example.roam.core.domain.repository

import com.example.roam.core.domain.model.Collection
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    suspend fun create(collection: Collection)

    suspend fun update(collection: Collection)

    /** Deletes the collection and keeps its entries, which no longer belong to one. */
    suspend fun delete(id: String)

    suspend fun getById(id: String): Collection?

    /** All collections, ordered by name. */
    fun observeAll(): Flow<List<Collection>>

    /** The number of live entries in each collection that has any, keyed by collection id. */
    fun observeEntryCounts(): Flow<Map<String, Int>>

    /** The cover image path of each collection that has one, keyed by collection id. */
    fun observeCovers(): Flow<Map<String, String>>

    suspend fun count(): Int
}
