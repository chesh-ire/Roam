package com.example.roam.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * An understated label, outlined rather than brightly filled. Pass [onClick] to make it selectable
 * (and [selected] to show that state), or [onRemove] to show a small clear affordance.
 */
@Composable
fun RoamTag(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val colors = RoamTheme.colors
    val shape = RoamTheme.shapes.sm
    val background = if (selected) colors.border else Color.Transparent
    val outline = if (selected) colors.borderStrong else colors.border
    val textColor = if (selected) colors.textPrimary else colors.textSecondary

    Row(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.pointerCursor().clickable(role = Role.Button, onClick = onClick) else Modifier)
            .border(BorderStroke(RoamTheme.borders.hairline, outline), shape)
            .then(if (selected) Modifier.clip(shape) else Modifier)
            .background(background, shape)
            .padding(horizontal = RoamTheme.spacing.sm, vertical = RoamTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RoamTheme.typography.label, color = textColor)
        if (onRemove != null) {
            Text(
                text = "×",
                modifier = Modifier
                    .size(RoamTheme.iconSizes.sm)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onRemove),
                style = RoamTheme.typography.label,
                color = colors.textSecondary,
            )
        }
    }
}
