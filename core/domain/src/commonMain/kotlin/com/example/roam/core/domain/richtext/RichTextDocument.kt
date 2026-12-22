package com.example.roam.core.domain.richtext

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Rich text as a list of blocks. Read and write it with [RichTextCodec].
 *
 * The serialized form is stored in users' journals. Any change to it, including a new block type,
 * mark or property, must raise [CURRENT_VERSION], and [RichTextCodec] must keep reading every
 * earlier version. Older apps then recognise newer content instead of silently dropping parts.
 */
@Serializable
data class RichTextDocument(
    val blocks: List<RichTextBlock>,
    @OptIn(ExperimentalSerializationApi::class)
    @EncodeDefault
    val version: Int = CURRENT_VERSION,
) {
    init {
        require(version == CURRENT_VERSION) { "In-memory documents always use version $CURRENT_VERSION" }
    }

    /** The text without formatting, one line per paragraph, heading or list item. */
    val plainText: String
        get() = blocks.flatMap { it.lines }.joinToString("\n") { line -> line.joinToString("") { it.text } }

    val isBlank: Boolean
        get() = plainText.isBlank()

    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
sealed interface RichTextBlock {
    /** Text of the block, split where a reader would see a new line. */
    val lines: List<List<RichTextSpan>>

    @Serializable
    @SerialName("paragraph")
    data class Paragraph(val spans: List<RichTextSpan>) : RichTextBlock {
        override val lines get() = listOf(spans)
    }

    @Serializable
    @SerialName("heading")
    data class Heading(val level: Int, val spans: List<RichTextSpan>) : RichTextBlock {
        init {
            require(level in LEVELS) { "Heading level must be in $LEVELS, was $level" }
        }

        override val lines get() = listOf(spans)

        companion object {
            val LEVELS = 1..3
        }
    }

    @Serializable
    @SerialName("bulleted_list")
    data class BulletedList(val items: List<RichTextListItem>) : RichTextBlock {
        override val lines get() = items.map { it.spans }
    }

    @Serializable
    @SerialName("numbered_list")
    data class NumberedList(val items: List<RichTextListItem>) : RichTextBlock {
        override val lines get() = items.map { it.spans }
    }
}

/** An object rather than a bare list of spans, leaving room for nesting or checkboxes. */
@Serializable
data class RichTextListItem(val spans: List<RichTextSpan>)

/** A run of text sharing the same formatting. */
@Serializable
data class RichTextSpan(
    val text: String,
    val marks: Set<RichTextMark> = emptySet(),
)

@Serializable
enum class RichTextMark {
    @SerialName("bold")
    Bold,

    @SerialName("italic")
    Italic,
}
