package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class NavigationHistoryTest {
    private data class Location(val path: String, val search: String = "", val sort: Int = 0)

    @Test fun restoresLocationAndFiltersInBothDirections() {
        val root = Location("/A", "보고서", 2)
        val target = Location("/A/target")
        val history = NavigationHistory(root).visit(target)
        assertEquals(root, history.back().current)
        assertEquals(target, history.back().forward().current)
        assertNull(history.next)
        assertNull(history.back().previous)
    }
    @Test fun newDestinationDiscardsForwardBranchButRefreshDoesNot() {
        val history = NavigationHistory("home").visit("A").visit("B").back()
        assertEquals("B", history.replaceCurrent("A refreshed").next)
        val branched = history.replaceCurrent("A refreshed").visit("C")
        assertNull(branched.next)
        assertEquals("A refreshed", branched.back().current)
        assertEquals("home", branched.back().back().current)
    }
    @Test fun repeatedDestinationDoesNotTrapBackNavigation() {
        val history = NavigationHistory("home").visit("A").visit("A")
        assertEquals("home", history.back().current)
        assertEquals(history.back(), history.back().back())
        assertEquals(history, history.forward())
    }
    @Test fun panesHaveIndependentBranchesAndFilterSnapshots() {
        val left = NavigationHistory(Location("home")).visit(Location("A"))
            .replaceCurrent(Location("A", "txt", 1)).visit(Location("A/target"))
        val right = NavigationHistory(Location("home")).visit(Location("B"))
        assertEquals(Location("A", "txt", 1), left.back().current)
        assertEquals(Location("B"), right.current)
        assertEquals(Location("home"), right.back().current)
    }
    @Test fun historyIsBoundedDuringLongSessions() {
        var history = NavigationHistory(0)
        repeat(150) { history = history.visit(it + 1) }
        repeat(99) { history = history.back() }
        assertEquals(51, history.current)
        assertNull(history.previous)
        repeat(99) { history = history.forward() }
        assertEquals(150, history.current)
        assertNull(history.next)
    }
}
