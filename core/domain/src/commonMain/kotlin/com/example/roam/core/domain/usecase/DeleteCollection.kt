package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.repository.CollectionRepository

/** Deletes a collection. Its entries are kept and simply become unassigned. */
class DeleteCollection(private val collections: CollectionRepository) {
    suspend operator fun invoke(id: String) = collections.delete(id)
}
