package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class AndroidCollectionTest {
    @Test fun recentUsesDateAddedInSecondsAndIncludesDocuments() {
        val now = 1_800_000_000_123L
        val query = AndroidCollection.RECENT.query(35, now)
        assertTrue(query.selection.contains("date_added >= ?"))
        assertEquals("1799395200", query.args.last())
        // Recent files must not be restricted to the image/video media types.
        assertFalse(query.selection.contains("media_type = ?"))
    }

    @Test fun legacyDeviceDoesNotQueryColumnsIntroducedLater() {
        val query = AndroidCollection.IMAGES.query(26, 0)
        assertFalse(query.selection.contains("is_pending"))
        assertFalse(query.selection.contains("is_trashed"))
    }

    @Test fun unpublishedAndTrashedFilesAreExcludedWhenSupported() {
        val q29 = AndroidCollection.VIDEOS.query(29, 0)
        assertTrue(q29.selection.contains("is_pending = 0"))
        assertFalse(q29.selection.contains("is_trashed"))
        val q30 = AndroidCollection.VIDEOS.query(30, 0)
        assertTrue(q30.selection.contains("is_pending = 0"))
        assertTrue(q30.selection.contains("is_trashed = 0"))
    }
}
