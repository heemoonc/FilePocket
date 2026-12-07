package com.filepocket.app

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal enum class ReleaseComparison { NEWER_AVAILABLE, UP_TO_DATE, AHEAD_OF_PUBLIC }
internal enum class ReleaseProblem { NETWORK, RATE_LIMIT, INVALID_RELEASE }
internal class ReleaseCheckException(val problem: ReleaseProblem) : IOException(problem.name)

internal data class PublicRelease(val versionName: String, val versionCode: Long, val pageUrl: String, val downloadUrl: String) {
    fun compare(installedCode: Long): ReleaseComparison = when {
        versionCode > installedCode -> ReleaseComparison.NEWER_AVAILABLE
        versionCode == installedCode -> ReleaseComparison.UP_TO_DATE
        else -> ReleaseComparison.AHEAD_OF_PUBLIC
    }
}

internal sealed interface ReleaseCheckState {
    data object Idle : ReleaseCheckState
    data object Checking : ReleaseCheckState
    data class Checked(val release: PublicRelease?) : ReleaseCheckState
    data class Failed(val problem: ReleaseProblem) : ReleaseCheckState
}

/** Public release metadata only. No login, automatic polling, download or install. */
internal class ReleaseUpdates(
    private val client: OkHttpClient = defaultClient,
    private val endpoint: String = API_URL,
) {
    suspend fun latest(): PublicRelease? = suspendCancellableCoroutine { continuation ->
        val request = Request.Builder().url(endpoint)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "FilePocket-Android")
            .header("Cache-Control", "no-cache").build()
        val call = client.newCall(request)
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWithException(ReleaseCheckException(ReleaseProblem.NETWORK))
            }
            override fun onResponse(call: Call, response: Response) {
                try {
                    val release = response.use {
                        when (it.code) {
                            404 -> null
                            403, 429 -> throw ReleaseCheckException(ReleaseProblem.RATE_LIMIT)
                            200 -> {
                                val body = it.body ?: throw ReleaseCheckException(ReleaseProblem.INVALID_RELEASE)
                                if (body.contentLength() > MAX_BYTES) throw ReleaseCheckException(ReleaseProblem.INVALID_RELEASE)
                                val source = body.source()
                                val buffer = okio.Buffer()
                                while (buffer.size <= MAX_BYTES) {
                                    if (source.read(buffer, minOf(8192L, MAX_BYTES + 1 - buffer.size)) == -1L) break
                                }
                                if (buffer.size > MAX_BYTES) throw ReleaseCheckException(ReleaseProblem.INVALID_RELEASE)
                                parse(buffer.readUtf8())
                            }
                            else -> throw ReleaseCheckException(ReleaseProblem.NETWORK)
                        }
                    }
                    continuation.resume(release)
                } catch (e: ReleaseCheckException) { continuation.resumeWithException(e) }
                catch (_: IOException) { continuation.resumeWithException(ReleaseCheckException(ReleaseProblem.NETWORK)) }
                catch (_: Exception) { continuation.resumeWithException(ReleaseCheckException(ReleaseProblem.INVALID_RELEASE)) }
            }
        })
    }

    companion object {
        const val RELEASES_URL = "https://github.com/heemoonc/FilePocket/releases"
        const val API_URL = "https://api.github.com/repos/heemoonc/FilePocket/releases/latest"
        private const val MAX_BYTES = 1024L * 1024
        private val defaultClient = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build()
        private val versionPattern = Regex("v([0-9]+\\.[0-9]+\\.[0-9]+)")
        private val assetPattern = Regex("FilePocket-v([0-9]+\\.[0-9]+\\.[0-9]+)-build([0-9]+)\\.apk")

        fun parse(body: String): PublicRelease {
            try {
                val json = JSONObject(body)
                require(!json.getBoolean("draft") && !json.getBoolean("prerelease"))
                val tag = json.getString("tag_name")
                val versionName = versionPattern.matchEntire(tag)?.groupValues?.get(1) ?: error("tag")
                val pageUrl = "$RELEASES_URL/tag/$tag"
                require(json.getString("html_url") == pageUrl)
                val assets = json.getJSONArray("assets")
                val candidates = (0 until assets.length()).map { assets.getJSONObject(it) }.mapNotNull { asset ->
                    val name = asset.getString("name")
                    val match = assetPattern.matchEntire(name) ?: return@mapNotNull null
                    if (match.groupValues[1] != versionName) return@mapNotNull null
                    val code = match.groupValues[2].toLongOrNull()?.takeIf { it > 0 } ?: error("build")
                    val url = "$RELEASES_URL/download/$tag/$name"
                    require(asset.getString("browser_download_url") == url)
                    require(asset.getString("state") == "uploaded" && asset.getLong("size") > 0)
                    PublicRelease(versionName, code, pageUrl, url)
                }
                return candidates.single()
            } catch (_: Exception) { throw ReleaseCheckException(ReleaseProblem.INVALID_RELEASE) }
        }
    }
}
