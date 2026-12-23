package com.example.roam.core.data.mapper

import com.example.roam.core.database.Tag as TagRow
import com.example.roam.core.domain.model.Tag

internal fun TagRow.toDomain() = Tag(
    id = id,
    name = name,
    normalizedName = normalized_name,
)
