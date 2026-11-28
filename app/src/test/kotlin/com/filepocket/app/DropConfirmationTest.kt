package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import okhttp3.HttpUrl.Companion.toHttpUrl

class DropConfirmationTest {
    private data class Request(val destination: String)
    @Test fun proposalDoesNotRunCopy() {
        val state = DropConfirmation<Request>()
        val request = Request("target-folder")
        state.propose(request)
        assertSame(request, state.pending)
    }
    @Test fun cancelRemovesRequestWithoutExecuting() {
        val state = DropConfirmation<Request>()
        val request = Request("target-folder")
        state.propose(request)
        state.dismiss(request)
        var copies = 0
        assertFalse(state.confirm(request, { true }) { copies++ })
        assertEquals(0, copies)
    }
    @Test fun confirmedRequestExecutesOnceWithCapturedDestination() {
        val state = DropConfirmation<Request>()
        val request = Request("target-folder")
        state.propose(request)
        val destinations = mutableListOf<String>()
        assertTrue(state.confirm(request, { true }) { destinations += it.destination })
        assertFalse(state.confirm(request, { true }) { destinations += it.destination })
        assertEquals(listOf("target-folder"), destinations)
        assertNull(state.pending)
    }
    @Test fun staleOrChangedDestinationCannotStartCopy() {
        val state = DropConfirmation<Request>()
        val request = Request("target-folder")
        state.propose(request)
        var copies = 0
        assertFalse(state.confirm(request, { false }) { copies++ })
        assertEquals(0, copies)
        assertSame(request, state.pending)
    }
    @Test fun oldDialogCannotConfirmOrCancelNewRequest() {
        val state = DropConfirmation<Request>()
        val old = Request("same-name")
        val current = Request("same-name")
        state.propose(old)
        state.propose(current)
        state.dismiss(old)
        assertSame(current, state.pending)
        var copies = 0
        assertFalse(state.confirm(old, { true }) { copies++ })
        assertEquals(0, copies)
        assertSame(current, state.pending)
    }
    @Test fun requestIsConsumedBeforeCopyCallbackRuns() {
        val state = DropConfirmation<Request>()
        val request = Request("target-folder")
        state.propose(request)
        state.confirm(request, { true }) {
            assertNull(state.pending)
            assertFalse(state.confirm(request, { true }) { fail("duplicate copy") })
        }
    }
    @Test fun destinationLabelDecodesNamesAndOmitsUrlSecrets() {
        assertEquals("dav.example:8443/docs/한글/", dropDavLocation(
            "https://user:password@dav.example:8443/docs/%ED%95%9C%EA%B8%80/?token=secret#fragment".toHttpUrl()))
        assertEquals("dav.example/", dropDavLocation("https://dav.example/".toHttpUrl()))
    }

}
