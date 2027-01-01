package com.example.roam.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.roam.core.designsystem.theme.RoamColors
import com.example.roam.core.designsystem.theme.RoamDarkColors
import com.example.roam.core.designsystem.theme.RoamLightColors
import kotlin.test.Test
import kotlin.test.assertTrue

/** WCAG AA: 4.5:1 for text, 3:1 for control outlines, focus lines and large glyphs. */
class RoamColorsTest {
    @Test
    fun `light colors are legible`() = assertLegible(RoamLightColors)

    @Test
    fun `dark colors are legible`() = assertLegible(RoamDarkColors)

    private fun assertLegible(colors: RoamColors) = with(colors) {
        for (page in listOf(background, surface)) {
            assertContrast("textPrimary", textPrimary, page, 4.5f)
            assertContrast("textSecondary", textSecondary, page, 4.5f)
            assertContrast("error", error, page, 4.5f)
            assertContrast("success", success, page, 4.5f)
            assertContrast("secondary", secondary, page, 3f)
            assertContrast("borderStrong", borderStrong, page, 3f)
        }
        assertContrast("textPrimary on border", textPrimary, border, 4.5f) // "Photo unavailable"
        assertContrast("onPrimary", onPrimary, primary, 4.5f)
        assertContrast("onTertiary", onTertiary, tertiary, 4.5f)
        assertContrast("onError", onError, error, 4.5f)
        assertContrast("onSuccess", onSuccess, success, 4.5f)
        assertContrast("onSecondary", onSecondary, secondary, 3f)
    }

    private fun assertContrast(name: String, a: Color, b: Color, minimum: Float) {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        val ratio = (light + 0.05f) / (dark + 0.05f)
        assertTrue(ratio >= minimum, "$name contrast is $ratio, expected at least $minimum")
    }
}
