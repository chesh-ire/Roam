package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.repository.TagRepository

/** Deletes a tag everywhere. The entries it was on are kept. */
class DeleteTag(private val tags: TagRepository) {
    suspend operator fun invoke(id: String) = tags.delete(id)
}
