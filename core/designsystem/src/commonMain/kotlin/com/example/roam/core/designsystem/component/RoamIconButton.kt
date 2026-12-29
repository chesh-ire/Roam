package com.example.roam.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.roam.core.designsystem.theme.RoamTheme

/** Icon-only action. [contentDescription] is required because there is no visible label. */
@Composable
fun RoamIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: RoamButtonStyle = RoamButtonStyle.Quiet,
    enabled: Boolean = true,
    iconSize: Dp = RoamTheme.iconSizes.md,
    shape: Shape = RoamTheme.shapes.sm,
) {
    val colors = buttonColors(style, enabled)
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(MinTouchTarget)
            .then(if (enabled) Modifier.pointerCursor() else Modifier)
            .semantics { role = Role.Button },
        enabled = enabled,
        shape = shape,
        color = colors.container,
        contentColor = colors.content,
        border = colors.border,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, Modifier.size(iconSize))
        }
    }
}
