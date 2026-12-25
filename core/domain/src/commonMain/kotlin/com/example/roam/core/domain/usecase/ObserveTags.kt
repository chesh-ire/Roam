package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.TagRepository
import kotlinx.coroutines.flow.Flow

/** All tags, ordered by normalized name. */
class ObserveTags(private val tags: TagRepository) {
    operator fun invoke(): Flow<List<Tag>> = tags.observeAll()
}
