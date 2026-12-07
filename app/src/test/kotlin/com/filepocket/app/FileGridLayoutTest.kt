package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class FileGridLayoutTest {
    @Test fun phoneWidthsShowAtLeastTwoItemsAfterSidebarAndGutters() {
        for (appWidth in listOf(320f, 360f, 384f, 412f)) {
            assertEquals(2, FileGridLayout.columns(appWidth - 72 - 12 - 24))
        }
    }

    @Test fun smallestTwoColumnWidthKeepsBothTouchControlsInsideEachCard() {
        assertEquals(1, FileGridLayout.columns(211f))
        assertEquals(2, FileGridLayout.columns(212f))
        for (width in 212..1600) {
            val columns = FileGridLayout.columns(width.toFloat())
            val cellWidth = (width - (columns - 1) * FileGridLayout.GAP_DP).toFloat() / columns
            assertTrue("width=$width columns=$columns", cellWidth >= FileGridLayout.MIN_CELL_DP)
        }
    }

    @Test fun widerPanesNeverReduceColumnsAndTabletsKeepUsefulThumbnailSize() {
        var previous = 1
        for (width in 0..1600) {
            val columns = FileGridLayout.columns(width.toFloat())
            assertTrue(columns >= previous)
            previous = columns
        }
        assertEquals(3, FileGridLayout.columns(440f))
        assertEquals(4, FileGridLayout.columns(588f))
    }

    @Test fun viewCyclePreservesAllThreeModesAndReturnsToStart() {
        assertEquals(FileViewMode.GRID, FileViewMode.LIST.next())
        assertEquals(FileViewMode.DETAILS, FileViewMode.GRID.next())
        assertEquals(FileViewMode.LIST, FileViewMode.DETAILS.next())
    }

    @Test fun narrowWindowSkipsDetailsAndMapsSavedDetailsWithoutLosingWideChoice() {
        val saved = FileViewMode.DETAILS
        assertEquals(FileViewMode.LIST, saved.displayed(true))
        assertEquals(FileViewMode.DETAILS, saved.displayed(false))
        assertEquals(FileViewMode.GRID, saved.next(true))
        assertEquals(FileViewMode.GRID, FileViewMode.LIST.next(true))
        assertEquals(FileViewMode.LIST, FileViewMode.GRID.next(true))
    }

}
