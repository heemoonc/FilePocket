package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class ThemeModeTest {
    @Test fun manualChoiceOverridesSystemWhileSystemModeTracksIt() {
        assertFalse(ThemeMode.System.isDark(false))
        assertTrue(ThemeMode.System.isDark(true))
        for (systemDark in listOf(false, true)) {
            assertFalse(ThemeMode.Light.isDark(systemDark))
            assertTrue(ThemeMode.Dark.isDark(systemDark))
        }
    }
    @Test fun savedModeRestoresAndUnknownOrMissingValueUsesSystem() {
        for (mode in ThemeMode.entries) assertEquals(mode, ThemeMode.parse(mode.storedValue))
        assertEquals(ThemeMode.System, ThemeMode.parse(null))
        assertEquals(ThemeMode.System, ThemeMode.parse("obsolete-value"))
    }
}
