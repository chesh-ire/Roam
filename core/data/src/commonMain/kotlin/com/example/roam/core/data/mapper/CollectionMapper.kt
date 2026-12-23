package com.example.roam.core.data.mapper

import com.example.roam.core.database.Collection as CollectionRow
import com.example.roam.core.domain.model.Collection

internal fun CollectionRow.toDomain() = Collection(
    id = id,
    name = name,
    description = description,
    coverAttachmentId = cover_attachment_id,
    createdAt = created_at,
    updatedAt = updated_at,
)

internal fun Collection.toRow() = CollectionRow(
    id = id,
    name = name,
    description = description,
    cover_attachment_id = coverAttachmentId,
    created_at = createdAt,
    updated_at = updatedAt,
)
