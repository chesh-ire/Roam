package com.example.roam.feature.journal.richtext

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme
import com.example.roam.core.domain.richtext.RichTextMark

@Composable
internal fun RichTextToolbar(
    draft: RichTextDraft,
    onDraftChange: (RichTextDraft) -> Unit,
    modifier: Modifier = Modifier,
) {
    val marks = draft.activeMarks
    val line = draft.activeLineStyle
    val body = RoamTheme.typography.body
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs)) {
        FormatButton("B", "Bold", RichTextMark.Bold in marks, body.copy(fontWeight = FontWeight.SemiBold)) {
            onDraftChange(draft.toggle(RichTextMark.Bold))
        }
        FormatButton("I", "Italic", RichTextMark.Italic in marks, body.copy(fontStyle = FontStyle.Italic)) {
            onDraftChange(draft.toggle(RichTextMark.Italic))
        }
        FormatButton("H", "Heading", line is LineStyle.Heading, RoamTheme.typography.title) {
            onDraftChange(draft.toggle(LineStyle.Heading()))
        }
        FormatButton("•", "Bulleted list", line == LineStyle.Bulleted, body) {
            onDraftChange(draft.toggle(LineStyle.Bulleted))
        }
        FormatButton("1.", "Numbered list", line == LineStyle.Numbered, body) {
            onDraftChange(draft.toggle(LineStyle.Numbered))
        }
    }
}

@Composable
private fun FormatButton(glyph: String, name: String, active: Boolean, style: TextStyle, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            // Taking focus would clear the selection being formatted. Shortcuts cover keyboard use.
            .focusProperties { canFocus = false }
            .size(48.dp)
            .clip(RoamTheme.shapes.sm)
            .background(if (active) RoamTheme.colors.border else Color.Transparent)
            .toggleable(value = active, role = Role.Checkbox, onValueChange = { onClick() })
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = glyph,
            modifier = Modifier.clearAndSetSemantics {},
            style = style,
            color = if (active) RoamTheme.colors.textPrimary else RoamTheme.colors.textSecondary,
        )
    }
}
