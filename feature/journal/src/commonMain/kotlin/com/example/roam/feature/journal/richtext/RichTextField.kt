package com.example.roam.feature.journal.richtext

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.richtext.RichTextMark

/** Edits a [RichTextDraft], showing its formatting as it is typed. */
@Composable
internal fun RichTextField(
    draft: RichTextDraft,
    onDraftChange: (RichTextDraft) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val styles = richTextStyles()
    val markerColor = RoamTheme.colors.secondary
    BasicTextField(
        value = draft.value,
        onValueChange = { onDraftChange(draft.edit(it)) },
        modifier = modifier
            .semantics { contentDescription = label }
            .onPreviewKeyEvent { event -> draft.shortcut(event)?.let { onDraftChange(it); true } ?: false },
        textStyle = styles.body.copy(color = RoamTheme.colors.textPrimary),
        cursorBrush = SolidColor(RoamTheme.colors.secondary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        visualTransformation = remember(draft.marks, draft.lines, RoamTheme.typography, markerColor) {
            RichTextTransformation(draft, styles, markerColor)
        },
        decorationBox = { innerTextField ->
            Box {
                if (draft.text.isEmpty() && draft.lines.single() == LineStyle.Paragraph) {
                    Text(placeholder, style = styles.body, color = RoamTheme.colors.textSecondary)
                }
                innerTextField()
            }
        },
    )
}

/** Ctrl or Cmd with B or I, and with Shift+H, Shift+7 (numbers) or Shift+8 (bullets). */
private fun RichTextDraft.shortcut(event: KeyEvent): RichTextDraft? {
    if (event.type != KeyEventType.KeyDown || !(event.isCtrlPressed || event.isMetaPressed)) return null
    return if (event.isShiftPressed) {
        when (event.key) {
            Key.H -> toggle(LineStyle.Heading())
            Key.Seven -> toggle(LineStyle.Numbered)
            Key.Eight -> toggle(LineStyle.Bulleted)
            else -> null
        }
    } else {
        when (event.key) {
            Key.B -> toggle(RichTextMark.Bold)
            Key.I -> toggle(RichTextMark.Italic)
            else -> null
        }
    }
}

private const val INVISIBLE = '\u200B'

/**
 * Shows each line as its own paragraph, with list markers that are not part of the text.
 *
 * Compose starts a new line for every paragraph style, so a real line break as well would leave a
 * gap. Each one is shown as an invisible character instead, which also gives empty lines a height.
 */
internal class RichTextTransformation(
    private val draft: RichTextDraft,
    private val styles: RichTextStyles,
    private val markerColor: Color,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val lineTexts = draft.text.split('\n')
        val starts = IntArray(lineTexts.size) // of each line, in the text
        val shownStarts = IntArray(lineTexts.size) // of each line including its marker, as shown
        val shownTextStarts = IntArray(lineTexts.size) // of each line after its marker, as shown

        val shown = buildAnnotatedString {
            var start = 0
            var number = 0
            lineTexts.forEachIndexed { index, line ->
                val style = draft.lines[index]
                number = if (style == LineStyle.Numbered) number + 1 else 0
                val marker = when (style) {
                    LineStyle.Bulleted -> "•  "
                    LineStyle.Numbered -> "$number. "
                    else -> ""
                }
                val textStyle = (style as? LineStyle.Heading)?.let { styles.heading(it.level) } ?: styles.body
                val paragraphStyle = textStyle.toParagraphStyle()
                    .copy(textIndent = if (marker.isEmpty()) null else TextIndent(restLine = 18.sp))

                starts[index] = start
                shownStarts[index] = length
                pushStyle(paragraphStyle)
                pushStyle(textStyle.toSpanStyle())
                withStyle(SpanStyle(color = markerColor)) { append(marker) }
                shownTextStarts[index] = length
                append(draft.spans(start, start + line.length))
                append(INVISIBLE)
                pop()
                pop()
                start += line.length + 1
            }
        }
        return TransformedText(
            shown,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int {
                    val line = starts.indexOfLast { it <= offset }
                    return shownTextStarts[line] + offset - starts[line]
                }

                override fun transformedToOriginal(offset: Int): Int {
                    val line = shownStarts.indexOfLast { it <= offset }
                    return starts[line] + (offset - shownTextStarts[line]).coerceIn(0, lineTexts[line].length)
                }
            },
        )
    }
}
