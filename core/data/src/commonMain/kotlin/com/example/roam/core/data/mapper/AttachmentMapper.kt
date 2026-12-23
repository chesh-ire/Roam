package com.example.roam.core.data.mapper

import com.example.roam.core.database.Attachment as AttachmentRow
import com.example.roam.core.domain.model.Attachment

internal fun AttachmentRow.toDomain() = Attachment(
    id = id,
    entryId = entry_id,
    localPath = local_path,
    mimeType = mime_type,
    caption = caption,
    sortOrder = sort_order.toInt(),
    createdAt = created_at,
)

internal fun Attachment.toRow() = AttachmentRow(
    id = id,
    entry_id = entryId,
    local_path = localPath,
    mime_type = mimeType,
    caption = caption,
    sort_order = sortOrder.toLong(),
    created_at = createdAt,
)
