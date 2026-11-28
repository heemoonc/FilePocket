package com.filepocket.app

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RemoteOpenCacheTest {
    @get:Rule val temp = TemporaryFolder()
    private fun cache(root: File = temp.root, now: () -> Long = System::currentTimeMillis) = RemoteOpenCache(root, now, maxFile = 8, maxTotal = 12)
    private fun failure(work: () -> Unit) {
        try { work(); fail("Expected failure") } catch (_: IOException) { }
    }
    @Test fun completeCopiesKeepNamesAndNeverOverwriteEarlierCopies() {
        val store = cache()
        val first = store.prepare("한글 #1%.pdf", 3, {}) { it.write(byteArrayOf(1, 2, 3)) }
        val second = store.prepare("한글 #1%.pdf", 2, {}) { it.write(byteArrayOf(4, 5)) }
        assertNotEquals(first, second); assertEquals("한글 #1%.pdf", first.name)
        assertArrayEquals(byteArrayOf(1, 2, 3), first.readBytes())
        assertArrayEquals(byteArrayOf(4, 5), second.readBytes())
    }
    @Test fun oversizedMetadataDoesNotStartDownload() {
        var started = false
        failure { cache().prepare("large.pdf", 9, {}) { started = true } }
        assertFalse(started); assertTrue(temp.root.listFiles().orEmpty().isEmpty())
    }
    @Test fun unreportedStreamSizeStillHasALimitAndCleansPartialCopy() {
        failure { cache().prepare("large.mp4", null, {}) { it.write(ByteArray(9)) } }
        assertTrue(temp.root.listFiles().orEmpty().isEmpty())
    }
    @Test fun cancellationCleansPartialCopy() {
        try {
            cache().prepare("cancel.pdf", null, {}) { it.write(byteArrayOf(1)); throw CancellationException() }
            fail()
        } catch (_: CancellationException) { }
        assertTrue(temp.root.listFiles().orEmpty().isEmpty())
    }
    @Test fun mismatchedMetadataAndNetworkFailureDoNotLeaveFiles() {
        failure { cache().prepare("wrong.pdf", 4, {}) { it.write(byteArrayOf(1)) } }
        failure { cache().prepare("failed.pdf", null, {}) { it.write(byteArrayOf(1)); throw IOException("network") } }
        assertTrue(temp.root.listFiles().orEmpty().isEmpty())
    }
    @Test fun quotaPreservesExistingCopiesAndBlocksUnknownSizeOverflow() {
        val store = cache()
        val existing = store.prepare("first.pdf", 8, {}) { it.write(ByteArray(8)) }
        failure { store.prepare("next.pdf", null, {}) { it.write(ByteArray(5)) } }
        assertTrue(existing.exists()); assertEquals(8, existing.length().toInt())
        assertEquals(1, temp.root.listFiles().orEmpty().size)
    }
    @Test fun expiredCopiesArePrunedAndFreshCopiesSurvive() {
        var now = 1_000_000_000L
        val store = cache(now = { now })
        val expired = store.prepare("old.pdf", 4, {}) { it.write(ByteArray(4)) }
        now += RemoteOpenCache.RETENTION + 1
        val fresh = store.prepare("fresh.pdf", 4, {}) { it.write(ByteArray(4)) }
        assertFalse(expired.exists()); assertTrue(fresh.exists())
    }
    @Test fun unsafeRemoteNamesNeverBecomePaths() {
        for (name in listOf("../escape.pdf", "a/b.pdf", "..", "a\\b", "x".repeat(241))) {
            failure { cache().prepare(name, null, {}) { fail("No download for unsafe name") } }
        }
        assertTrue(temp.root.listFiles().orEmpty().isEmpty())
    }
}
