package com.example.roam.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * An understated label, outlined rather than brightly filled. Pass [onClick] to make it selectable
 * (and [selected] to show that state), or [onRemove] to show a small clear affordance.
 *
 * The outline stays small, but a tag that can be tapped takes up at least a comfortable touch target.
 *
 * @param onRemoveLabel what the clear affordance does, for assistive tech.
 */
@Composable
fun RoamTag(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onRemoveLabel: String = "Remove $label",
) {
    val colors = RoamTheme.colors
    val shape = RoamTheme.shapes.sm
    val background = if (selected) colors.border else Color.Transparent
    val outline = if (selected) colors.borderStrong else colors.border
    val textColor = if (selected) colors.textPrimary else colors.textSecondary

    Row(
        modifier = modifier
            .then(if (onClick != null || onRemove != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clip(shape)
            .then(if (onClick != null) Modifier.pointerCursor().clickable(role = Role.Button, onClick = onClick) else Modifier)
            .border(BorderStroke(RoamTheme.borders.hairline, outline), shape)
            // Shown by tone alone, so it has to be said as well.
            .then(if (selected) Modifier.semantics { this.selected = true } else Modifier)
            .background(background, shape)
            .padding(horizontal = RoamTheme.spacing.sm, vertical = RoamTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RoamTheme.typography.label, color = textColor)
        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .size(RoamTheme.iconSizes.md)
                    .clip(CircleShape)
                    .pointerCursor()
                    .clickable(role = Role.Button, onClick = onRemove)
                    .semantics { contentDescription = onRemoveLabel },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "×",
                    modifier = Modifier.clearAndSetSemantics {},
                    style = RoamTheme.typography.label,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
