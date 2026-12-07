package com.filepocket.app

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class BrowserPaletteTest {
    private fun luminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val s = ((color shr shift) and 255).toDouble() / 255
            return if (s <= .04045) s / 12.92 else ((s + .055) / 1.055).pow(2.4)
        }
        return .2126 * channel(16) + .7152 * channel(8) + .0722 * channel(0)
    }
    private fun contrast(a: Long, b: Long): Double {
        val x = luminance(a); val y = luminance(b)
        return (max(x,y) + .05) / (min(x,y) + .05)
    }
    @Test fun normalTextMeetsContrastInBothThemesAndSelectedRows() {
        for (p in listOf(BrowserPalette.Light, BrowserPalette.Dark)) {
            for (surface in listOf(p.background, p.surface, p.selected)) {
                assertTrue("Primary text contrast", contrast(p.text, surface) >= 4.5)
                assertTrue("Secondary text contrast", contrast(p.secondaryText, surface) >= 4.5)
            }
            assertTrue("Primary button text contrast", contrast(p.primary, p.onPrimary) >= 4.5)
        }
    }
    @Test fun EnabledControlsAndFocusIndicatorsMeetNonTextContrast() {
        for (p in listOf(BrowserPalette.Light, BrowserPalette.Dark)) {
            for (surface in listOf(p.background, p.surface)) {
                assertTrue("Control boundary", contrast(p.outline, surface) >= 3)
                assertTrue("Active and focus indicator", contrast(p.primary, surface) >= 3)
            }
        }
    }
    @Test fun fileIconsRemainVisibleAgainstUnselectedAndSelectedSurfaces() {
        for ((p,f) in listOf(BrowserPalette.Light to BrowserFileColors.Light, BrowserPalette.Dark to BrowserFileColors.Dark)) {
            for (icon in listOf(f.image,f.video,f.audio,f.document,f.apk)) {
                for (surface in listOf(p.surface,p.background,p.selected)) assertTrue("File icon contrast",contrast(icon,surface) >= 3)
            }
            // Filled folders can be identified by their silhouette or outline;
            // the crease/outline must also stay distinct from the yellow fill.
            assertTrue("Folder detail contrast", contrast(f.folder, f.folderFill) >= 3)
            for (surface in listOf(p.surface,p.background,p.selected))
                assertTrue("Folder silhouette contrast", max(contrast(f.folder, surface), contrast(f.folderFill, surface)) >= 3)
        }
    }
}
