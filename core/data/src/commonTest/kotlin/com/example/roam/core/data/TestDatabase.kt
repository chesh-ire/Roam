package com.example.roam.core.data

import app.cash.sqldelight.db.SqlDriver
import com.example.roam.core.data.repository.SqlAttachmentRepository
import com.example.roam.core.data.repository.SqlCollectionRepository
import com.example.roam.core.data.repository.SqlJournalEntryRepository
import com.example.roam.core.data.repository.SqlTagRepository
import com.example.roam.core.database.RoamDatabase
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.Collection
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.CollectionRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextSpan
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** An empty in-memory database with the current schema and foreign keys enforced. */
expect fun createInMemoryDriver(): SqlDriver

class TestJournal(val driver: SqlDriver, scope: TestScope) {
    val database = RoamDatabase(driver)
    private val context = scope.coroutineContext[ContinuationInterceptor]!!
    val entries: JournalEntryRepository = SqlJournalEntryRepository(database, context)
    val attachments: AttachmentRepository = SqlAttachmentRepository(database, context)
    val collections: CollectionRepository = SqlCollectionRepository(database, context)
    val tags: TagRepository = SqlTagRepository(database, context)
}

fun journalTest(block: suspend TestScope.(TestJournal) -> Unit) = runTest {
    val driver = createInMemoryDriver()
    try {
        block(TestJournal(driver, this))
    } finally {
        driver.close()
    }
}

/** Opens a second, independent in-memory journal inside a test (for export-then-import round trips). */
suspend fun TestScope.journalTest2(block: suspend (TestJournal) -> Unit) {
    val driver = createInMemoryDriver()
    try {
        block(TestJournal(driver, this))
    } finally {
        driver.close()
    }
}

fun entry(
    id: String,
    title: String? = id,
    content: String? = null,
    collectionId: String? = null,
    createdAt: Long = 1,
    isPinned: Boolean = false,
) = JournalEntry(
    id = id,
    title = title,
    content = content,
    type = EntryType.NOTE,
    collectionId = collectionId,
    sourceUrl = null,
    locationName = null,
    createdAt = createdAt,
    updatedAt = createdAt,
    isPinned = isPinned,
)

fun attachment(id: String, entryId: String, sortOrder: Int = 0) =
    Attachment(id, entryId, "media/$id.jpg", "image/jpeg", caption = null, sortOrder = sortOrder, createdAt = 1)

fun collection(id: String, name: String = id, cover: String? = null) =
    Collection(id, name, description = null, coverAttachmentId = cover, createdAt = 1, updatedAt = 1)

fun tag(id: String, name: String = id) = Tag(id, name, Tag.normalize(name))

fun text(text: String) = RichTextCodec.encode(RichTextDocument(listOf(Paragraph(listOf(RichTextSpan(text))))))
