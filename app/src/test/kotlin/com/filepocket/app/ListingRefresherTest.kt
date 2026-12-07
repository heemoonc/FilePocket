package com.filepocket.app

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class ListingRefresherTest {
    private suspend fun until(done: () -> Boolean) { withTimeout(5000) { while (!done()) yield() } }
    @Test fun burstRequestsCoalesceAndBusyChangesWaitUntilFinished() = runBlocking {
        var busy = true; var reads = 0; val applied = mutableListOf<Int>()
        val r = ListingRefresher(this, { busy }, { suspend { ++reads } }, { applied += it }, { throw it }, {}, 0)
        r.setActive(true); repeat(20) { r.request() }; yield()
        assertEquals(0, reads)
        busy = false; r.drain(); until { applied.size == 1 }
        assertEquals(listOf(1), applied); r.setActive(false)
    }
    @Test fun navigationDiscardsAnOlderFolderResult() = runBlocking {
        var folder = "old"; var reads = 0
        val first = CompletableDeferred<String>(); val applied = mutableListOf<String>()
        val r = ListingRefresher(this, { false }, {
            val current = folder
            suspend { if (++reads == 1) first.await() else current }
        }, { applied += it }, { throw it }, {}, 0)
        r.setActive(true); until { reads == 1 }
        folder = "new"; r.invalidate(); r.request(); first.complete("old")
        until { applied.isNotEmpty() }
        assertEquals(listOf("new"), applied); r.setActive(false)
    }
    @Test fun modificationDuringQueryIsNotLost() = runBlocking {
        var reads = 0; val first = CompletableDeferred<Int>(); val applied = mutableListOf<Int>()
        val r = ListingRefresher(this, { false }, { suspend { if (++reads == 1) first.await() else 2 } }, { applied += it }, { throw it }, {}, 0)
        r.setActive(true); until { reads == 1 }; repeat(10) { r.request() }; first.complete(1)
        until { applied.size == 2 }; assertEquals(listOf(1,2), applied); assertEquals(2, reads); r.setActive(false)
    }
    @Test fun writeStartingDuringQueryPreventsStaleCommitAndDrainsAfterward() = runBlocking {
        var busy = false; var reads = 0; val first = CompletableDeferred<Int>(); val applied = mutableListOf<Int>()
        val r = ListingRefresher(this, { busy }, { suspend { if (++reads == 1) first.await() else 2 } }, { applied += it }, { throw it }, {}, 0)
        r.setActive(true); until { reads == 1 }; r.invalidate(); busy = true; first.complete(1)
        yield(); yield(); assertTrue(applied.isEmpty())
        busy = false; r.drain(); until { applied.isNotEmpty() }; assertEquals(listOf(2), applied); r.setActive(false)
    }
    @Test fun backgroundStopsQueriesAndResumeRefreshesOnce() = runBlocking {
        var reads = 0; val applied = mutableListOf<Int>()
        val r = ListingRefresher(this, { false }, { suspend { ++reads } }, { applied += it }, { throw it }, {}, 0)
        r.request(); yield(); assertEquals(0, reads)
        r.setActive(true); until { applied.size == 1 }; r.setActive(false); repeat(10) { r.request() }; yield()
        assertEquals(1, reads); r.setActive(true); until { applied.size == 2 }; r.setActive(false)
    }
    @Test fun automaticFailureIsQuietAndManualFailureIsReported() = runBlocking {
        var reads = 0; var failures = 0; var refreshing = false
        val r = ListingRefresher<Int>(this, { false }, { suspend { ++reads; throw java.io.IOException("offline") } }, {}, { failures++ }, { refreshing = it }, 0)
        r.setActive(true); until { reads == 1 && !refreshing }; assertEquals(0, failures)
        r.request(true); until { failures == 1 }; assertFalse(refreshing); r.setActive(false)
    }
}
