package com.example.roam.core.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The three width bands Roam adapts to, derived from the window's width alone so every platform
 * shares one strategy. Screens read the class from [LocalWindowSizeClass] rather than measuring
 * their own width, keeping the breakpoints in one place.
 *
 * Breakpoints follow the common Material guidance: phones and narrow windows are [Compact],
 * small tablets and half-screen desktop windows are [Medium], and full desktop or large tablet
 * windows are [Expanded].
 */
enum class WindowSizeClass {
    Compact,
    Medium,
    Expanded;

    companion object {
        /** Below this a window is [Compact]. */
        val MediumMinWidth: Dp = 600.dp

        /** At or above this a window is [Expanded]. */
        val ExpandedMinWidth: Dp = 840.dp

        fun fromWidth(width: Dp): WindowSizeClass = when {
            width < MediumMinWidth -> Compact
            width < ExpandedMinWidth -> Medium
            else -> Expanded
        }
    }
}

/**
 * Number of columns a visual feed (Home, collections) should use at this width. A single column
 * keeps reading comfortable on phones and half-screen windows; wide windows gain a second column
 * so the extra space carries content rather than stretching one column across the whole display.
 */
val WindowSizeClass.feedColumns: Int
    get() = if (this == WindowSizeClass.Expanded) 2 else 1

/** The smallest a collection card may be before the grid drops a column. Drives adaptive grids. */
val CollectionCellMinWidth: Dp = 320.dp

/**
 * The current window size class. Provided once at the app shell from the window's measured width;
 * defaults to [WindowSizeClass.Compact] so a screen rendered on its own (previews, tests) behaves
 * like a phone.
 */
val LocalWindowSizeClass = staticCompositionLocalOf { WindowSizeClass.Compact }
