package com.filepocket.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class ReleaseUpdatesTest {
    private fun release(code: String = "61") = JSONObject().put("tag_name", "v1.3.9")
        .put("draft", false).put("prerelease", false)
        .put("html_url", "${ReleaseUpdates.RELEASES_URL}/tag/v1.3.9")
        .put("assets", JSONArray().put(JSONObject()
            .put("name", "FilePocket-v1.3.9-build$code.apk").put("size", 7478740).put("state", "uploaded")
            .put("browser_download_url", "${ReleaseUpdates.RELEASES_URL}/download/v1.3.9/FilePocket-v1.3.9-build$code.apk")))
    private fun invalid(json: JSONObject) {
        try { ReleaseUpdates.parse(json.toString()); fail("Unverified metadata accepted") }
        catch (e: ReleaseCheckException) { assertEquals(ReleaseProblem.INVALID_RELEASE, e.problem) }
    }
    private suspend fun problem(server: MockWebServer): ReleaseProblem {
        try { ReleaseUpdates(endpoint = server.url("/latest").toString()).latest(); fail("Request succeeded") }
        catch (e: ReleaseCheckException) { return e.problem }
        error("unreachable")
    }

    @Test fun compareUsesBuildCodeForAllThreeStates() {
        val parsed = ReleaseUpdates.parse(release().toString())
        assertEquals(ReleaseComparison.NEWER_AVAILABLE, parsed.compare(9))
        assertEquals(ReleaseComparison.UP_TO_DATE, parsed.compare(61))
        assertEquals(ReleaseComparison.AHEAD_OF_PUBLIC, parsed.compare(63))
        assertEquals(2147483648L, ReleaseUpdates.parse(release("2147483648").toString()).versionCode)
    }
    @Test fun rejectUnpublishedAndPreviewReleases() {
        invalid(release().put("draft", true))
        invalid(release().put("prerelease", true))
    }
    @Test fun requireMatchingVersionAndExactlyOneUploadedApk() {
        invalid(release().put("tag_name", "v1.3.10").put("html_url", "${ReleaseUpdates.RELEASES_URL}/tag/v1.3.10"))
        invalid(release().put("assets", JSONArray()))
        val duplicate = release(); duplicate.getJSONArray("assets").put(duplicate.getJSONArray("assets").getJSONObject(0))
        invalid(duplicate)
        for (code in listOf("0", "9223372036854775808")) invalid(release(code))
        for (field in listOf("state", "size")) {
            val bad = release(); bad.getJSONArray("assets").getJSONObject(0).put(field, if (field == "state") "new" else 0)
            invalid(bad)
        }
    }
    @Test fun rejectForeignAndManipulatedReleaseLinks() {
        for (url in listOf("https://example.com/file.apk", "http://github.com/heemoonc/FilePocket/file.apk",
            "${ReleaseUpdates.RELEASES_URL}/download/v1.3.9/FilePocket-v1.3.9-build61.apk?other=true")) {
            val bad = release(); bad.getJSONArray("assets").getJSONObject(0).put("browser_download_url", url); invalid(bad)
        }
        invalid(release().put("html_url", "https://github.com/other/other/releases/tag/v1.3.9"))
    }
    @Test fun publicApiRequestHasNoCredentialsAndReadsBoundedJson() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody(release().toString()))
            val result = ReleaseUpdates(endpoint = server.url("/latest").toString()).latest()!!
            assertEquals(61, result.versionCode.toInt())
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertNull(request.getHeader("Authorization")); assertNull(request.getHeader("Cookie"))
            assertEquals("application/vnd.github+json", request.getHeader("Accept"))
            assertEquals("no-cache", request.getHeader("Cache-Control"))
            assertEquals(1, server.requestCount)
        }
    }
    @Test fun noPublicReleaseHasItsOwnState() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(404))
            assertNull(ReleaseUpdates(endpoint = server.url("/latest").toString()).latest())
        }
    }
    @Test fun failuresAreNotReportedAsUpToDate() = runBlocking {
        MockWebServer().use { server ->
            for (status in listOf(403, 429, 500)) {
                server.enqueue(MockResponse().setResponseCode(status))
                assertEquals(if (status == 500) ReleaseProblem.NETWORK else ReleaseProblem.RATE_LIMIT, problem(server))
            }
            server.enqueue(MockResponse().setBody("broken JSON"))
            assertEquals(ReleaseProblem.INVALID_RELEASE, problem(server))
        }
    }
    @Test fun oversizedChunkedMetadataIsRejected() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setChunkedBody(" ".repeat(1024 * 1024 + 1), 4096))
            assertEquals(ReleaseProblem.INVALID_RELEASE, problem(server))
        }
    }
    @Test fun redirectsAreNotFollowed() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", server.url("/other")))
            assertEquals(ReleaseProblem.NETWORK, problem(server))
            assertEquals(1, server.requestCount)
        }
    }
    @Test fun closingCheckCancelsPendingNetworkCall() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
            val job = launch(Dispatchers.Default) { ReleaseUpdates(endpoint = server.url("/latest").toString()).latest() }
            assertNotNull(server.takeRequest(5, TimeUnit.SECONDS))
            job.cancelAndJoin()
            assertTrue(job.isCancelled)
        }
    }
}
