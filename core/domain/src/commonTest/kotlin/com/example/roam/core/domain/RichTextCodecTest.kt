package com.example.roam.core.domain

import com.example.roam.core.domain.richtext.RichTextBlock.BulletedList
import com.example.roam.core.domain.richtext.RichTextBlock.Heading
import com.example.roam.core.domain.richtext.RichTextBlock.NumberedList
import com.example.roam.core.domain.richtext.RichTextBlock.Paragraph
import com.example.roam.core.domain.richtext.RichTextCodec
import com.example.roam.core.domain.richtext.RichTextDecodeResult
import com.example.roam.core.domain.richtext.RichTextDocument
import com.example.roam.core.domain.richtext.RichTextListItem
import com.example.roam.core.domain.richtext.RichTextMark
import com.example.roam.core.domain.richtext.RichTextSpan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RichTextCodecTest {
    private val document = RichTextDocument(
        listOf(
            Heading(2, listOf(RichTextSpan("Tides"))),
            Paragraph(
                listOf(
                    RichTextSpan("Low at "),
                    RichTextSpan("six", setOf(RichTextMark.Bold, RichTextMark.Italic)),
                ),
            ),
            BulletedList(listOf(RichTextListItem(listOf(RichTextSpan("Boots"))))),
            NumberedList(listOf(RichTextListItem(listOf(RichTextSpan("Walk"))))),
        ),
    )

    // Pins the stored format: if this changes, existing journals need a new version and an upgrade.
    private val version1 = """{"blocks":[""" +
        """{"type":"heading","level":2,"spans":[{"text":"Tides"}]},""" +
        """{"type":"paragraph","spans":[{"text":"Low at "},{"text":"six","marks":["bold","italic"]}]},""" +
        """{"type":"bulleted_list","items":[{"spans":[{"text":"Boots"}]}]},""" +
        """{"type":"numbered_list","items":[{"spans":[{"text":"Walk"}]}]}""" +
        """],"version":1}"""

    @Test
    fun `version 1 format is stable in both directions`() {
        assertEquals(version1, RichTextCodec.encode(document))
        assertEquals(RichTextDecodeResult.Success(document), RichTextCodec.decode(version1))
    }

    @Test
    fun `plain text has one line per paragraph and list item`() {
        assertEquals("Tides\nLow at six\nBoots\nWalk", document.plainText)
        assertTrue(RichTextDocument(emptyList()).isBlank)
    }

    @Test
    fun `newer versions are reported rather than misread`() {
        assertEquals(
            RichTextDecodeResult.UnsupportedVersion(2),
            RichTextCodec.decode("""{"version":2,"blocks":[{"type":"table"}]}"""),
        )
    }

    @Test
    fun `anything else is malformed`() {
        for (content in listOf(
            "", "Low at six", "<p>Low</p>", "[]", "null", "{}",
            """{"blocks":[]}""",
            """{"version":0,"blocks":[]}""",
            """{"version":"one","blocks":[]}""",
            """{"version":1}""",
            """{"version":1,"blocks":[{"type":"table"}]}""",
            """{"version":1,"blocks":[],"extra":true}""",
            """{"version":1,"blocks":[{"type":"heading","level":9,"spans":[]}]}""",
        )) {
            assertEquals(RichTextDecodeResult.Malformed, RichTextCodec.decode(content), content)
        }
    }

    @Test
    fun `heading level is limited`() {
        assertFailsWith<IllegalArgumentException> { Heading(0, emptyList()) }
    }
}
