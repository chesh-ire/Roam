package com.example.roam.core.domain.model

/** A human-readable name for display. Lives in the domain so Home and Journal agree on it. */
val EntryType.label: String
    get() = when (this) {
        EntryType.THOUGHT -> "Thought"
        EntryType.NOTE -> "Note"
        EntryType.PHOTO -> "Photo"
        EntryType.FACT -> "Fact"
        EntryType.REFERENCE -> "Reference"
    }
