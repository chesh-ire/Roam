package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.repository.CollectionRepository
import kotlinx.coroutines.flow.Flow

/** All collections, ordered by name. */
class ObserveCollections(private val collections: CollectionRepository) {
    operator fun invoke(): Flow<List<Collection>> = collections.observeAll()
}
