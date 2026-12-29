package com.example.roam.core.designsystem

import androidx.compose.ui.unit.dp
import com.example.roam.core.designsystem.theme.WindowSizeClass
import com.example.roam.core.designsystem.theme.feedColumns
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowSizeClassTest {

    @Test
    fun `width below the medium breakpoint is compact`() {
        assertEquals(WindowSizeClass.Compact, WindowSizeClass.fromWidth(0.dp))
        assertEquals(WindowSizeClass.Compact, WindowSizeClass.fromWidth(360.dp))
        assertEquals(WindowSizeClass.Compact, WindowSizeClass.fromWidth(599.dp))
    }

    @Test
    fun `width in the medium band is medium`() {
        assertEquals(WindowSizeClass.Medium, WindowSizeClass.fromWidth(600.dp))
        assertEquals(WindowSizeClass.Medium, WindowSizeClass.fromWidth(720.dp))
        assertEquals(WindowSizeClass.Medium, WindowSizeClass.fromWidth(839.dp))
    }

    @Test
    fun `width at or above the expanded breakpoint is expanded`() {
        assertEquals(WindowSizeClass.Expanded, WindowSizeClass.fromWidth(840.dp))
        assertEquals(WindowSizeClass.Expanded, WindowSizeClass.fromWidth(1280.dp))
    }

    @Test
    fun `only expanded windows gain a second feed column`() {
        assertEquals(1, WindowSizeClass.Compact.feedColumns)
        assertEquals(1, WindowSizeClass.Medium.feedColumns)
        assertEquals(2, WindowSizeClass.Expanded.feedColumns)
    }
}
