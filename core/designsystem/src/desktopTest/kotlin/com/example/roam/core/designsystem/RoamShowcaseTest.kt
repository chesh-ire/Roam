package com.example.roam.core.designsystem

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.platform.FontLoadResult
import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.showcase.RoamShowcase
import com.example.roam.core.designsystem.theme.RoamTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RoamShowcaseTest {
    @Test
    fun `showcase renders in light`() = render("light", darkTheme = false)

    @Test
    fun `showcase renders in dark`() = render("dark", darkTheme = true)

    @Test
    fun `text styles resolve to the bundled fonts`() = runDesktopComposeUiTest {
        lateinit var serif: FontFamily
        lateinit var sans: FontFamily
        setContent {
            RoamTheme {
                serif = RoamTheme.typography.display.fontFamily!!
                sans = RoamTheme.typography.body.fontFamily!!
            }
        }
        waitForIdle()
        fun family(font: FontFamily, weight: FontWeight, style: FontStyle = FontStyle.Normal) =
            (createFontFamilyResolver().resolve(font, weight, style).value as FontLoadResult).typeface!!.let {
                Triple(it.familyName.substringBefore(' '), it.fontStyle.weight, it.isItalic)
            }
        assertEquals(Triple("Lora", 500, false), family(serif, FontWeight.Medium))
        assertEquals(Triple("Lora", 600, false), family(serif, FontWeight.SemiBold))
        assertEquals(Triple("Lora", 500, true), family(serif, FontWeight.Medium, FontStyle.Italic))
        assertEquals(Triple("Inter", 400, false), family(sans, FontWeight.Normal))
        assertEquals(Triple("Inter", 500, false), family(sans, FontWeight.Medium))
        assertEquals(Triple("Inter", 600, false), family(sans, FontWeight.SemiBold))
    }

    @Test
    fun `text field exposes its label and accepts input`() = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        setContent { RoamTheme { RoamShowcase() } }
        onNode(hasText("Untitled entry") and hasSetTextAction()).performTextInput("Low tide")
        onNode(hasText("Low tide") and hasSetTextAction()).assertExists()
        onNode(hasText("Field note") and hasSetTextAction()).assertExists()
        onNode(hasText("Collection") and hasText("Read only for now")).assertIsNotEnabled()
    }

    private fun render(name: String, darkTheme: Boolean) = runDesktopComposeUiTest(WIDTH, HEIGHT) {
        setContent { RoamTheme(darkTheme) { RoamShowcase(Modifier.requiredWidth(WIDTH.dp)) } }
        onNodeWithText("Start an entry").assertExists()
        save(name)
    }

    /** Written for visual review; see core/designsystem/build/reports/showcase. */
    private fun ComposeUiTest.save(name: String) {
        val file = File("build/reports/showcase/$name.png").apply { parentFile.mkdirs() }
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", file)
    }

    private companion object {
        const val WIDTH = 480
        const val HEIGHT = 2600
    }
}
