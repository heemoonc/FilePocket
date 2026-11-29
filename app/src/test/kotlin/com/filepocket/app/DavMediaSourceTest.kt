package com.filepocket.app

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class DavMediaSourceTest {
    private fun partial(start: Long, end: Long, total: Long, bytes: ByteArray, etag: String? = "\"one\"") = MockResponse()
        .setResponseCode(206).addHeader("Content-Range", "bytes $start-$end/$total")
        .apply { etag?.let { addHeader("ETag", it) } }.setBody(Buffer().write(bytes))
    private fun failIo(action: () -> Unit) { try { action(); fail("Expected rejection") } catch (_: IOException) {} }
    private fun server(action: (MockWebServer, DavClient) -> Unit) {
        val server = MockWebServer(); server.start()
        try { action(server, DavClient(server.url("/dav/"), "user", "secret", OkHttpClient.Builder().followRedirects(false).build())) }
        finally { server.shutdown() }
    }
    private fun item(server: MockWebServer, size: Long? = null) = DavItem(server.url("/dav/movie.wmv"), "movie.wmv", false, size, "\"one\"")
    @Test fun largeFileProbeReadsOneByteAndSendsAuthWithoutDownloadingFile() = server { server, client ->
        server.enqueue(partial(0, 0, 5L * 1024 * 1024 * 1024, byteArrayOf(42)))
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        assertEquals(5L * 1024 * 1024 * 1024, source.size)
        val request = server.takeRequest()
        assertEquals("bytes=0-0", request.getHeader("Range"))
        assertNotNull(request.getHeader("Authorization"))
        assertEquals("identity", request.getHeader("Accept-Encoding"))
        assertEquals("\"one\"", request.getHeader("If-Match"))
        assertEquals(1, server.requestCount)
    }
    @Test fun arbitrarySeekAboveTwoGiBUsesExactRangeAndEndOfFile() = server { server, client ->
        val size = 5L * 1024 * 1024 * 1024
        server.enqueue(partial(0, 0, size, byteArrayOf(0)))
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        server.takeRequest()
        val offset = size - 3
        server.enqueue(partial(offset, size - 1, size, byteArrayOf(7, 8, 9)))
        assertArrayEquals(byteArrayOf(7, 8, 9), source.read(offset, 16))
        assertEquals("bytes=$offset-${size - 1}", server.takeRequest().getHeader("Range"))
        assertTrue(source.read(size, 16).isEmpty())
        assertEquals(2, server.requestCount)
    }
    @Test fun serverIgnoringRangeDoesNotTriggerFullDownload() = server { server, client ->
        server.enqueue(MockResponse().setBody("ignored range"))
        failIo { client.prepareMedia(item(server), "video/x-ms-wmv") }
        assertEquals(1, server.requestCount)
    }
    @Test fun malformedRangeAndCompressedResponseAreRejected() = server { server, client ->
        listOf(
            partial(1, 1, 10, byteArrayOf(1)),
            partial(0, 0, 10, byteArrayOf(1)).setHeader("Content-Range", "bytes 0-0/*"),
            partial(0, 0, 10, byteArrayOf(1)).setHeader("Content-Encoding", "gzip"),
            partial(0, 0, 10, byteArrayOf(1, 2)),
            partial(0, 0, 10, byteArrayOf(1)).setHeader("Content-Range", "bytes 0-0/99999999999999999999999")
        ).forEach { response -> server.enqueue(response); failIo { client.prepareMedia(item(server), "video/x-ms-wmv") } }
    }
    @Test fun changedFileEtagOrTotalIsRejectedBeforeBytesAreReturned() = server { server, client ->
        server.enqueue(partial(0, 0, 10, byteArrayOf(0)))
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        server.enqueue(partial(4, 5, 10, byteArrayOf(4, 5), "\"two\""))
        failIo { source.read(4, 2) }
        server.enqueue(partial(4, 5, 11, byteArrayOf(4, 5)))
        failIo { source.read(4, 2) }
    }
    @Test fun redirectIsNotFollowedAndForeignOriginIsRejected() = server { server, client ->
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "https://other.example/steal"))
        failIo { client.prepareMedia(item(server), "video/x-ms-wmv") }
        failIo { client.prepareMedia(DavItem(okhttp3.HttpUrl.Builder().scheme("https").host("other.example").addPathSegment("movie.mp4").build(), "movie.mp4", false, null), "video/mp4") }
        assertEquals(1, server.requestCount)
    }
    @Test fun sequentialReadsReuseOneBoundedBlockAndSeekingFetchesNextBlock() = server { server, client ->
        val size = 3L * DavMediaSource.BLOCK_SIZE
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val parts = request.getHeader("Range")!!.removePrefix("bytes=").split('-').map { it.toLong() }
                val bytes = ByteArray((parts[1] - parts[0] + 1).toInt()) { ((parts[0] + it) % 127).toByte() }
                return partial(parts[0], parts[1], size, bytes)
            }
        }
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        val reader = DavMediaReader(source)
        val bytes = ByteArray(16)
        assertEquals(16, reader.read(0, 16, bytes))
        assertArrayEquals(ByteArray(16) { it.toByte() }, bytes)
        reader.read(16, 16, bytes)
        assertEquals(2, server.requestCount)
        reader.read(DavMediaSource.BLOCK_SIZE.toLong() + 3, 16, bytes)
        assertEquals(3, server.requestCount)
        assertArrayEquals(ByteArray(16) { ((DavMediaSource.BLOCK_SIZE.toLong() + 3 + it) % 127).toByte() }, bytes)
        assertEquals(0, reader.read(size, 16, bytes))
    }
    @Test fun failedSeekDoesNotPoisonPreviouslyCachedBlock() = server { server, client ->
        val size = 2L * DavMediaSource.BLOCK_SIZE
        server.enqueue(partial(0, 0, size, byteArrayOf(0)))
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        server.enqueue(partial(0, DavMediaSource.BLOCK_SIZE - 1L, size, ByteArray(DavMediaSource.BLOCK_SIZE) { 1 }))
        val reader = DavMediaReader(source); val bytes = ByteArray(1)
        reader.read(0, 1, bytes)
        server.enqueue(MockResponse().setResponseCode(503))
        failIo { reader.read(DavMediaSource.BLOCK_SIZE.toLong(), 1, bytes) }
        assertEquals(1, reader.read(0, 1, bytes)); assertEquals(1.toByte(), bytes[0])
        assertEquals(3, server.requestCount)
    }
    @Test fun unauthorizedAndPreconditionFailuresAreNotExposedAsMedia() = server { server, client ->
        listOf(401, 403, 412, 416).forEach { code ->
            server.enqueue(MockResponse().setResponseCode(code))
            failIo { client.prepareMedia(item(server), "video/x-ms-wmv") }
        }
    }
    @Test fun weakOrMissingEtagUsesProbeValidatorWhenAvailable() = server { server, client ->
        server.enqueue(partial(0, 0, 10, byteArrayOf(0), "\"probe\""))
        val source = client.prepareMedia(item(server).copy(etag = "W/\"old\""), "video/x-ms-wmv")
        assertNull(server.takeRequest().getHeader("If-Match"))
        server.enqueue(partial(3, 3, 10, byteArrayOf(3), "\"probe\""))
        source.read(3, 1)
        assertEquals("\"probe\"", server.takeRequest().getHeader("If-Match"))
    }
    @Test fun unsupportedOutOfBoundsReadsDoNotSendRequests() = server { server, client ->
        server.enqueue(partial(0, 0, 10, byteArrayOf(0)))
        val source = client.prepareMedia(item(server), "video/x-ms-wmv")
        listOf(-1L to 1, 0L to DavMediaSource.BLOCK_SIZE + 1).forEach { (offset, count) ->
            try { source.read(offset, count); fail() } catch (_: IllegalArgumentException) {} }
        assertEquals(1, server.requestCount)
    }
}
