package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.TagRepository

/** Renames a tag. Rejects a blank name, or one that collides with a different existing tag. */
class RenameTag(private val tags: TagRepository) {
    suspend operator fun invoke(tagId: String, newName: String): DomainResult<Tag> {
        if (newName.isBlank()) return DomainResult.Failure(DomainError.BlankName)
        val normalized = Tag.normalize(newName)
        val clash = tags.findByNormalizedName(normalized)
        if (clash != null && clash.id != tagId) return DomainResult.Failure(DomainError.DuplicateName)

        val display = Tag.displayName(newName)
        tags.rename(tagId, name = display, normalizedName = normalized)
        return DomainResult.Success(Tag(id = tagId, name = display, normalizedName = normalized))
    }
}
