package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.TagRepository

/** Creates a tag, or returns the existing one if its normalized name already exists. */
class CreateTag(
    private val tags: TagRepository,
    private val ids: IdGenerator = IdGenerator.Uuids,
) {
    suspend operator fun invoke(name: String): DomainResult<Tag> {
        if (name.isBlank()) return DomainResult.Failure(DomainError.BlankName)
        val tag = tags.getOrCreate(
            Tag(id = ids.newId(), name = Tag.displayName(name), normalizedName = Tag.normalize(name)),
        )
        return DomainResult.Success(tag)
    }
}
