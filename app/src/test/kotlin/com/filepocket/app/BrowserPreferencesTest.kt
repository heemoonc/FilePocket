package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class BrowserPreferencesTest {
    private val disk = mutableMapOf<String, String>()
    private fun reopen() = BrowserPreferences({ disk[it] }, { disk.putAll(it) })
    @Test fun freshInstallUsesNewestModifiedFirstForBothPanes() {
        for (pane in listOf("left", "right")) {
            val display = reopen().display(pane)
            assertEquals(1, display.sort); assertFalse(display.ascending)
            val dates = listOf(5L, 20L, 10L)
            assertEquals(listOf(20L,10L,5L), dates.sortedWith(fileComparator(display.sort, display.ascending, { false }, { it.toString() }, { 0L }, { it })))
        }
    }
    @Test fun reopeningRetainsIndependentModesAndSortDirections() {
        val left = PaneDisplaySettings(2, true, FileViewMode.GRID)
        val right = PaneDisplaySettings(0, false, FileViewMode.DETAILS)
        reopen().saveDisplay("left", left); reopen().saveDisplay("right", right)
        val restarted = reopen()
        assertEquals(left, restarted.display("left")); assertEquals(right, restarted.display("right"))
    }
    @Test fun explicitNameAscendingIsNotOverwrittenByNewDefaults() {
        reopen().saveDisplay("left", PaneDisplaySettings(0, true, FileViewMode.LIST))
        assertEquals(PaneDisplaySettings(0, true, FileViewMode.LIST), reopen().display("left"))
        assertEquals(PaneDisplaySettings(), reopen().display("right"))
    }
    @Test fun collapsedSideAndActivePaneSurviveRestartAndRestore() {
        for (hidden in 0..1) {
            val layout = PaneLayout().collapse(hidden, false)
            reopen().saveLayout(layout); assertEquals(layout, reopen().layout())
            val restored = reopen().layout().restorePane(hidden)
            reopen().saveLayout(restored); assertEquals(PaneLayout(active = hidden), reopen().layout())
        }
    }
    @Test fun invalidStoredValuesRecoverPerField() {
        disk.putAll(mapOf("left.sort" to "19", "left.ascending" to "invalid", "left.view" to "REMOVED", "pane.active" to "1", "pane.collapsed" to "1"))
        assertEquals(PaneDisplaySettings(), reopen().display("left"))
        assertEquals(PaneLayout(), reopen().layout())
        disk["left.sort"] = "2"
        assertEquals(2, reopen().display("left").sort)
    }
    @Test fun unchangedRecompositionDoesNotWriteToDisk() {
        var writes = 0
        val store = BrowserPreferences({ disk[it] }, { writes++; disk.putAll(it) })
        repeat(20) { store.saveLayout(PaneLayout(1,0)) }
        repeat(20) { store.saveDisplay("left", PaneDisplaySettings()) }
        assertEquals(2, writes)
    }
}
