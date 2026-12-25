package com.example.roam.core.domain

/**
 * Outcome of an operation that business rules can reject. Unexpected failures, such as a storage
 * error, are thrown instead.
 */
sealed interface DomainResult<out T> {
    data class Success<T>(val value: T) : DomainResult<T>
    data class Failure(val error: DomainError) : DomainResult<Nothing>
}

enum class DomainError {
    /** The id is not a canonical UUID. */
    InvalidId,

    /** The entry has no title, no text and no attachment. */
    EmptyEntry,

    /** The content is not a readable rich-text document. */
    InvalidContent,

    /** The attachment has no MIME type, or its path is blank or not relative to app storage. */
    InvalidAttachment,

    /** A collection or tag name is blank. */
    BlankName,

    /** A tag already exists with this name (ignoring case and whitespace). */
    DuplicateName,

    /** The entry does not exist or has been deleted. */
    EntryNotFound,
    CollectionNotFound,
    AttachmentNotFound,
}
