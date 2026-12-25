package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.isValidId
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult

/**
 * Rules shared by creating and updating: tidies blank fields to null, then validates the entry.
 *
 * @param storedContent content already saved for this entry. It is accepted even if unreadable, so
 * that damaged text does not also lock the title, pin and other fields.
 */
internal fun JournalEntry.validated(
    hasAttachments: Boolean,
    storedContent: String? = null,
): DomainResult<JournalEntry> {
    if (!isValidId(id)) return DomainResult.Failure(DomainError.InvalidId)

    val hasText = when (val decoded = content?.let(RichTextCodec::decode)) {
        null -> false
        is RichTextDecodeResult.Success -> !decoded.document.isBlank
        // Unreadable here but not empty, so other fields of the entry stay editable.
        is RichTextDecodeResult.UnsupportedVersion -> true
        RichTextDecodeResult.Malformed ->
            if (content == storedContent) true else return DomainResult.Failure(DomainError.InvalidContent)
    }
    val tidied = copy(
        title = title.trimmedOrNull(),
        content = content.takeIf { hasText },
        sourceUrl = sourceUrl.trimmedOrNull(),
        locationName = locationName.trimmedOrNull(),
    )
    if (tidied.title == null && !hasText && !hasAttachments) {
        return DomainResult.Failure(DomainError.EmptyEntry)
    }
    return DomainResult.Success(tidied)
}

internal fun String?.trimmedOrNull(): String? = this?.trim()?.ifEmpty { null }
