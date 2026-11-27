package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class PaneLayoutTest {
    @Test fun collapsingEitherPaneActivatesTheVisiblePane() {
        for (index in 0..1) {
            val result = PaneLayout(active = index).collapse(index, busy = false)
            assertEquals(index, result.collapsed)
            assertEquals(1 - index, result.active)
        }
    }

    @Test fun restoringEitherPaneActivatesItForSidebarNavigation() {
        for (index in 0..1) {
            val result = PaneLayout().collapse(index, false).restorePane(index)
            assertNull(result.collapsed)
            assertEquals(index, result.active)
        }
    }

    @Test fun cannotCollapseLastVisiblePane() {
        for (hidden in 0..1) {
            val layout = PaneLayout(active = 1 - hidden, collapsed = hidden)
            assertEquals(layout, layout.collapse(1 - hidden, false))
        }
    }

    @Test fun busyPaneCannotBeCollapsedButCanBeRestoredToInspectProgress() {
        assertEquals(PaneLayout(), PaneLayout().collapse(0, true))
        assertEquals(PaneLayout(active = 0), PaneLayout(active = 1, collapsed = 0).restorePane(0))
    }

    @Test fun hiddenPaneCannotStealActivationFromVisiblePane() {
        for (hidden in 0..1) {
            val layout = PaneLayout(active = 1 - hidden, collapsed = hidden)
            assertEquals(layout, layout.activate(hidden))
        }
    }

    @Test fun visiblePaneCanBeActivatedWhenBothOpen() {
        assertEquals(1, PaneLayout().activate(1).active)
        assertEquals(0, PaneLayout(active = 1).activate(0).active)
    }

    @Test fun repeatedCollapseAndRestoreCommandsAreIdempotent() {
        for (index in 0..1) {
            val hidden = PaneLayout().collapse(index, false)
            assertEquals(hidden, hidden.collapse(index, false))
            val visible = hidden.restorePane(index)
            assertEquals(visible, visible.restorePane(index))
        }
    }

    @Test fun staleRestoreCannotSwitchOrOpenTheOtherCollapsedPane() {
        val layout = PaneLayout(active = 1, collapsed = 0)
        assertEquals(layout, layout.restorePane(1))
        assertEquals(PaneLayout(active = 1), PaneLayout(active = 1).restorePane(0))
    }

    @Test fun savedLayoutsRoundTrip() {
        for (layout in listOf(PaneLayout(), PaneLayout(1), PaneLayout(0, 1), PaneLayout(1, 0)))
            assertEquals(layout, PaneLayout.restore(layout.saved()))
    }

    @Test fun invalidSavedLayoutFallsBackToVisibleDefault() {
        for (values in listOf(emptyList(), listOf(2, -1), listOf(0, 0), listOf(1, 1), listOf(0, 9), listOf(0, -2), listOf(0, -1, 7)))
            assertEquals(PaneLayout(), PaneLayout.restore(values))
    }
}
