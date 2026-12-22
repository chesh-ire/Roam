package com.example.roam.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.Dp
import com.example.roam.core.designsystem.theme.RoamTheme

enum class RoamDividerStyle {
    /** A ruled line between sections. */
    Solid,

    /** A stitched line for softer breaks, such as between parts of one entry. */
    Stitched,
}

@Composable
fun RoamDivider(
    modifier: Modifier = Modifier,
    style: RoamDividerStyle = RoamDividerStyle.Solid,
    color: Color = when (style) {
        RoamDividerStyle.Solid -> RoamTheme.colors.border
        RoamDividerStyle.Stitched -> RoamTheme.colors.borderStrong
    },
    thickness: Dp = RoamTheme.borders.hairline,
) {
    val dash = RoamTheme.spacing.xs
    Canvas(modifier.fillMaxWidth().height(thickness)) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2),
            end = Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            pathEffect = when (style) {
                RoamDividerStyle.Solid -> null
                RoamDividerStyle.Stitched -> PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), dash.toPx()))
            },
        )
    }
}
