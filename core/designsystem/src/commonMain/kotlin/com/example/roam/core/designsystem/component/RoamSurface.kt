package com.example.roam.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * A sheet of paper laid on the page: flat, padded and hairline-bordered by default.
 * Prefer spacing or a [RoamDivider] when content only needs separating, not containing.
 *
 * @param onClick makes the whole surface a single button.
 */
@Composable
fun RoamSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = RoamTheme.colors.surface,
    contentColor: Color = RoamTheme.colors.textPrimary,
    shape: Shape = RoamTheme.shapes.md,
    border: BorderStroke? = BorderStroke(RoamTheme.borders.hairline, RoamTheme.colors.border),
    elevation: Dp = RoamTheme.elevation.none,
    contentPadding: PaddingValues = PaddingValues(RoamTheme.spacing.md),
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color,
        contentColor = contentColor,
        shadowElevation = elevation,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .then(if (onClick != null) Modifier.pointerCursor().clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}
