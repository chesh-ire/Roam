package com.example.roam.feature.journal.richtext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.withStyle
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.designsystem.theme.RoamTypography
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan

/** Keeps the full line height on single lines, so the editor and the reading view are spaced alike. */
private val FullLineHeight = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

/** Text styles shared by the editor and the reading view. */
internal class RichTextStyles(typography: RoamTypography) {
    val body: TextStyle = typography.body.copy(lineHeightStyle = FullLineHeight)
    private val headings = listOf(
        typography.headline,
        typography.title,
        typography.title.copy(fontWeight = FontWeight.Medium, fontStyle = FontStyle.Italic),
    ).map { it.copy(lineHeightStyle = FullLineHeight) }

    fun heading(level: Int): TextStyle = headings[level - 1]
}

@Composable
@ReadOnlyComposable
internal fun richTextStyles() = RichTextStyles(RoamTheme.typography)

internal fun AnnotatedString.Builder.append(spans: List<RichTextSpan>) {
    for (span in spans) {
        withStyle(
            SpanStyle(
                fontWeight = if (RichTextMark.Bold in span.marks) FontWeight.SemiBold else null,
                fontStyle = if (RichTextMark.Italic in span.marks) FontStyle.Italic else null,
            ),
        ) { append(span.text) }
    }
}
