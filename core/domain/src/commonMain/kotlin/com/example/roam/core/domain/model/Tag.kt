package com.example.roam.core.domain.model

/**
 * @property name as the user wrote it, apart from surrounding and repeated whitespace.
 * @property normalizedName identity of the tag: no two tags share one.
 */
data class Tag(
    val id: String,
    val name: String,
    val normalizedName: String,
) {
    companion object {
        private val Whitespace = Regex("\\s+")

        /** [name] tidied for display: trimmed, with runs of whitespace collapsed to one space. */
        fun displayName(name: String): String = name.trim().replace(Whitespace, " ")

        /** [displayName] in locale-independent lowercase, so " Slow  Travel" equals "slow travel". */
        fun normalize(name: String): String = displayName(name).lowercase()
    }
}

/** Marks an entry with a tag. The pair is the identity: an entry has a given tag at most once. */
data class EntryTag(
    val entryId: String,
    val tagId: String,
)
