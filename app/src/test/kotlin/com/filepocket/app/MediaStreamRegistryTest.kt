package com.filepocket.app

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class MediaStreamRegistryTest {
    private fun source() = DavMediaSource(OkHttpClient(), Request.Builder().url("https://example.org/private/movie.mp4").header("Authorization", "private").build(), "movie.mp4", "video/mp4", null)
    @Test fun tokensAreOpaqueAndUniqueAndUnknownTokensAreRejected() {
        val registry = MediaStreamRegistry(); val source = source()
        val token = registry.register(source)
        assertTrue(token.matches(Regex("[0-9a-f-]{36}")))
        assertNotEquals(token, registry.register(source))
        assertSame(source, registry.find(token))
        assertNull(registry.find("https://example.org/private/movie.mp4"))
        try { registry.acquire("missing"); fail() } catch (_: IOException) {}
    }
    @Test fun inactiveSessionsExpireButActiveDescriptorsRemainUsable() {
        var now = 0L; val registry = MediaStreamRegistry { now }
        val active = registry.register(source()); val inactive = registry.register(source())
        val lease = registry.acquire(active)
        now = MediaStreamRegistry.RETENTION
        assertNull(registry.find(inactive))
        assertNotNull(registry.find(active))
        lease.close()
        now += MediaStreamRegistry.RETENTION
        assertNull(registry.find(active))
    }
    @Test fun descriptorLimitIsReleasedExactlyOncePerLease() {
        val registry = MediaStreamRegistry(); val token = registry.register(source())
        val leases = List(MediaStreamRegistry.MAX_READERS) { registry.acquire(token) }
        try { registry.acquire(token); fail() } catch (_: IOException) {}
        leases[0].close(); leases[0].close()
        val replacement = registry.acquire(token)
        try { registry.acquire(token); fail("double-close must not release a different reader") } catch (_: IOException) {}
        replacement.close(); leases.drop(1).forEach { it.close() }
    }
    @Test fun sessionCapEvictsOnlyInactiveOldestEntry() {
        var now = 0L; val registry = MediaStreamRegistry { now }
        val oldest = registry.register(source()); val lease = registry.acquire(oldest)
        now++
        val inactive = registry.register(source())
        repeat(MediaStreamRegistry.MAX_SESSIONS - 2) { now++; registry.register(source()) }
        now++; registry.register(source())
        assertNotNull(registry.find(oldest))
        assertNull(registry.find(inactive))
        lease.close()
    }
    @Test fun launchFailureRevokesUnusedSessionWithoutBreakingOpenDescriptor() {
        val registry = MediaStreamRegistry()
        val token = registry.register(source()); registry.revoke(token)
        assertNull(registry.find(token))
        val active = registry.register(source()); val lease = registry.acquire(active)
        registry.revoke(active); assertNotNull(registry.find(active))
        lease.close(); registry.revoke(active); assertNull(registry.find(active))
    }
}
