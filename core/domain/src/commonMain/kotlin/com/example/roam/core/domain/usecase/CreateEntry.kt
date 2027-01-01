package com.example.roam.core.domain.usecase

import com.example.roam.core.domain.DomainError
import com.example.roam.core.domain.DomainResult
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.IdGenerator
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import kotlin.time.Clock

/** What the user supplies for a new entry. Attachments keep the order they are listed in. */
data class NewEntry(
    val type: EntryType,
    val title: String? = null,
    val content: String? = null,
    val collectionId: String? = null,
    val sourceUrl: String? = null,
    val locationName: String? = null,
    val isPinned: Boolean = false,
    val attachments: List<NewAttachment> = emptyList(),
)

/**
 * A file already copied into app storage. See [Attachment.localPath] for the path format.
 *
 * @property id the id to store it under, for a caller that already refers to it by one; null for a new id.
 */
data class NewAttachment(
    val localPath: String,
    val mimeType: String,
    val caption: String? = null,
    val id: String? = null,
)

class CreateEntry(
    private val entries: JournalEntryRepository,
    private val collections: CollectionRepository,
    private val clock: Clock = Clock.System,
    private val ids: IdGenerator = IdGenerator.Uuids,
) {
    suspend operator fun invoke(new: NewEntry): DomainResult<JournalEntry> {
        if (new.attachments.any { !it.isValid }) return DomainResult.Failure(DomainError.InvalidAttachment)

        val now = clock.now().toEpochMilliseconds()
        val draft = JournalEntry(
            id = ids.newId(),
            title = new.title,
            content = new.content,
            type = new.type,
            collectionId = new.collectionId,
            sourceUrl = new.sourceUrl,
            locationName = new.locationName,
            createdAt = now,
            updatedAt = now,
            isPinned = new.isPinned,
        )
        val entry = when (val result = draft.validated(hasAttachments = new.attachments.isNotEmpty())) {
            is DomainResult.Failure -> return result
            is DomainResult.Success -> result.value
        }
        if (entry.collectionId != null && collections.getById(entry.collectionId) == null) {
            return DomainResult.Failure(DomainError.CollectionNotFound)
        }

        val attachments = new.attachments.mapIndexed { index, attachment ->
            Attachment(
                id = attachment.id ?: ids.newId(),
                entryId = entry.id,
                localPath = attachment.localPath,
                mimeType = attachment.mimeType,
                caption = attachment.caption.trimmedOrNull(),
                sortOrder = index,
                createdAt = now,
            )
        }
        entries.create(entry, attachments)
        return DomainResult.Success(entry)
    }

    private val NewAttachment.isValid: Boolean
        get() = localPath.isNotBlank() && !localPath.startsWith("/") && "://" !in localPath && mimeType.isNotBlank()
}
