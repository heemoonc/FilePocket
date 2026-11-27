package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class FolderRefreshQueueTest {
    private val source = LocalFolderId("provider", "source")
    private val destination = LocalFolderId("provider", "destination")
    @Test fun sameDestinationInAnotherPaneRequestsOneRefresh() {
        val queue = FolderRefreshQueue()
        queue.add(setOf(destination))
        assertTrue(queue.takeIfReady(listOf(destination), busy = false))
        assertFalse(queue.takeIfReady(listOf(destination), busy = false))
    }
    @Test fun busyPaneRetainsAndCoalescesAllAffectedLocations() {
        val queue = FolderRefreshQueue()
        queue.add(setOf(source))
        assertFalse(queue.takeIfReady(listOf(destination), busy = true))
        queue.add(setOf(destination))
        queue.add(setOf(destination))
        assertTrue(queue.takeIfReady(listOf(destination), busy = false))
        assertFalse(queue.takeIfReady(listOf(destination), busy = false))
    }
    @Test fun navigationDuringOperationUsesCurrentFolderWhenItFinishes() {
        val queue = FolderRefreshQueue()
        queue.add(setOf(source))
        assertFalse(queue.takeIfReady(listOf(source), busy = true))
        assertFalse(queue.takeIfReady(listOf(destination), busy = false))
        assertFalse(queue.takeIfReady(listOf(source), busy = false))
    }
    @Test fun changedAncestorRefreshesOpenChildButDifferentProviderDoesNot() {
        val queue = FolderRefreshQueue()
        queue.add(setOf(LocalFolderId("other-provider", "source")))
        assertFalse(queue.takeIfReady(listOf(source, destination), busy = false))
        queue.add(setOf(source))
        assertTrue(queue.takeIfReady(listOf(source, destination), busy = false))
    }
}
