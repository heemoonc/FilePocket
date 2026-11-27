package com.filepocket.app

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class DavConnectFlowTest {
    @Test fun testOnlyVerifiesEvenWhenSaveAndOpenAreProvided() = runBlocking {
        val events = mutableListOf<String>()
        val result = runDavConnectFlow(DavConnectIntent.Test, { events += "verify"; 2 },
            { events += "save" }, { events += "open" })
        assertEquals(2, result)
        assertEquals(listOf("verify"), events)
    }

    @Test fun connectVerifiesThenSavesThenOpensSameResult() = runBlocking {
        val events = mutableListOf<String>()
        runDavConnectFlow(DavConnectIntent.Connect, { events += "verify"; 7 },
            { assertEquals(7, it); events += "save" }, { assertEquals(7, it); events += "open" })
        assertEquals(listOf("verify", "save", "open"), events)
    }

    @Test fun verificationFailureCannotSaveOrOpen() = runBlocking {
        val events = mutableListOf<String>()
        try {
            runDavConnectFlow<Int>(DavConnectIntent.Connect, { throw IOException("offline") },
                { events += "save" }, { events += "open" })
            fail("Expected verification failure")
        } catch (_: IOException) {}
        assertTrue(events.isEmpty())
    }

    @Test fun saveFailureCannotOpen() = runBlocking {
        var opened = false
        try {
            runDavConnectFlow(DavConnectIntent.Connect, { 1 }, { throw IOException("storage") }, { opened = true })
            fail("Expected save failure")
        } catch (_: IOException) {}
        assertFalse(opened)
    }

    @Test fun cancellationAfterVerificationCannotSaveOrOpen() = runBlocking {
        val events = mutableListOf<String>()
        val attempt = launch {
            runDavConnectFlow(DavConnectIntent.Connect,
                { currentCoroutineContext().cancel(); 1 },
                { events += "save" }, { events += "open" })
        }
        attempt.join()
        assertTrue(attempt.isCancelled)
        assertTrue(events.isEmpty())
    }

    @Test fun cancellationAfterSaveCannotOpen() = runBlocking {
        var opened = false
        val attempt = launch {
            runDavConnectFlow(DavConnectIntent.Connect, { 1 },
                { currentCoroutineContext().cancel() }, { opened = true })
        }
        attempt.join()
        assertTrue(attempt.isCancelled)
        assertFalse(opened)
    }

    @Test fun unsavedConnectionCanOpenWithoutSaveCallback() = runBlocking {
        var opened = false
        runDavConnectFlow(DavConnectIntent.Connect, { 1 }, open = { opened = true })
        assertTrue(opened)
    }
}
