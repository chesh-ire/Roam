package com.example.roam.feature.journal.attachment

import com.example.roam.core.domain.model.IdGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class AttachmentEditorTest {
    private val storage = FakeFileStorage()
    private val picker = FakeImagePicker()
    private val camera = FakeCamera()
    private val repository = FakeAttachmentRepository()
    private var nextId = 0
    private val clock = object : Clock { override fun now() = Instant.fromEpochMilliseconds(1_000) }

    private val editor = AttachmentEditor(
        picker, camera, storage, repository, IdGenerator { "att-${nextId++}" }, clock,
    )

    private fun source(uri: String) = storage.sources.put(uri, byteArrayOf(1, 2, 3))

    @Test
    fun `importing copies files into storage as unpersisted drafts`() = runTest {
        source("a"); source("b")
        picker.willReturn(image("a"), image("b", "image/png", "png"))
        editor.addFromLibrary()

        val images = editor.state.value.images
        assertEquals(2, images.size)
        assertTrue(images.all { !it.persisted })
        assertEquals(listOf("media/0.jpg", "media/1.png"), images.map { it.relativePath })
        assertEquals(setOf("media/0.jpg", "media/1.png"), storage.paths()) // bytes are in storage now
        assertEquals("image/png", images[1].mimeType)
    }

    @Test
    fun `a cancelled picker changes nothing`() = runTest {
        editor.addFromLibrary() // picker returns empty
        assertTrue(editor.state.value.isEmpty)
        assertFalse(editor.state.value.importFailed)
    }

    @Test
    fun `a failed copy is reported but keeps the images that worked`() = runTest {
        source("ok")
        picker.willReturn(image("ok"), image("broken")) // "broken" has no registered source
        editor.addFromLibrary()
        assertEquals(1, editor.state.value.images.size)
        assertTrue(editor.state.value.importFailed)
    }

    @Test
    fun `capture adds a photo when the camera returns one`() = runTest {
        source("snap")
        camera.willCapture(image("snap"))
        editor.capture()
        assertEquals(1, editor.state.value.images.size)

        editor.capture() // camera returns null (cancelled)
        assertEquals(1, editor.state.value.images.size)
    }

    @Test
    fun `captions can be set and move reorders`() = runTest {
        source("a"); source("b"); source("c")
        picker.willReturn(image("a"), image("b"), image("c"))
        editor.addFromLibrary()
        val (a, b, c) = editor.state.value.images
        editor.setCaption(b.id, "Harbour")
        editor.move(fromIndex = 2, toIndex = 0) // c to the front

        assertEquals(listOf(c.id, a.id, b.id), editor.state.value.images.map { it.id })
        assertEquals("Harbour", editor.state.value.images.single { it.id == b.id }.caption)
    }

    @Test
    fun `new attachments are offered for an atomic first save`() = runTest {
        source("a"); source("b")
        picker.willReturn(image("a"), image("b"))
        editor.addFromLibrary()
        editor.setCaption(editor.state.value.images[0].id, "First")

        val new = editor.asNewAttachments()
        assertEquals(listOf("media/0.jpg", "media/1.jpg"), new.map { it.localPath })
        assertEquals("First", new[0].caption)
        assertEquals(null, new[1].caption) // blank caption stored as null
    }

    @Test
    fun `persist writes new rows and captions and order for an existing entry`() = runTest {
        source("a"); source("b")
        picker.willReturn(image("a"), image("b"))
        editor.addFromLibrary()
        editor.setCaption(editor.state.value.images[1].id, "Second")
        editor.move(1, 0)

        editor.persist("e1")
        val stored = repository.getForEntry("e1")
        assertEquals(listOf("media/1.jpg", "media/0.jpg"), stored.map { it.localPath })
        assertEquals(listOf(0, 1), stored.map { it.sortOrder })
        assertEquals("Second", stored.first().caption)
        assertTrue(editor.state.value.images.all { it.persisted }) // reloaded as persisted
    }

    @Test
    fun `removing a persisted image deletes its row then its file`() = runTest {
        source("a")
        picker.willReturn(image("a"))
        editor.addFromLibrary()
        editor.persist("e1")
        val id = editor.state.value.images.single().id
        val path = editor.state.value.images.single().relativePath
        assertTrue(storage.exists(path))

        editor.remove(id)
        assertTrue(editor.state.value.isEmpty)
        assertEquals(null, repository.getById(id)) // row gone
        assertFalse(storage.exists(path)) // file gone after the row
    }

    @Test
    fun `removing an unsaved image deletes its file immediately`() = runTest {
        source("a")
        picker.willReturn(image("a"))
        editor.addFromLibrary()
        val draft = editor.state.value.images.single()
        editor.remove(draft.id)
        assertFalse(storage.exists(draft.relativePath))
    }

    @Test
    fun `discardUnsaved cleans up files that were never persisted`() = runTest {
        source("a"); source("b")
        picker.willReturn(image("a"))
        editor.addFromLibrary()
        editor.persist("e1") // a is now persisted
        picker.willReturn(image("b"))
        editor.addFromLibrary() // b is unpersisted

        editor.discardUnsaved()
        assertEquals(1, editor.state.value.images.size)
        assertTrue(storage.exists("media/0.jpg")) // persisted kept
        assertFalse(storage.exists("media/1.jpg")) // unpersisted file removed
    }

    @Test
    fun `loading restores an entry's stored images in order`() = runTest {
        source("a"); source("b")
        picker.willReturn(image("a"), image("b"))
        editor.addFromLibrary()
        editor.persist("e1")

        val reopened = AttachmentEditor(picker, camera, storage, repository, IdGenerator { "x" }, clock)
        reopened.load("e1")
        assertEquals(listOf("media/0.jpg", "media/1.jpg"), reopened.state.value.images.map { it.relativePath })
        assertTrue(reopened.state.value.images.all { it.persisted })
    }
}
