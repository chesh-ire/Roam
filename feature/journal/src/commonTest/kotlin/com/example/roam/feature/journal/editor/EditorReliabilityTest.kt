package com.example.roam.feature.journal.editor

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import com.example.roam.core.domain.model.Attachment
import com.example.roam.core.domain.model.EntryTag
import com.example.roam.core.domain.model.JournalEntry
import com.example.roam.core.domain.model.Tag
import com.example.roam.core.domain.repository.AttachmentRepository
import com.example.roam.core.domain.repository.JournalEntryRepository
import com.example.roam.core.domain.repository.TagRepository
import com.example.roam.core.domain.usecase.AddTagToEntry
import com.example.roam.core.domain.usecase.CreateEntry
import com.example.roam.core.domain.usecase.RemoveTagFromEntry
import com.example.roam.core.domain.usecase.UpdateEntry
import com.example.roam.feature.journal.FakeJournal
import com.example.roam.feature.journal.attachment.AttachmentEditor
import com.example.roam.feature.journal.attachment.FakeAttachmentRepository
import com.example.roam.feature.journal.attachment.FakeCamera
import com.example.roam.feature.journal.attachment.FakeFileStorage
import com.example.roam.feature.journal.attachment.FakeImagePicker
import com.example.roam.feature.journal.attachment.MAX_IMAGES
import com.example.roam.feature.journal.attachment.image
import com.example.roam.feature.journal.richtext.RichTextDraft
import com.example.roam.feature.journal.tag.TagEditor
import com.example.roam.platform.filesystem.FileStorage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/** What the user does while a slow save or load is still running must never be lost. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorReliabilityTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()
    private val files = FakeFileStorage()
    private val rows = FakeAttachmentRepository()
    private val picker = FakeImagePicker()
    private var writeDelay = 0L
    private var tagLoadDelay = 0L
    private var failTags = false

    private val entries = object : JournalEntryRepository by journal.entryRepository {
        override suspend fun create(entry: JournalEntry, attachments: List<Attachment>) {
            delay(writeDelay)
            journal.entryRepository.create(entry, attachments)
            rows.add(attachments)
        }
    }
    private val attachments = object : AttachmentRepository by rows {
        override suspend fun reorder(entryId: String, orderedIds: List<String>) {
            delay(writeDelay)
            rows.reorder(entryId, orderedIds)
        }
    }
    private val tags = object : TagRepository by journal.tagRepository {
        override fun observeForEntry(entryId: String) =
            journal.tagRepository.observeForEntry(entryId).onStart { delay(tagLoadDelay) }
        override suspend fun addToEntry(entryTag: EntryTag) {
            delay(writeDelay)
            if (failTags) throw RuntimeException("write failed")
            journal.tagRepository.addToEntry(entryTag)
        }
    }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun attachmentEditor(storage: FileStorage = files) =
        AttachmentEditor(picker, FakeCamera(isAvailable = false), storage, attachments, journal.ids, journal.clock)

    private fun editor(entryId: String? = null) = EntryEditorViewModel(
        entryId, SavedStateHandle(), journal.getEntryById,
        CreateEntry(entries, journal.collectionRepository, journal.clock, journal.ids),
        UpdateEntry(entries, attachments, journal.collectionRepository, journal.clock),
        EntrySaves(CoroutineScope(dispatcher)), attachmentEditor(),
        TagEditor(AddTagToEntry(entries, tags, journal.ids), RemoveTagFromEntry(entries, tags), tags),
        journal.observeCollectionsUseCase,
    )

    private fun pickable(vararg uris: String) {
        uris.forEach { files.sources[it] = byteArrayOf(1) }
        picker.willReturn(*uris.map { image(it) }.toTypedArray())
    }

    private suspend fun storedTags(entryId: String) =
        journal.tagRepository.observeForEntry(entryId).first().map { it.name }

    @Test
    fun `editing before the tags have loaded does not delete them`() = runTest(dispatcher) {
        val entry = journal.seed("e1")
        val tag = journal.tagRepository.getOrCreate(Tag("t1", "Lisbon", "lisbon"))
        journal.tagRepository.addToEntry(EntryTag(entry.id, tag.id))
        tagLoadDelay = 5_000

        val vm = editor(entry.id)
        runCurrent()
        assertEquals(EntryEditorUiState.Phase.Loading, vm.uiState.value.phase) // not editable yet
        advanceUntilIdle()
        vm.onTitleChange("New title")
        vm.flush()
        advanceUntilIdle()
        assertEquals("New title", journal.live().getValue(entry.id).title)
        assertEquals(listOf("Lisbon"), storedTags(entry.id))
    }

    @Test
    fun `a failure after the entry is created does not create it again on retry`() = runTest(dispatcher) {
        val vm = editor()
        failTags = true
        vm.onTitleChange("Tide")
        vm.onAddTag("sea")
        advanceUntilIdle()
        assertEquals(SaveState.Failed, vm.uiState.value.saveState)

        failTags = false
        vm.done()
        advanceUntilIdle()
        assertEquals(1, journal.live().size)
        assertEquals(listOf("sea"), storedTags(journal.live().keys.single()))
    }

    @Test
    fun `a caption typed while saving is kept`() = runTest(dispatcher) {
        val entry = journal.seed("e1")
        pickable("a")
        val vm = editor(entry.id)
        advanceUntilIdle()
        vm.onAddPhotos()
        advanceUntilIdle()
        val photo = vm.attachments.value.images.single().id

        writeDelay = 500
        vm.onCaptionChange(photo, "Har")
        advanceTimeBy(EntryEditorViewModel.AUTOSAVE_DELAY)
        advanceTimeBy(100) // now inside the save
        vm.onCaptionChange(photo, "Harbour")
        advanceUntilIdle()
        assertEquals("Harbour", vm.attachments.value.images.single().caption)
        assertEquals("Harbour", rows.getForEntry(entry.id).single().caption)
    }

    @Test
    fun `a tag added while saving is kept`() = runTest(dispatcher) {
        val entry = journal.seed("e1")
        val vm = editor(entry.id)
        advanceUntilIdle()
        writeDelay = 500
        vm.onAddTag("sea")
        advanceTimeBy(EntryEditorViewModel.AUTOSAVE_DELAY)
        advanceTimeBy(100)
        vm.onAddTag("tide")
        advanceUntilIdle()
        assertEquals(listOf("sea", "tide"), storedTags(entry.id))
        assertEquals(listOf("sea", "tide"), vm.tags.value.map { it.name })
    }

    @Test
    fun `a photo removed while the entry is first saved leaves no row without a file`() = runTest(dispatcher) {
        pickable("a", "b")
        val vm = editor()
        vm.onAddPhotos()
        runCurrent()
        val (first, second) = vm.attachments.value.images
        writeDelay = 500
        vm.onTitleChange("Tide")
        vm.flush()
        advanceTimeBy(100) // creating the entry with both photos
        vm.onRemovePhoto(first.id)
        advanceUntilIdle()

        val id = journal.live().keys.single()
        assertEquals(listOf(second.relativePath), rows.getForEntry(id).map { it.localPath })
        assertEquals(setOf(second.relativePath), files.paths())
    }

    @Test
    fun `leaving while photos are copied leaves no orphaned files`() = runTest(dispatcher) {
        pickable("a", "b")
        val slow = object : FileStorage by files {
            override suspend fun importUnique(sourceUri: String, directory: String, extension: String) =
                files.importUnique(sourceUri, directory, extension).also { delay(500) }
        }
        val editor = attachmentEditor(slow)
        val job = launch { editor.addFromLibrary() }
        advanceTimeBy(700) // one copied, the second under way
        job.cancel()
        advanceUntilIdle()
        assertTrue(files.paths().isEmpty(), "left behind: ${files.paths()}")
    }

    @Test
    fun `picking more photos than fit stores only those that do`() = runTest(dispatcher) {
        val uris = (0 until MAX_IMAGES + 3).map { "photo$it" }
        pickable(*uris.toTypedArray())
        val editor = attachmentEditor()
        editor.addFromLibrary()
        assertEquals(MAX_IMAGES, editor.state.value.images.size)
        assertEquals(MAX_IMAGES, files.paths().size)
        assertTrue(editor.state.value.importFailed)
    }

    @Test
    fun `a photo whose row cannot be deleted stays with its file`() = runTest(dispatcher) {
        pickable("a")
        val failing = object : AttachmentRepository by rows {
            override suspend fun delete(id: String) = throw RuntimeException("disk full")
        }
        val editor = AttachmentEditor(picker, FakeCamera(isAvailable = false), files, failing, journal.ids, journal.clock)
        editor.addFromLibrary()
        editor.remove(editor.state.value.images.single().id)
        assertEquals(1, editor.state.value.images.size)
        assertEquals(1, files.paths().size)
    }

    @Test
    fun `text typed while saving is saved afterwards`() = runTest(dispatcher) {
        writeDelay = 500
        val vm = editor()
        vm.onTitleChange("Ti")
        advanceTimeBy(EntryEditorViewModel.AUTOSAVE_DELAY)
        advanceTimeBy(100)
        vm.onTitleChange("Tide")
        vm.onBodyChange(RichTextDraft().edit(TextFieldValue("Low")))
        vm.flush() // leaving the screen at once
        advanceUntilIdle()
        assertEquals("Tide", journal.live().values.single().title)
    }
}
