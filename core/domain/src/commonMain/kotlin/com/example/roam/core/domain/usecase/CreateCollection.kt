package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.repository.CollectionRepository
import kotlin.time.Clock

/** Creates an empty collection. Its cover is chosen later, from attachments of its entries. */
class CreateCollection(
    private val collections: CollectionRepository,
    private val clock: Clock = Clock.System,
    private val ids: IdGenerator = IdGenerator.Uuids,
) {
    suspend operator fun invoke(name: String, description: String? = null): DomainResult<Collection> {
        val validName = name.trimmedOrNull() ?: return DomainResult.Failure(DomainError.BlankName)
        val now = clock.now().toEpochMilliseconds()
        val collection = Collection(
            id = ids.newId(),
            name = validName,
            description = description.trimmedOrNull(),
            coverAttachmentId = null,
            createdAt = now,
            updatedAt = now,
        )
        collections.create(collection)
        return DomainResult.Success(collection)
    }
}
