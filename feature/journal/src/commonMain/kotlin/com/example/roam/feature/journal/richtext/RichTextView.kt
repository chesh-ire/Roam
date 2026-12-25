package com.example.roam.feature.journal.richtext

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.richtext.RichTextBlock
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextListItem
import com.example.roam.core.domain.richtext.RichTextSpan

/** A document set for reading. */
@Composable
internal fun RichTextView(document: RichTextDocument, modifier: Modifier = Modifier) {
    val styles = richTextStyles()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm)) {
        for (block in document.blocks) {
            when (block) {
                is RichTextBlock.Paragraph -> Spans(block.spans, styles.body)
                is RichTextBlock.Heading ->
                    Spans(block.spans, styles.heading(block.level), Modifier.semantics { heading() })
                is RichTextBlock.BulletedList -> Items(block.items, styles.body) { "•" }
                is RichTextBlock.NumberedList -> Items(block.items, styles.body) { "${it + 1}." }
            }
        }
    }
}

@Composable
private fun Items(items: List<RichTextListItem>, style: TextStyle, marker: (Int) -> String) {
    Column {
        items.forEachIndexed { index, item ->
            Row {
                Text(
                    text = marker(index),
                    modifier = Modifier.widthIn(min = 20.dp),
                    style = style,
                    color = RoamTheme.colors.secondary,
                )
                Spans(item.spans, style)
            }
        }
    }
}

@Composable
private fun Spans(spans: List<RichTextSpan>, style: TextStyle, modifier: Modifier = Modifier) {
    Text(buildAnnotatedString { append(spans) }, modifier, style = style, color = RoamTheme.colors.textPrimary)
}
