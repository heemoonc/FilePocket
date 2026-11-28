package com.filepocket.app

import java.io.IOException
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FolderPickerStateTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val root = FolderPlace("root", "Internal storage", writable = true)
    private val usb = FolderPlace("usb", "USB", writable = true)
    private val folder = FolderPlace("folder", "Documents", writable = true)
    private val readOnly = FolderPlace("read-only", "Read only", writable = false)
    private open inner class Source : FolderPickerSource {
        var denied = false
        override suspend fun roots() = listOf(root.copy(writable = false), usb.copy(writable = false))
        override suspend fun initialPath(id: String): List<FolderPlace> = when (id) {
            "folder" -> listOf(root, folder)
            "root" -> listOf(root)
            "usb" -> listOf(usb)
            else -> throw IOException("Missing folder")
        }
        override suspend fun inspect(id: String) = when (id) {
            "root" -> root; "usb" -> usb; "folder" -> folder; "read-only" -> readOnly
            "slow" -> FolderPlace("slow", "Slow", writable = true)
            else -> throw IOException("Missing folder")
        }
        override suspend fun children(id: String): List<FolderPlace> {
            if (id == "folder" && denied) throw IOException("Provider denied access")
            return if (id == "root") listOf(readOnly, folder) else emptyList()
        }
    }
    private fun state(source: FolderPickerSource = Source()) = FolderPickerState(scope, source, Dispatchers.Unconfined)
    @After fun cleanup() { scope.cancel() }

    @Test fun storageOverviewCannotBeSelectedAndKeepsPrimaryStorageFirst() {
        val picker = state(); picker.open()
        assertEquals(listOf("root", "usb"), picker.entries.map { it.id })
        assertTrue(picker.path.isEmpty()); assertFalse(picker.canSelect); assertNull(picker.selectedId())
        picker.enter(picker.entries.first())
        assertEquals("root", picker.selectedId())
        assertEquals(listOf("folder", "read-only"), picker.entries.map { it.id })
    }
    @Test fun currentPaneFolderIsInitialDestinationAndBreadcrumbsNavigate() {
        val picker = state(); picker.open("folder")
        assertEquals(listOf("root", "folder"), picker.path.map { it.id })
        assertEquals("folder", picker.selectedId())
        picker.up(); assertEquals("root", picker.selectedId())
        picker.enter(folder); picker.jump(0); assertEquals("root", picker.selectedId())
        picker.home(); assertNull(picker.selectedId())
    }
    @Test fun readOnlyFolderCanBeViewedButNeverSelected() {
        val picker = state(); picker.open("root"); picker.enter(readOnly)
        assertEquals("read-only", picker.current?.id)
        assertFalse(picker.canSelect); assertNull(picker.selectedId())
        picker.up(); assertTrue(picker.canSelect)
    }
    @Test fun providerFailureDoesNotCommitOrSelectAnIncorrectDestination() {
        val source = Source(); val picker = state(source)
        picker.open("root"); source.denied = true; picker.enter(folder)
        assertEquals("root", picker.current?.id)
        assertNotNull(picker.error); assertFalse(picker.canSelect)
        source.denied = false; picker.retry()
        assertEquals("folder", picker.selectedId()); assertNull(picker.error)
    }
    @Test fun missingInitialFolderFallsBackToStorageOverview() {
        val picker = state(); picker.open("removed")
        assertTrue(picker.path.isEmpty()); assertEquals(2, picker.entries.size)
        assertNull(picker.selectedId()); assertFalse(picker.loading)
    }
    @Test fun deniedRootCannotBeEnteredWithoutAnAndroidGrant() {
        val source = object : Source() {
            override suspend fun roots() = listOf(root.copy(readable = false, writable = false, requiresAccess = true))
        }
        val picker = state(source); picker.open(); picker.enter(picker.entries.first())
        assertTrue(picker.path.isEmpty()); assertFalse(picker.canSelect)
    }
    @Test fun cancelClearsSelectionWithoutTouchingBrowserOrFiles() {
        val picker = state(); picker.open("folder"); assertEquals("folder", picker.selectedId())
        picker.close(); assertFalse(picker.showing); assertNull(picker.selectedId()); assertTrue(picker.path.isEmpty())
    }
    @Test fun unpluggedDestinationReturnsToUpdatedStorageOverview() {
        var mounted = true
        val source = object : Source() {
            override suspend fun roots() = if (mounted) super.roots() else listOf(root)
        }
        val picker = state(source); picker.open("usb"); assertEquals("usb", picker.selectedId())
        mounted = false; picker.storageChanged { it != "usb" }
        assertTrue(picker.path.isEmpty()); assertFalse(picker.canSelect)
        assertEquals(listOf("root"), picker.entries.map { it.id })
    }
    @Test fun newlyMountedStorageAppearsWithoutChangingCurrentFolder() {
        var mounted = false
        val source = object : Source() {
            override suspend fun roots() = if (mounted) super.roots() else listOf(root)
        }
        val picker = state(source); picker.open("folder")
        mounted = true; picker.storageChanged { true }
        assertEquals("folder", picker.selectedId())
        assertEquals(listOf("root", "usb"), picker.roots.map { it.id })
        picker.close(); picker.storageChanged { true }; assertFalse(picker.showing)
    }
    @Test fun cancelledProviderResultCannotOverwriteAReopenedPicker() {
        val gate = CompletableDeferred<Unit>()
        val source = object : Source() {
            override suspend fun children(id: String): List<FolderPlace> {
                if (id == "slow") withContext(NonCancellable) { gate.await() }
                return super.children(id)
            }
        }
        val picker = state(source); picker.open("root")
        picker.enter(FolderPlace("slow", "Slow", writable = true)); assertTrue(picker.loading)
        picker.close(); picker.open("usb"); assertEquals("usb", picker.selectedId())
        gate.complete(Unit)
        assertTrue(picker.showing); assertEquals("usb", picker.selectedId()); assertFalse(picker.loading)
    }
}
