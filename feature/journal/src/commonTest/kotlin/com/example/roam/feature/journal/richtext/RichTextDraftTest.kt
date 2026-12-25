package com.example.roam.feature.journal.richtext

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.roam.core.domain.richtext.RichTextBlock
import com.example.roam.core.domain.richtext.RichTextBlock.BulletedList
import com.example.roam.core.domain.richtext.RichTextBlock.Heading
import com.example.roam.core.domain.richtext.RichTextBlock.NumberedList
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextListItem
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RichTextDraftTest {
    private fun draft(text: String, selection: Int = text.length) =
        RichTextDraft().edit(TextFieldValue(text, TextRange(selection)))

    private fun type(draft: RichTextDraft, inserted: String, at: Int): RichTextDraft {
        val text = draft.text.substring(0, at) + inserted + draft.text.substring(at)
        return draft.edit(TextFieldValue(text, TextRange(at + inserted.length)))
    }

    private fun spans(vararg spans: Pair<String, Set<RichTextMark>>) = spans.map { RichTextSpan(it.first, it.second) }

    @Test
    fun `typing carries the active marks`() {
        var d = draft("")
        d = d.toggle(RichTextMark.Bold)
        d = type(d, "Low", 0)
        d = d.toggle(RichTextMark.Bold)
        d = type(d, " tide", 3)
        assertEquals(
            listOf(Paragraph(spans("Low" to setOf(RichTextMark.Bold), " tide" to emptySet()))),
            d.toDocument().blocks,
        )
    }

    @Test
    fun `toggling marks a selection and reports the active marks`() {
        var d = draft("Low tide")
        d = d.copy(value = d.value.copy(selection = TextRange(0, 3))).toggle(RichTextMark.Bold)
        assertEquals(setOf(RichTextMark.Bold), d.activeMarks)
        d = d.copy(value = d.value.copy(selection = TextRange(0, 8)))
        assertTrue(d.activeMarks.isEmpty()) // bold does not cover the whole selection
        assertEquals(
            listOf(Paragraph(spans("Low" to setOf(RichTextMark.Bold), " tide" to emptySet()))),
            d.toDocument().blocks,
        )
    }

    @Test
    fun `line styles apply to the selected lines and round-trip`() {
        var d = draft("Title\nOne\nTwo")
        d = d.copy(value = d.value.copy(selection = TextRange(0, 1))).toggle(LineStyle.Heading(2))
        d = d.copy(value = d.value.copy(selection = TextRange(6, 13))).toggle(LineStyle.Bulleted)
        val blocks = d.toDocument().blocks
        assertEquals(
            listOf(
                Heading(2, spans("Title" to emptySet())),
                BulletedList(listOf(RichTextListItem(spans("One" to emptySet())), RichTextListItem(spans("Two" to emptySet())))),
            ),
            blocks,
        )
        assertTrue(RichTextDraft.from(RichTextDocument(blocks)).hasSameContentAs(d))
    }

    @Test
    fun `enter on an empty list item ends the list`() {
        var d = draft("Boots").toggle(LineStyle.Numbered)
        d = type(d, "\n", 5)
        assertEquals(listOf(LineStyle.Numbered, LineStyle.Numbered), d.lines)
        d = type(d, "\n", 6) // second Enter, on the empty item
        assertEquals(listOf(LineStyle.Numbered, LineStyle.Paragraph), d.lines)
        assertEquals(
            listOf(NumberedList(listOf(RichTextListItem(spans("Boots" to emptySet())))), Paragraph(emptyList())),
            d.toDocument().blocks,
        )
    }

    @Test
    fun `splitting a line keeps formatting on both sides`() {
        var d = draft("")
        d = d.toggle(RichTextMark.Italic)
        d = type(d, "Low tide", 0)
        d = type(d, "\n", 3) // "Low" / " tide", both italic
        assertEquals(
            listOf(
                Paragraph(spans("Low" to setOf(RichTextMark.Italic))),
                Paragraph(spans(" tide" to setOf(RichTextMark.Italic))),
            ),
            d.toDocument().blocks,
        )
    }

    @Test
    fun `restores a document with every supported feature`() {
        val document = RichTextDocument(
            listOf(
                Heading(1, spans("Tides" to setOf(RichTextMark.Bold))),
                Paragraph(spans("Low at " to emptySet(), "six" to setOf(RichTextMark.Italic))),
                BulletedList(listOf(RichTextListItem(spans("Boots" to emptySet())))),
                NumberedList(listOf(RichTextListItem(spans("Walk" to emptySet())), RichTextListItem(spans("Wait" to emptySet())))),
                Paragraph(emptyList()),
            ),
        )
        assertEquals(document.blocks, RichTextDraft.from(document).toDocument().blocks)
    }

    @Test
    fun `empty draft becomes an empty document`() {
        assertEquals(listOf(Paragraph(emptyList()) as RichTextBlock), draft("").toDocument().blocks)
        assertTrue(draft("").toDocument().isBlank)
    }
}
