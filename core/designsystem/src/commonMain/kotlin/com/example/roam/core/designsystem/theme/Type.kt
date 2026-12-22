package com.example.roam.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.roam.core.designsystem.resources.Res
import com.example.roam.core.designsystem.resources.inter_medium
import com.example.roam.core.designsystem.resources.inter_regular
import com.example.roam.core.designsystem.resources.inter_semibold
import com.example.roam.core.designsystem.resources.lora_medium
import com.example.roam.core.designsystem.resources.lora_medium_italic
import com.example.roam.core.designsystem.resources.lora_semibold
import org.jetbrains.compose.resources.Font

/**
 * Type scale. [display], [headline] and [title] are set in Lora, which also has a true italic for
 * editorial emphasis (`headline.copy(fontStyle = FontStyle.Italic)`). The rest are set in Inter.
 */
@Immutable
data class RoamTypography(
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

internal fun roamTypography(serif: FontFamily, sans: FontFamily) = RoamTypography(
    display = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.02).em,
    ),
    headline = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.01).em,
    ),
    title = TextStyle(
        fontFamily = serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.em,
    ),
    body = TextStyle(
        fontFamily = sans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.em,
    ),
    label = TextStyle(
        fontFamily = sans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.005.em,
    ),
    caption = TextStyle(
        fontFamily = sans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.01.em,
    ),
)

/** Typography backed by the bundled fonts, so nothing depends on what the device has installed. */
@Composable
internal fun rememberRoamTypography(): RoamTypography {
    val serif = FontFamily(
        Font(Res.font.lora_medium, FontWeight.Medium),
        Font(Res.font.lora_medium_italic, FontWeight.Medium, FontStyle.Italic),
        Font(Res.font.lora_semibold, FontWeight.SemiBold),
    )
    val sans = FontFamily(
        Font(Res.font.inter_regular, FontWeight.Normal),
        Font(Res.font.inter_medium, FontWeight.Medium),
        Font(Res.font.inter_semibold, FontWeight.SemiBold),
    )
    return remember(serif, sans) { roamTypography(serif, sans) }
}

/** Fills every Material slot, so no Material component falls back to a system font. */
internal fun RoamTypography.toMaterial() = Typography(
    displayLarge = display,
    displayMedium = display,
    displaySmall = display,
    headlineLarge = headline,
    headlineMedium = headline,
    headlineSmall = headline,
    titleLarge = title,
    titleMedium = title,
    titleSmall = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = label,
    labelSmall = caption,
)

internal val LocalRoamTypography = staticCompositionLocalOf {
    roamTypography(FontFamily.Serif, FontFamily.SansSerif)
}
