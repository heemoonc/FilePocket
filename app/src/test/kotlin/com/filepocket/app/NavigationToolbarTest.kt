package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class NavigationToolbarTest {
    @Test fun phonePaneKeepsMenuOnTheSameRow() {
        // 384dp app - 72dp rail - 12dp outside gutter - 24dp pane gutters.
        val bar = NavigationToolbar.forWidth(276f, true)
        assertEquals(listOf(NavigationCommand.BACK, NavigationCommand.UP, NavigationCommand.SEARCH, NavigationCommand.REFRESH), bar.visible)
        assertEquals(listOf(NavigationCommand.FORWARD), bar.overflow)
        assertTrue((bar.visible.size + 1) * 48 <= 276)
    }
    @Test fun narrowPaneKeepsBackSearchAndOverflowReachable() {
        val bar = NavigationToolbar.forWidth(191f, true)
        assertEquals(listOf(NavigationCommand.BACK, NavigationCommand.SEARCH), bar.visible)
        assertTrue(bar.overflow.contains(NavigationCommand.UP))
        assertTrue(bar.overflow.contains(NavigationCommand.REFRESH))
    }
    @Test fun exactBoundariesNeverLoseActionsOrExceedWidth() {
        for (folder in listOf(false, true)) for (width in 48..800) {
            val bar = NavigationToolbar.forWidth(width.toFloat(), folder)
            assertTrue((bar.visible.size + 1) * 48 <= width)
            val combined = bar.visible + bar.overflow
            assertEquals(combined.size, combined.toSet().size)
            assertEquals(NavigationCommand.entries.filter { folder || it != NavigationCommand.SEARCH }.toSet(), combined.toSet())
        }
    }
    @Test fun tabletRetainsAllButtonsWhileHomeOmitsSearch() {
        assertEquals(NavigationCommand.entries, NavigationToolbar.forWidth(288f, true).visible)
        assertTrue(NavigationToolbar.forWidth(288f, true).overflow.isEmpty())
        assertFalse(NavigationToolbar.forWidth(240f, false).visible.contains(NavigationCommand.SEARCH))
        assertTrue(NavigationToolbar.forWidth(240f, false).overflow.isEmpty())
    }
    @Test fun restoreReservationAndTinyWindowStillExposeAllCommands() {
        val bar = NavigationToolbar.forWidth(276f - 65f, true)
        assertTrue((bar.visible.size + 1) * 48 + 65 <= 276)
        assertTrue(NavigationToolbar.forWidth(47f, true).visible.isEmpty())
        assertEquals(NavigationCommand.entries, NavigationToolbar.forWidth(0f, true).overflow)
    }
}
