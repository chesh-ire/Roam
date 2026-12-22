package com.example.roam.core.domain.model

import kotlin.uuid.Uuid

/** Creates identifiers for new domain objects. Replaceable so tests are deterministic. */
fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Uuids = IdGenerator { Uuid.random().toString() }
    }
}

/**
 * True for a UUID in canonical form (lowercase, dashed). Other spellings of the same UUID are
 * rejected because ids are compared as strings.
 */
fun isValidId(id: String): Boolean = Uuid.parseHexDashOrNull(id)?.toString() == id
