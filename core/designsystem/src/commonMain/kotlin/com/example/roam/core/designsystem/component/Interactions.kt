package com.example.roam.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * Shows the hand pointer over an interactive element when a mouse is present. A no-op on touch
 * platforms, so it is safe to apply to any clickable control; it only ever helps on desktop.
 */
fun Modifier.pointerCursor(): Modifier = this.pointerHoverIcon(PointerIcon.Hand)

/**
 * A restrained background wash that appears while the element is hovered or holds keyboard focus,
 * giving desktop users the feedback touch does not need. Pair with the same [interactionSource]
 * the element's `clickable`/`selectable` uses so hover, focus and press stay in sync.
 */
@Composable
fun Modifier.hoverFocusHighlight(
    interactionSource: MutableInteractionSource,
    shape: Shape = RoamTheme.shapes.sm,
): Modifier = composed {
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val active = hovered || focused
    this
        .hoverable(interactionSource)
        .background(
            color = if (active) RoamTheme.colors.border else androidx.compose.ui.graphics.Color.Transparent,
            shape = shape,
        )
}
