package com.example.roam.core.designsystem.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Corner radii, kept close to cut paper: [sm] controls, [md] surfaces, [lg] sheets and dialogs. */
@Immutable
data class RoamShapes(
    val sm: CornerBasedShape = RoundedCornerShape(2.dp),
    val md: CornerBasedShape = RoundedCornerShape(4.dp),
    val lg: CornerBasedShape = RoundedCornerShape(8.dp),
)

/** Line widths: [hairline] separates or outlines, [emphasis] marks focus and selection. */
@Immutable
data class RoamBorders(
    val hairline: Dp = 1.dp,
    val emphasis: Dp = 2.dp,
)

/** Surfaces are flat by default. [raised] is for lifted items, [overlay] for menus and dialogs. */
@Immutable
data class RoamElevation(
    val none: Dp = 0.dp,
    val raised: Dp = 1.dp,
    val overlay: Dp = 6.dp,
)

@Immutable
data class RoamIconSizes(
    val sm: Dp = 16.dp,
    val md: Dp = 20.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 40.dp,
)

internal fun RoamShapes.toMaterial() = Shapes(
    extraSmall = sm,
    small = sm,
    medium = md,
    large = lg,
    extraLarge = lg,
)

internal val LocalRoamShapes = staticCompositionLocalOf { RoamShapes() }
internal val LocalRoamBorders = staticCompositionLocalOf { RoamBorders() }
internal val LocalRoamElevation = staticCompositionLocalOf { RoamElevation() }
internal val LocalRoamIconSizes = staticCompositionLocalOf { RoamIconSizes() }
