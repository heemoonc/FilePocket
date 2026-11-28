package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class TransferQueueTest {
    @Test fun bothPanesSeeTheSameCapturedSnapshot() {
        val first = TransferQueue<String, String>()
        val second = first
        val sources = mutableListOf("one", "two")
        assertTrue(first.capture(sources, "/source", false))
        sources.clear()
        assertEquals(listOf("one", "two"), second.pending!!.items)
        assertEquals("/source", second.pending!!.parent)
        assertFalse(second.pending!!.moving)
    }
    @Test fun moveIntentSurvivesSwitchingDestination() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), "/source", true)
        assertTrue(queue.claim()!!.moving)
    }
    @Test fun onlyOnePaneCanClaimAnOperation() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), null, false)
        assertNotNull(queue.claim())
        assertNull(queue.claim())
        assertTrue(queue.running)
    }
    @Test fun runningBatchCannotBeReplacedOrCancelled() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), null, false)
        val batch = queue.claim()!!
        assertFalse(queue.capture(listOf("two"), null, true))
        queue.clear()
        assertSame(batch, queue.pending)
        queue.finish(batch)
        assertNull(queue.pending)
        assertFalse(queue.running)
    }
    @Test fun staleCompletionCannotClearNewerCapture() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), null, false)
        val old = queue.claim()!!
        queue.finish(old)
        queue.capture(listOf("two"), null, true)
        queue.finish(old)
        assertEquals(listOf("two"), queue.pending!!.items)
    }
    @Test fun cancelFromEitherPaneClearsTheSharedBatch() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), null, false)
        queue.clear()
        assertNull(queue.pending)
        assertNull(queue.claim())
    }
    @Test fun emptyCaptureCannotEraseAnExistingBatch() {
        val queue = TransferQueue<String, String>()
        queue.capture(listOf("one"), null, false)
        assertFalse(queue.capture(emptyList(), null, false))
        assertEquals(listOf("one"), queue.pending!!.items)
    }
}
