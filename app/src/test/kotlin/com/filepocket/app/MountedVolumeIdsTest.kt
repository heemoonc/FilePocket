package com.filepocket.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class MountedVolumeIdsTest {
    @Test fun unpluggedSafGrantDoesNotMakeVolumeAvailable() {
        assertFalse(MountedVolumeIds.contains("ABCD-1234:Documents", listOf("primary")))
        assertTrue(MountedVolumeIds.contains("ABCD-1234:Documents", listOf("primary", "ABCD-1234")))
    }
    @Test fun primaryAndUuidComparisonUseWholeVolumeId() {
        assertTrue(MountedVolumeIds.contains("primary:Download", listOf("primary")))
        assertTrue(MountedVolumeIds.contains("abcd-1234:", listOf("ABCD-1234")))
        assertFalse(MountedVolumeIds.contains("ABCD-12345:Docs", listOf("ABCD-1234")))
        assertFalse(MountedVolumeIds.contains("missing:", listOf("primary")))
    }
    @Test fun nativeRootUpdatesImmediatelyAndDoesNotMatchSiblingPrefix() {
        val primary = File("/storage/emulated/0")
        val usb = File("/storage/ABCD-1234")
        var mounted = listOf(primary, usb)
        val store = NativeFileStore({ mounted }, { true })
        assertEquals(usb, store.root(File(usb, "Documents/file.txt")))
        assertNull(store.root(File("/storage/ABCD-12345/Documents")))
        mounted = listOf(primary)
        assertNull(store.root(File(usb, "Documents/file.txt")))
        assertEquals(primary, store.root(File(primary, "Download")))
    }
}
