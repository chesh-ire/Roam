package com.example.roam.core.domain.richtext

import com.example.roam.core.domain.model.JournalEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The entry's text without formatting, or null if it has none or it cannot be read. */
val JournalEntry.plainText: String?
    get() = (content?.let(RichTextCodec::decode) as? RichTextDecodeResult.Success)?.document?.plainText

/** Converts between [RichTextDocument] and the JSON held in `JournalEntry.content`. */
object RichTextCodec {
    // Strict about unknown keys: ignoring them would lose data when the document is saved again.
    private val json = Json

    fun encode(document: RichTextDocument): String = json.encodeToString(document)

    fun decode(content: String): RichTextDecodeResult = try {
        val root = json.parseToJsonElement(content).jsonObject
        val version = root.getValue("version").jsonPrimitive.int
        when {
            version > RichTextDocument.CURRENT_VERSION -> RichTextDecodeResult.UnsupportedVersion(version)
            // When version 2 exists, upgrade older JSON here before decoding it.
            else -> RichTextDecodeResult.Success(json.decodeFromJsonElement(root))
        }
    } catch (_: IllegalArgumentException) { // includes SerializationException
        RichTextDecodeResult.Malformed
    } catch (_: NoSuchElementException) { // no version
        RichTextDecodeResult.Malformed
    }
}

sealed interface RichTextDecodeResult {
    data class Success(val document: RichTextDocument) : RichTextDecodeResult

    /** Written by a newer Roam. Show it as read-only and never overwrite it. */
    data class UnsupportedVersion(val version: Int) : RichTextDecodeResult

    data object Malformed : RichTextDecodeResult
}
