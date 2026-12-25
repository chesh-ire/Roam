package com.example.roam.feature.journal.editor

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import com.example.roam.core.domain.model.EntryType
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.feature.journal.FakeJournal
import com.example.roam.feature.journal.richtext.LineStyle
import com.example.roam.feature.journal.richtext.RichTextDraft
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class EntryEditorViewModelTest {
    private val journal = FakeJournal()
    private val dispatcher = StandardTestDispatcher()
    private lateinit var saves: EntrySaves

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScopeHelper(entryId: String? = null): EntryEditorViewModel {
        Dispatchers.setMain(dispatcher)
        saves = EntrySaves(kotlinx.coroutines.CoroutineScope(dispatcher))
        val attachmentEditor = com.example.roam.feature.journal.attachment.AttachmentEditor(
            com.example.roam.feature.journal.attachment.FakeImagePicker(),
            com.example.roam.feature.journal.attachment.FakeCamera(isAvailable = false),
            com.example.roam.feature.journal.attachment.FakeFileStorage(),
            com.example.roam.feature.journal.attachment.FakeAttachmentRepository(),
            journal.ids,
            journal.clock,
        )
        val tagEditor = com.example.roam.feature.journal.tag.TagEditor(
            journal.addTagToEntry, journal.removeTagFromEntry, journal.tagRepository,
        )
        return EntryEditorViewModel(
            entryId, SavedStateHandle(), journal.getEntryById, journal.createEntry, journal.updateEntry, saves,
            attachmentEditor, tagEditor, journal.observeCollectionsUseCase,
        )
    }

    private fun EntryEditorViewModel.type(text: String) = onBodyChange(RichTextDraft().edit(TextFieldValue(text)))

    @Test
    fun `opening the editor creates nothing`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        advanceUntilIdle()
        assertEquals(SaveState.Idle, vm.uiState.value.saveState)
        assertTrue(journal.live().isEmpty())
    }

    @Test
    fun `autosave creates one entry after a debounce and updates it in place`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.onTitleChange("Tide")
        assertEquals(SaveState.Unsaved, vm.uiState.value.saveState)
        advanceTimeBy(EntryEditorViewModel.AUTOSAVE_DELAY)
        runCurrent()
        assertEquals(SaveState.Saved, vm.uiState.value.saveState)
        assertEquals(listOf("Tide"), journal.live().values.map { it.title })

        vm.type("Low tide at six")
        vm.onTitleChange("High tide")
        advanceUntilIdle()
        val entries = journal.live().values
        assertEquals(1, entries.size) // same entry, not a second one
        assertEquals("High tide", entries.single().title)
        assertEquals("Low tide at six", (RichTextCodec.decode(entries.single().content!!) as RichTextDecodeResult.Success).document.plainText)
    }

    @Test
    fun `whitespace alone never creates an entry`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.onTitleChange("   ")
        advanceUntilIdle()
        assertTrue(journal.live().isEmpty())
        assertEquals(SaveState.Idle, vm.uiState.value.saveState)
    }

    @Test
    fun `emptying a saved entry reports it and keeps the last version`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.onTitleChange("Tide")
        advanceUntilIdle()
        vm.onTitleChange("")
        advanceUntilIdle()
        assertEquals(SaveState.Empty, vm.uiState.value.saveState)
        assertEquals(listOf("Tide"), journal.live().values.map { it.title })
    }

    @Test
    fun `done saves immediately and returns the entry id`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.onTitleChange("Tide")
        vm.done()
        advanceUntilIdle()
        val id = journal.live().keys.single()
        assertEquals(id, vm.uiState.value.result?.entryId)
    }

    @Test
    fun `done on an empty editor finishes without creating an entry`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.done()
        advanceUntilIdle()
        assertTrue(journal.live().isEmpty())
        assertNull(vm.uiState.value.result?.entryId)
        assertTrue(vm.uiState.value.result != null)
    }

    @Test
    fun `an existing entry is loaded with its type and formatting`() = runTest(dispatcher) {
        val saved = journal.seed("e1", title = "Tide", text = "Low tide", type = EntryType.FACT)
        val vm = TestScopeHelper(journal.uuid("e1"))
        advanceUntilIdle()
        assertEquals("Tide", vm.title)
        assertEquals("Low tide", vm.body.text)
        assertEquals(EntryType.FACT, vm.uiState.value.type)

        vm.onTypeChange(EntryType.REFERENCE)
        vm.onBodyChange(vm.body.copy(value = vm.body.value.copy(selection = androidx.compose.ui.text.TextRange(0, 8))).toggle(LineStyle.Heading(2)))
        advanceUntilIdle()
        val stored = journal.live().getValue(journal.uuid("e1"))
        assertEquals(EntryType.REFERENCE, stored.type)
        assertEquals(saved.createdAt, stored.createdAt)
        val document = (RichTextCodec.decode(stored.content!!) as RichTextDecodeResult.Success).document
        assertEquals(2, (document.blocks.single() as com.example.roam.core.domain.richtext.RichTextBlock.Heading).level)
    }

    @Test
    fun `editing only the title leaves unreadable content untouched`() = runTest(dispatcher) {
        journal.seed("e1", title = "Tide", content = "{broken")
        val vm = TestScopeHelper(journal.uuid("e1"))
        advanceUntilIdle()
        assertTrue(!vm.uiState.value.isBodyEditable)
        vm.onTitleChange("Harbour")
        advanceUntilIdle()
        val stored = journal.live().getValue(journal.uuid("e1"))
        assertEquals("Harbour", stored.title)
        assertEquals("{broken", stored.content)
    }

    @Test
    fun `a missing entry is reported`() = runTest(dispatcher) {
        val vm = TestScopeHelper("missing")
        advanceUntilIdle()
        assertEquals(EntryEditorUiState.Phase.NotFound, vm.uiState.value.phase)
    }

    @Test
    fun `a save failure is reported and done does not finish`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        journal.failWrites = true
        vm.onTitleChange("Tide")
        vm.done()
        advanceUntilIdle()
        assertEquals(SaveState.Failed, vm.uiState.value.saveState)
        assertNull(vm.uiState.value.result)

        journal.failWrites = false
        vm.done()
        advanceUntilIdle()
        assertEquals(SaveState.Saved, vm.uiState.value.saveState)
        assertEquals(journal.live().keys.single(), vm.uiState.value.result?.entryId)
    }

    @Test
    fun `flush on clear saves pending edits`() = runTest(dispatcher) {
        val vm = TestScopeHelper()
        vm.onTitleChange("Tide")
        vm.flush()
        advanceUntilIdle()
        assertEquals(listOf("Tide"), journal.live().values.map { it.title })
    }
}
