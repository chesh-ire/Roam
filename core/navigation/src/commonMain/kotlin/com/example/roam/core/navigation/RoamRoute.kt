package com.example.roam.core.navigation

import kotlinx.serialization.Serializable

/**
 * Every destination in Roam. Features reference routes from here instead of
 * depending on each other, so cross-feature navigation never couples feature modules.
 *
 * The serializable type is the route: there are no route strings. A destination with arguments
 * is a data class, e.g. [EntryDetail].
 */
@Serializable
sealed interface RoamRoute {
    @Serializable
    data object Home : RoamRoute

    @Serializable
    data object Journal : RoamRoute

    /** The editor with a new, blank entry. */
    @Serializable
    data object Capture : RoamRoute

    @Serializable
    data object Collections : RoamRoute

    @Serializable
    data object Search : RoamRoute

    @Serializable
    data object Settings : RoamRoute

    @Serializable
    data class EntryDetail(val entryId: String) : RoamRoute

    @Serializable
    data class EditEntry(val entryId: String) : RoamRoute

    @Serializable
    data class CollectionDetail(val collectionId: String) : RoamRoute

    /** Browse all tags. */
    @Serializable
    data object Tags : RoamRoute

    @Serializable
    data class TagEntries(val tagId: String) : RoamRoute
}
