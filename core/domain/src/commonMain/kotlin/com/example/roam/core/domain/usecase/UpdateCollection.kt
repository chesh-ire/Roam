package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import kotlin.time.Clock

/** Saves an edited copy of a collection, keeping its creation time and setting its update time. */
class UpdateCollection(
    private val collections: CollectionRepository,
    private val attachments: AttachmentRepository,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(collection: Collection): DomainResult<Collection> {
        val name = collection.name.trimmedOrNull() ?: return DomainResult.Failure(DomainError.BlankName)
        val stored = collections.getById(collection.id)
            ?: return DomainResult.Failure(DomainError.CollectionNotFound)
        val cover = collection.coverAttachmentId
        if (cover != null && attachments.getById(cover) == null) {
            return DomainResult.Failure(DomainError.AttachmentNotFound)
        }
        val updated = collection.copy(
            name = name,
            description = collection.description.trimmedOrNull(),
            createdAt = stored.createdAt,
            updatedAt = clock.now().toEpochMilliseconds(),
        )
        collections.update(updated)
        return DomainResult.Success(updated)
    }
}
