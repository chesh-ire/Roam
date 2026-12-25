package com.example.roam.feature.journal.richtext

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.roam.core.domain.richtext.RichTextBlock
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextListItem
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan

/** What a line of the draft becomes in the document. */
sealed interface LineStyle {
    data object Paragraph : LineStyle
    data class Heading(val level: Int = 2) : LineStyle
    data object Bulleted : LineStyle
    data object Numbered : LineStyle
}

/**
 * A [RichTextDocument] while it is being edited in one plain text field: each line of text is a
 * paragraph, heading or list item. Immutable, and free of UI, so every edit can be tested.
 *
 * @property marks formatting of each character of the text.
 * @property lines style of each line; always one more than the number of line breaks.
 * @property typingMarks formatting chosen for the next typed text, until the cursor moves.
 */
@Immutable
data class RichTextDraft(
    val value: TextFieldValue = TextFieldValue(),
    val marks: List<Set<RichTextMark>> = emptyList(),
    val lines: List<LineStyle> = listOf(LineStyle.Paragraph),
    private val typingMarks: Set<RichTextMark>? = null,
) {
    val text: String get() = value.text

    /** Marks shown as active in the toolbar: those of the whole selection, or of the next typed text. */
    val activeMarks: Set<RichTextMark>
        get() {
            val selection = value.selection
            if (selection.collapsed) return typingMarks ?: marksBefore(selection.start)
            val selected = selectedCharacters().map { marks[it] }
            return RichTextMark.entries.filterTo(mutableSetOf()) { mark ->
                selected.isNotEmpty() && selected.all { mark in it }
            }
        }

    /** Style shared by every selected line, or null if they differ. */
    val activeLineStyle: LineStyle?
        get() = selectedLines().map { lines[it] }.distinct().singleOrNull()

    fun hasSameContentAs(other: RichTextDraft): Boolean =
        text == other.text && marks == other.marks && lines == other.lines

    /** Applies a change made by the text field, moving formatting along with the text. */
    fun edit(new: TextFieldValue): RichTextDraft {
        if (new.text == text) {
            return copy(value = new, typingMarks = typingMarks.takeIf { new.selection == value.selection })
        }
        // The cursor ends up right after the change, which tells apart edits that a plain comparison
        // cannot, such as which of two equal letters was typed.
        val suffix = text.commonSuffixWith(new.text.substring(new.selection.max)).length
        val prefix = text.dropLast(suffix).commonPrefixWith(new.text.dropLast(suffix)).length
        val removedEnd = text.length - suffix
        val removed = text.substring(prefix, removedEnd)
        val inserted = new.text.substring(prefix, new.text.length - suffix)

        val line = lineAt(prefix)
        val style = lines[line]
        val isList = style == LineStyle.Bulleted || style == LineStyle.Numbered
        if (inserted == "\n" && removed.isEmpty() && isList && lineText(line).isEmpty()) {
            // Enter on an empty item ends the list instead of adding another item.
            return copy(lines = lines.replaced(line, LineStyle.Paragraph), typingMarks = null)
        }

        val insertedMarks = typingMarks ?: if (removed.isNotEmpty()) marks[prefix] else marksBefore(prefix)
        val addedLines = List(inserted.count { it == '\n' }) { if (isList) style else LineStyle.Paragraph }
        val pushesLineDown = inserted.isNotEmpty() && inserted.all { it == '\n' } && removed.isEmpty() &&
            !isList && lineText(line).isNotEmpty() && prefix == lineStart(line)
        val linesBefore = lines.take(line)
        val linesAfter = lines.drop(line + 1 + removed.count { it == '\n' })
        return RichTextDraft(
            value = new,
            marks = marks.take(prefix) + List(inserted.length) { insertedMarks } + marks.drop(removedEnd),
            lines = linesBefore + (if (pushesLineDown) addedLines + style else listOf(style) + addedLines) + linesAfter,
        )
    }

    fun toggle(mark: RichTextMark): RichTextDraft {
        val active = activeMarks
        if (value.selection.collapsed) {
            return copy(typingMarks = if (mark in active) active - mark else active + mark)
        }
        val selected = selectedCharacters().toSet()
        return copy(
            marks = marks.mapIndexed { index, current ->
                if (index !in selected) current else if (mark in active) current - mark else current + mark
            },
        )
    }

    /** Gives the selected lines this [style], or turns them back into paragraphs if they all have it. */
    fun toggle(style: LineStyle): RichTextDraft {
        val selected = selectedLines()
        val target = if (selected.all { lines[it]::class == style::class }) LineStyle.Paragraph else style
        return copy(lines = lines.mapIndexed { index, current -> if (index in selected) target else current })
    }

    fun toDocument(): RichTextDocument {
        val blocks = mutableListOf<RichTextBlock>()
        var start = 0
        text.split('\n').forEachIndexed { index, line ->
            val spans = spans(start, start + line.length)
            start += line.length + 1
            val item = RichTextListItem(spans)
            val previous = blocks.lastOrNull()
            when (val style = lines[index]) {
                LineStyle.Paragraph -> blocks += RichTextBlock.Paragraph(spans)
                is LineStyle.Heading -> blocks += RichTextBlock.Heading(style.level, spans)
                LineStyle.Bulleted ->
                    if (previous is RichTextBlock.BulletedList) {
                        blocks[blocks.lastIndex] = RichTextBlock.BulletedList(previous.items + item)
                    } else {
                        blocks += RichTextBlock.BulletedList(listOf(item))
                    }
                LineStyle.Numbered ->
                    if (previous is RichTextBlock.NumberedList) {
                        blocks[blocks.lastIndex] = RichTextBlock.NumberedList(previous.items + item)
                    } else {
                        blocks += RichTextBlock.NumberedList(listOf(item))
                    }
            }
        }
        return RichTextDocument(blocks)
    }

    /** Runs of equally formatted text between two positions on one line. */
    internal fun spans(start: Int, end: Int): List<RichTextSpan> = buildList {
        var runStart = start
        for (index in start until end) {
            if (index + 1 == end || marks[index + 1] != marks[index]) {
                add(RichTextSpan(text.substring(runStart, index + 1), marks[index]))
                runStart = index + 1
            }
        }
    }

    private fun marksBefore(position: Int): Set<RichTextMark> =
        if (position == 0 || text[position - 1] == '\n') emptySet() else marks[position - 1]

    private fun selectedCharacters(): List<Int> =
        (value.selection.min until value.selection.max).filter { text[it] != '\n' }

    private fun selectedLines(): IntRange = lineAt(value.selection.min)..lineAt(value.selection.max)

    private fun lineAt(position: Int): Int = (0 until position).count { text[it] == '\n' }

    private fun lineStart(line: Int): Int = text.split('\n').take(line).sumOf { it.length + 1 }

    private fun lineText(line: Int): String = text.split('\n')[line]

    companion object {
        fun from(document: RichTextDocument): RichTextDraft {
            val text = StringBuilder()
            val marks = mutableListOf<Set<RichTextMark>>()
            val lines = mutableListOf<LineStyle>()
            for (block in document.blocks) {
                val style = when (block) {
                    is RichTextBlock.Paragraph -> LineStyle.Paragraph
                    is RichTextBlock.Heading -> LineStyle.Heading(block.level)
                    is RichTextBlock.BulletedList -> LineStyle.Bulleted
                    is RichTextBlock.NumberedList -> LineStyle.Numbered
                }
                for (spans in block.lines) {
                    if (lines.isNotEmpty()) {
                        text.append('\n')
                        marks += emptySet<RichTextMark>()
                    }
                    lines += style
                    for (span in spans) {
                        text.append(span.text)
                        repeat(span.text.length) { marks += span.marks }
                        repeat(span.text.count { it == '\n' }) { lines += style }
                    }
                }
            }
            return RichTextDraft(
                value = TextFieldValue(text.toString(), TextRange(text.length)),
                marks = marks,
                lines = lines.ifEmpty { listOf(LineStyle.Paragraph) },
            )
        }
    }
}

private fun <T> List<T>.replaced(index: Int, value: T): List<T> = toMutableList().also { it[index] = value }
