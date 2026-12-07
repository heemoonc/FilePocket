package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class PhoneGalleryPolicyTest {
    @Test fun phoneHasThreeColumnsWithoutPermanentRail() {
        for (appWidth in listOf(320f, 360f, 384f, 412f)) {
            assertEquals(3, PhoneGalleryPolicy.columns(appWidth - 16f))
        }
    }
    @Test fun narrowWindowsFallBackWithoutOverlappingTouchTargets() {
        for (width in 96..600) {
            val columns = PhoneGalleryPolicy.columns(width.toFloat())
            assertTrue(columns in 1..3)
            assertTrue((width - (columns - 1) * PhoneGalleryPolicy.GAP_DP).toFloat() / columns >= 96f)
        }
        assertEquals(2, PhoneGalleryPolicy.columns(299f))
        assertEquals(3, PhoneGalleryPolicy.columns(300f))
    }
    @Test fun tabletPanesDoNotTriggerPhoneLayoutByTheirOwnWidth() {
        assertTrue(PhoneGalleryPolicy.compact(599f))
        assertFalse(PhoneGalleryPolicy.compact(600f))
        assertFalse(PhoneGalleryPolicy.compact(1164f))
    }
    @Test fun phoneToolbarReservesMenuTitleAndOverflowAndLosesNoActions() {
        for (folder in listOf(false, true)) for (width in 144..600) {
            val bar = PhoneGalleryPolicy.toolbar(width.toFloat(), folder)
            assertTrue(144 + bar.visible.size * 48 <= width)
            val commands = bar.visible + bar.overflow
            assertEquals(NavigationCommand.entries.filter { folder || it != NavigationCommand.SEARCH }.toSet(), commands.toSet())
            assertEquals(commands.size, commands.toSet().size)
            assertTrue(bar.overflow.contains(NavigationCommand.BACK))
            assertTrue(bar.overflow.contains(NavigationCommand.UP))
        }
    }
}
