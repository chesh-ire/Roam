package com.example.roam.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.RoamTheme

internal val MinTouchTarget = 48.dp

/** Visual weight of an action, shared by [RoamButton] and [RoamIconButton]. */
enum class RoamButtonStyle {
    /** Filled. At most one per screen region. */
    Primary,

    /** Outlined, for alternatives to the primary action. */
    Secondary,

    /** No container; text buttons are underlined like a link in running copy. */
    Quiet,
}

@Composable
fun RoamButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: RoamButtonStyle = RoamButtonStyle.Primary,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = buttonColors(style, enabled)
    val underline = if (enabled) RoamTheme.colors.secondary else RoamTheme.colors.border
    val underlineWidth = RoamTheme.borders.hairline
    val underlineGap = RoamTheme.spacing.xs

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .then(if (enabled) Modifier.pointerCursor() else Modifier)
            .semantics { role = Role.Button },
        enabled = enabled,
        shape = RoamTheme.shapes.sm,
        color = colors.container,
        contentColor = colors.content,
        border = colors.border,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (style == RoamButtonStyle.Quiet) RoamTheme.spacing.sm else RoamTheme.spacing.lg,
                vertical = RoamTheme.spacing.sm,
            ),
            horizontalArrangement = Arrangement.spacedBy(RoamTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(RoamTheme.iconSizes.sm))
            }
            Text(
                text = text,
                modifier = if (style != RoamButtonStyle.Quiet) Modifier else Modifier.drawBehind {
                    val y = size.height + underlineGap.toPx() / 2
                    drawLine(underline, Offset(0f, y), Offset(size.width, y), underlineWidth.toPx())
                },
                style = RoamTheme.typography.label,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Immutable
internal data class ButtonColors(val container: Color, val content: Color, val border: BorderStroke?)

@Composable
internal fun buttonColors(style: RoamButtonStyle, enabled: Boolean): ButtonColors {
    val colors = RoamTheme.colors
    val hairline = RoamTheme.borders.hairline
    return when (style) {
        RoamButtonStyle.Primary ->
            if (enabled) ButtonColors(colors.primary, colors.onPrimary, border = null)
            else ButtonColors(colors.border, colors.textDisabled, border = null)

        RoamButtonStyle.Secondary -> ButtonColors(
            container = Color.Transparent,
            content = if (enabled) colors.textPrimary else colors.textDisabled,
            border = BorderStroke(hairline, if (enabled) colors.borderStrong else colors.border),
        )

        // Inherits the surrounding content color, so quiet actions also work on filled surfaces.
        RoamButtonStyle.Quiet -> ButtonColors(
            container = Color.Transparent,
            content = if (enabled) LocalContentColor.current else colors.textDisabled,
            border = null,
        )
    }
}
