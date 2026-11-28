package com.filepocket.app

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class DavClientTest {
    @org.junit.Before fun useKoreanMessages() { AppText.language = AppLanguage.Korean }
    @org.junit.After fun restoreDefaultLanguage() { AppText.language = AppLanguage.English }

    private val base get() = DavAddress.root("https://files.example/dav/")
    private fun response(href: String, properties: String, status: String = "200 OK") = """<d:response><d:href>$href</d:href><d:propstat><d:prop>$properties</d:prop><d:status>HTTP/1.1 $status</d:status></d:propstat></d:response>"""
    private fun listing(vararg children: String) = """<?xml version="1.0"?><d:multistatus xmlns:d="DAV:">${response("/dav/", "<d:resourcetype><d:collection/></d:resourcetype>")}${children.joinToString("")}</d:multistatus>"""
    private fun parse(xml: String) = DavListing.parse(base, xml.byteInputStream())

    @Test fun rejectsInsecureOrCredentialBearingAddresses() {
        listOf("http://files.example/dav", "https://user:secret@files.example/dav", "https://files.example/dav?key=secret", "https://files.example/dav#file").forEach { raw ->
            try { DavAddress.root(raw); fail("Expected rejection") } catch (_: IOException) { }
        }
        assertEquals("/dav/", DavAddress.root(" https://files.example/dav ").encodedPath)
    }
    @Test fun filtersForeignOriginsAndNonDirectPaths() {
        assertNull(DavAddress.child(base, "https://other.example/file"))
        assertNull(DavAddress.child(base, "http://files.example/dav/file"))
        assertNull(DavAddress.child(base, "/dav/%2e%2e%2fsecret"))
        assertFalse(DavAddress.within(base, DavAddress.root("https://files.example/dav-other/")))
        assertFalse(DavAddress.directChild(base, base.resolve("sub/deeper.txt")!!))
        assertTrue(DavAddress.directChild(base, base.resolve("hello%20world.txt")!!))
    }
    @Test fun parsesNamesSizesAndCanonicalCollectionPaths() {
        val items = parse(listing(
            response("/dav/a%20file.txt", "<d:displayname>한글 &amp; 문서</d:displayname><d:getcontentlength>24</d:getcontentlength><d:getetag>&quot;version1&quot;</d:getetag>"),
            response("/dav/folder", "<d:resourcetype><d:collection/></d:resourcetype>"),
            response("https://other.example/steal", "<d:displayname>foreign</d:displayname>"),
            response("/dav/sub/deeper.txt", "<d:displayname>deep</d:displayname>"),
        ))
        assertEquals(2, items.size)
        assertTrue(items.first().directory)
        assertEquals("/dav/folder/", items.first().url.encodedPath)
        assertEquals("한글 & 문서", items.last().name)
        assertEquals(24L, items.last().size)
        assertEquals("\"version1\"", items.last().etag)
    }
    @Test fun ignoresFailedPropertyBlocks() {
        val items = parse(listing(response("/dav/forbidden.txt", "<d:getcontentlength>123</d:getcontentlength>", "403 Forbidden")))
        assertTrue(items.isEmpty())
    }
    @Test fun refusesNonCollectionResponses() {
        listOf("<html>not DAV</html>", "<d:multistatus xmlns:d=\"DAV:\"></d:multistatus>").forEach { xml ->
            try { parse(xml); fail("Expected rejection") } catch (_: Exception) { }
        }
    }
    @Test fun rejectsDoctypeBeforeUsingEntities() {
        try { parse("<!DOCTYPE d:multistatus [<!ENTITY x SYSTEM 'file:///etc/passwd'>]>" + listing()); fail("Expected rejection") }
        catch (e: IOException) { assertTrue(e.message!!.contains("엔터티")) }
    }
    private fun <T> withServer(block: (MockWebServer, DavClient) -> T): T {
        val certificate = HeldCertificate.Builder().commonName("localhost").addSubjectAlternativeName("localhost").build()
        val serverTls = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        val clientTls = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
        val http = OkHttpClient.Builder().sslSocketFactory(clientTls.sslSocketFactory(), clientTls.trustManager).followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        return MockWebServer().use { server ->
            server.useHttps(serverTls.sslSocketFactory(), false); server.start()
            block(server, DavClient(server.url("/dav/"), "tester", "test-secret", http))
        }
    }
    @Test fun propfindUsesDepthAndBasicAuth() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing()))
        assertTrue(client.list(client.root).isEmpty())
        val request = server.takeRequest()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.getHeader("Depth"))
        assertNotNull(request.getHeader("Authorization"))
    }
    @Test fun reportsAuthenticationAndDoesNotFollowRedirects() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(401))
        try { client.list(client.root); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("인증")); assertFalse(e.message!!.contains("test-secret")) }
        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", server.url("/different/")))
        try { client.list(client.root); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("다른 주소")) }
        assertEquals(2, server.requestCount)
    }
    @Test fun uploadIsConditionalAndDoesNotDeleteSource() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing()))
        server.enqueue(MockResponse().setResponseCode(201))
        val bytes = "한글 파일 content".toByteArray()
        client.upload(client.root, "파일.txt", bytes.size.toLong(), { ByteArrayInputStream(bytes) })
        assertEquals("PROPFIND", server.takeRequest().method)
        val request = server.takeRequest()
        assertEquals("PUT", request.method)
        assertEquals("*", request.getHeader("If-None-Match"))
        assertArrayEquals(bytes, request.body.readByteArray())
        assertEquals(2, server.requestCount)
    }
    @Test fun conflictDoesNotRetryWrite() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing()))
        server.enqueue(MockResponse().setResponseCode(412))
        try { client.upload(client.root, "same.txt", 1, { ByteArrayInputStream(byteArrayOf(1)) }); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("같은 이름")) }
        assertEquals(2, server.requestCount)
    }
    @Test fun downloadPreservesBytesAndUsesEtag() = withServer { server, client ->
        server.enqueue(MockResponse().setBody("test content"))
        val output = ByteArrayOutputStream()
        val item = DavItem(client.root.resolve("file.txt")!!, "file.txt", false, 12, "\"version1\"")
        assertEquals(12L, client.download(item, output))
        assertEquals("test content", output.toString("UTF-8"))
        assertEquals("\"version1\"", server.takeRequest().getHeader("If-Match"))
    }
    @Test fun rejectsRequestsOutsideSessionRoot() = withServer { server, client ->
        try { client.list(server.url("/other/")); fail() } catch (_: IOException) { }
        assertEquals(0, server.requestCount)
    }
    @Test fun folderCreationEncodesNamesAndUsesMkcol() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing()))
        server.enqueue(MockResponse().setResponseCode(201))
        client.createFolder(client.root, "new folder")
        assertEquals("PROPFIND", server.takeRequest().method)
        val request = server.takeRequest()
        assertEquals("MKCOL", request.method)
        assertEquals("/dav/new%20folder/", request.path)
    }
    @Test fun productionClientRejectsUntrustedCertificates() = withServer { server, _ ->
        val client = DavClient(server.url("/dav/"), "", "")
        try { client.list(client.root); fail("Expected certificate rejection") }
        catch (_: javax.net.ssl.SSLException) { }
    }

    @Test fun existingHrefBlocksPutEvenWithDifferentDisplayName() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing(response("/dav/same.txt", "<d:displayname>Friendly label</d:displayname><d:getcontentlength>34</d:getcontentlength>"))))
        server.enqueue(MockResponse().setResponseCode(201)) // A noncompliant server would accept PUT.
        var opened = false
        try { client.upload(client.root, "same.txt", 110, { opened = true; ByteArrayInputStream(ByteArray(110)) }); fail() }
        catch (e: DavNameConflictException) { assertTrue(e.message!!.contains("덮어쓰지 않았습니다")) }
        assertFalse(opened)
        assertEquals(1, server.requestCount)
        assertEquals("PROPFIND", server.takeRequest().method)
    }
    @Test fun existingCollectionAlsoBlocksFileWriteIgnoringCase() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing(response("/dav/SAME.TXT/", "<d:resourcetype><d:collection/></d:resourcetype>"))))
        try { client.upload(client.root, "same.txt", 1, { ByteArrayInputStream(byteArrayOf(1)) }); fail() }
        catch (_: DavNameConflictException) { }
        assertEquals(1, server.requestCount)
    }
    @Test fun failedListingNeverFallsThroughToPut() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(403))
        var opened = false
        try { client.upload(client.root, "new.txt", 1, { opened = true; ByteArrayInputStream(byteArrayOf(1)) }); fail() }
        catch (e: IOException) { assertTrue(e.message!!.contains("권한")) }
        assertFalse(opened)
        assertEquals(1, server.requestCount)
    }
    @Test fun cancellationAfterPreflightDoesNotStartPut() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing()))
        var opened = false
        try {
            client.upload(client.root, "new.txt", 1, { opened = true; ByteArrayInputStream(byteArrayOf(1)) }) {
                throw kotlinx.coroutines.CancellationException("cancel between requests")
            }
            fail()
        } catch (_: kotlinx.coroutines.CancellationException) { }
        assertFalse(opened)
        assertEquals(1, server.requestCount)
    }
    @Test fun existingNamePreventsMkcol() = withServer { server, client ->
        server.enqueue(MockResponse().setResponseCode(207).setBody(listing(response("/dav/existing/", "<d:resourcetype><d:collection/></d:resourcetype>"))))
        try { client.createFolder(client.root, "existing"); fail() }
        catch (_: DavNameConflictException) { }
        assertEquals(1, server.requestCount)
    }


    @Test fun textViewerUsesBoundedAuthenticatedGetAndEtag() = withServer { server, client ->
        server.enqueue(MockResponse().setBody("# 한글 문서"))
        val item = DavItem(server.url("/dav/note.md"), "note.md", false, null, "\"v1\"")
        assertEquals("# 한글 문서", TextDocument.decode(client.readText(item)).text)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertNotNull(request.getHeader("Authorization"))
        assertEquals("\"v1\"", request.getHeader("If-Match"))
    }
    @Test fun textViewerRejectsOversizedMetadataBeforeRequest() = withServer { server, client ->
        val item = DavItem(server.url("/dav/huge.txt"), "huge.txt", false, TextDocument.MAX_BYTES + 1L)
        try { client.readText(item); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("2 MiB")) }
        assertEquals(0, server.requestCount)
    }

    @Test fun zipViewerDownloadsWithAuthAndStrongEtag() = withServer { server, client ->
        server.enqueue(MockResponse().setBody("zip payload"))
        val item = DavItem(server.url("/dav/archive.zip"), "archive.zip", false, 11L, "\"v1\"")
        val output = ByteArrayOutputStream()
        client.downloadZip(item, output) {}
        assertEquals("zip payload", output.toString("UTF-8"))
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertNotNull(request.getHeader("Authorization"))
        assertEquals("\"v1\"", request.getHeader("If-Match"))
    }
    @Test fun zipViewerRejectsOversizedMetadataBeforeNetwork() = withServer { server, client ->
        val item = DavItem(server.url("/dav/huge.zip"), "huge.zip", false, ZipArchive.MAX_ARCHIVE + 1)
        try { client.downloadZip(item, ByteArrayOutputStream()) {}; fail() }
        catch (e: IOException) { assertTrue(e.message!!.contains("256 MiB")) }
        assertEquals(0, server.requestCount)
    }

    @Test fun externalOpenCopyUsesAuthenticatedDownloadAndEtag() = withServer { server, client ->
        val cache = java.nio.file.Files.createTempDirectory("remote-open-test").toFile()
        try {
            server.enqueue(MockResponse().setBody("PDF"))
            val item = DavItem(server.url("/dav/report.pdf"), "보고서 #1%.pdf", false, 3L, "\"v1\"")
            val copy = RemoteOpenCache(cache).prepare(item.name, item.size, {}) { client.download(item, it) }
            assertEquals("PDF", copy.readText())
            assertEquals(item.name, copy.name)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertNotNull(request.getHeader("Authorization"))
            assertEquals("\"v1\"", request.getHeader("If-Match"))
        } finally { cache.deleteRecursively() }
    }
    @Test fun externalOpenMetadataMismatchRemovesDownloadedCopy() = withServer { server, client ->
        val cache = java.nio.file.Files.createTempDirectory("remote-open-test").toFile()
        try {
            server.enqueue(MockResponse().setBody("PDF"))
            val item = DavItem(server.url("/dav/report.pdf"), "report.pdf", false, 5L)
            try { RemoteOpenCache(cache).prepare(item.name, item.size, {}) { client.download(item, it) }; fail() }
            catch (_: IOException) { }
            assertTrue(cache.listFiles().orEmpty().isEmpty())
        } finally { cache.deleteRecursively() }
    }
}
