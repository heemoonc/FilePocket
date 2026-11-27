package com.filepocket.app

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.net.SocketException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DavTaskTest {
    @Test fun cancellationWinsWhenClosingTransportThrows() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val failure = CompletableDeferred<Throwable>()
        val release = CountDownLatch(1)
        val task = launch {
            try {
                runDavTask {
                    withContext(Dispatchers.IO) {
                        started.complete(Unit)
                        check(release.await(5, TimeUnit.SECONDS))
                        throw SocketException("Socket closed")
                    }
                }
            } catch (e: Throwable) { failure.complete(e) }
        }
        try { withTimeout(5000) { started.await() }; task.cancel() }
        finally { release.countDown() }
        withTimeout(5000) { task.join() }
        assertTrue(withTimeout(5000) { failure.await() } is CancellationException)
    }
    @Test fun ordinaryTransportFailureIsPreserved() = runBlocking {
        val expected = SocketException("Connection lost")
        try { runDavTask<Unit> { throw expected }; fail("Expected failure") }
        catch (e: SocketException) { assertSame(expected, e) }
    }
}
