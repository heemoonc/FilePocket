package com.filepocket.app

import okhttp3.Call
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

internal class DavNameConflictException(name: String) : IOException(appText("같은 이름이 이미 있습니다. 파일을 덮어쓰지 않았습니다: {0}", name))

internal data class DavItem(val url: HttpUrl, val name: String, val directory: Boolean, val size: Long?, val etag: String? = null)

internal object DavAddress {
    fun root(raw: String): HttpUrl {
        val url = raw.trim().toHttpUrlOrNull() ?: throw IOException(appText("올바른 HTTPS 주소를 입력해 주세요."))
        if (url.scheme != "https" || url.username.isNotEmpty() || url.password.isNotEmpty() || url.query != null || url.fragment != null) {
            throw IOException(appText("HTTPS 주소를 입력하고 사용자 이름과 비밀번호는 별도 칸에 입력해 주세요. 주소의 쿼리와 #은 지원하지 않습니다."))
        }
        return collection(url)
    }
    fun collection(url: HttpUrl): HttpUrl = if (url.encodedPath.endsWith('/')) url else url.newBuilder().addPathSegment("").build()
    fun child(base: HttpUrl, href: String): HttpUrl? {
        val url = base.resolve(href) ?: return null
        if (url.scheme != base.scheme || url.host != base.host || url.port != base.port || url.username.isNotEmpty() || url.password.isNotEmpty() || url.query != null || url.fragment != null) return null
        if (url.pathSegments.any { segment -> segment == "." || segment == ".." || segment.any { it == '/' || it == '\\' || it.isISOControl() } }) return null
        return url
    }
    fun within(root: HttpUrl, url: HttpUrl): Boolean = child(root, url.toString()) != null &&
        (url.encodedPath.trimEnd('/') == root.encodedPath.trimEnd('/') || url.encodedPath.startsWith(collection(root).encodedPath))
    fun directChild(folder: HttpUrl, url: HttpUrl): Boolean {
        if (child(folder, url.toString()) == null) return false
        val prefix = collection(folder).encodedPath
        if (!url.encodedPath.startsWith(prefix)) return false
        val rest = url.encodedPath.removePrefix(prefix).trimEnd('/')
        return rest.isNotEmpty() && !rest.contains('/')
    }
}

/** A single in-memory HTTPS session. Redirects and automatic write retries are disabled. */
internal class DavClient(
    override val root: HttpUrl,
    username: String,
    password: String,
    private val http: OkHttpClient = defaultHttp(),
) : NetworkClient {
    private val authorization = if (username.isEmpty()) null else {
        require(':' !in username && username.none { it.isISOControl() }) { appText("사용자 이름에 콜론이나 제어 문자를 사용할 수 없습니다.") }
        Credentials.basic(username, password, Charsets.UTF_8)
    }
    private val active = AtomicReference<Call?>(null)
    override fun cancel() { active.get()?.cancel() }
    private fun builder(url: HttpUrl): Request.Builder {
        if (!DavAddress.within(root, url)) throw IOException(appText("연결한 WebDAV 폴더 밖의 주소는 사용할 수 없습니다."))
        return Request.Builder().url(url).apply { authorization?.let { header("Authorization", it) } }
    }
    private fun <T> execute(request: Request, block: (Response) -> T): T {
        val call = http.newCall(request)
        if (!active.compareAndSet(null, call)) throw IOException(appText("다른 서버 작업이 진행 중입니다."))
        try { return call.execute().use(block) } finally { active.compareAndSet(call, null) }
    }
    private fun failure(code: Int): Nothing = throw IOException(when (code) {
        401 -> appText("인증에 실패했습니다. 사용자 이름과 비밀번호를 확인해 주세요.")
        403 -> appText("이 작업을 할 권한이 없습니다.")
        404 -> appText("서버에서 파일 또는 폴더를 찾지 못했습니다.")
        405, 501 -> appText("서버가 이 작업을 지원하지 않습니다.")
        409 -> appText("대상 경로나 이름을 확인해 주세요.")
        412 -> appText("같은 이름이 이미 있거나 원격 파일이 변경되었습니다. 새로고침해 주세요.")
        423 -> appText("서버에서 파일을 잠갔습니다.")
        507 -> appText("서버의 저장 공간이 부족합니다.")
        in 300..399 -> appText("서버가 다른 주소를 요청했습니다. 최종 HTTPS 주소를 직접 입력해 주세요.")
        else -> appText("서버 요청에 실패했습니다 (HTTP {0}).", code)
    })
    override fun list(folder: HttpUrl): List<DavItem> {
        val url = DavAddress.collection(folder)
        val xml = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/><d:getcontentlength/><d:getetag/></d:prop></d:propfind>"""
        val request = builder(url).header("Depth", "1").method("PROPFIND", xml.toRequestBody(XML)).build()
        return execute(request) { response ->
            if (response.code != 207) failure(response.code)
            val body = response.body ?: throw IOException(appText("서버 응답이 비어 있습니다."))
            DavListing.parse(url, body.byteStream())
        }
    }
    override fun prepareMedia(item: DavItem, mime: String): DavMediaSource {
        if (item.directory) throw IOException(appText("폴더는 재생할 수 없습니다."))
        val source = DavMediaSource(http, builder(item.url).get().build(), item.name, mime, item.etag)
        execute(source.request(0, 0)) { source.initialize(it) }
        return source
    }
    override fun readText(item: DavItem): ByteArray {
        if (item.directory) throw IOException(appText("폴더는 문서로 열 수 없습니다."))
        if (item.size != null && item.size > TextDocument.MAX_BYTES) throw IOException(appText("내장 뷰어는 2 MiB 이하의 문서를 지원합니다."))
        val request = builder(item.url).apply { item.etag?.takeIf { !it.startsWith("W/") }?.let { header("If-Match", it) } }.get().build()
        return execute(request) { response ->
            if (response.code != 200) failure(response.code)
            val body = response.body ?: throw IOException(appText("파일 응답이 비어 있습니다."))
            body.byteStream().use { TextDocument.read(it, body.contentLength().takeIf { length -> length >= 0 }) }
        }
    }
    override fun downloadZip(item: DavItem, output: OutputStream, check: () -> Unit) {
        if (item.size != null && item.size > ZipArchive.MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
        var total = 0L
        download(item, object : OutputStream() {
            override fun write(value: Int) { write(byteArrayOf(value.toByte()), 0, 1) }
            override fun write(bytes: ByteArray, offset: Int, count: Int) {
                check(); total += count
                if (total > ZipArchive.MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
                output.write(bytes, offset, count)
            }
        }) { check() }
    }
    override fun download(item: DavItem, output: OutputStream, progress: (Long) -> Unit): Long {
        if (item.directory) throw IOException(appText("폴더 다운로드는 아직 지원하지 않습니다."))
        val request = builder(item.url).apply { item.etag?.takeIf { !it.startsWith("W/") }?.let { header("If-Match", it) } }.get().build()
        return execute(request) { response ->
            if (response.code != 200) failure(response.code)
            val body = response.body ?: throw IOException(appText("파일 응답이 비어 있습니다."))
            val expected = body.contentLength().takeIf { it >= 0 } ?: item.size
            var written = 0L
            body.byteStream().use { input ->
                val buffer = ByteArray(65536)
                while (true) { val count = input.read(buffer); if (count < 0) break; output.write(buffer, 0, count); written += count; progress(written) }
            }
            if (expected != null && written != expected) throw IOException(appText("다운로드 크기가 일치하지 않습니다."))
            written
        }
    }
    private fun requireNewName(folder: HttpUrl, name: String) {
        // Some servers ignore conditional PUT. Do not send a write when a fresh
        // listing already contains the destination, even under a different display name.
        if (list(folder).any { item ->
            item.name.equals(name, ignoreCase = true) ||
                item.url.pathSegments.lastOrNull { it.isNotEmpty() }?.equals(name, ignoreCase = true) == true
        }) throw DavNameConflictException(name)
    }
    override fun upload(folder: HttpUrl, name: String, length: Long?, input: () -> InputStream, progress: (Long) -> Unit) {
        if (!FileRules.validName(name)) throw IOException(appText("올바른 파일 이름이 아닙니다."))
        requireNewName(folder, name)
        // Check the caller's cancellation state between the read and write requests.
        progress(0)
        val url = DavAddress.collection(folder).newBuilder().addPathSegment(name).build()
        val body = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()
            override fun contentLength() = length?.takeIf { it >= 0 } ?: -1L
            override fun isOneShot() = true
            override fun writeTo(sink: BufferedSink) {
                var written = 0L
                input().use { source ->
                    val buffer = ByteArray(65536)
                    while (true) { val count = source.read(buffer); if (count < 0) break; sink.write(buffer, 0, count); written += count; progress(written) }
                }
                if (length != null && length >= 0 && written != length) throw IOException(appText("업로드 중 원본 파일 크기가 변경되었습니다."))
            }
        }
        execute(builder(url).header("If-None-Match", "*").put(body).build()) { response ->
            if (response.code !in listOf(200, 201, 204)) failure(response.code)
        }
    }
    override fun createFolder(folder: HttpUrl, name: String) {
        if (!FileRules.validName(name)) throw IOException(appText("올바른 폴더 이름이 아닙니다."))
        requireNewName(folder, name)
        val url = DavAddress.collection(folder).newBuilder().addPathSegment(name).addPathSegment("").build()
        execute(builder(url).method("MKCOL", null).build()) { if (it.code != 201) failure(it.code) }
    }
    companion object {
        private val XML = "application/xml; charset=utf-8".toMediaType()
        private fun defaultHttp() = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
            .retryOnConnectionFailure(false).connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS).callTimeout(10, TimeUnit.MINUTES).build()
    }
}

/** Parses only successful DAV properties and immediate children; rejects entity declarations. */
internal object DavListing {
    private data class Props(var name: String = "", var directory: Boolean = false, var size: Long? = null, var etag: String? = null)
    fun parse(folder: HttpUrl, stream: InputStream): List<DavItem> {
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        try { parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
        catch (e: org.xmlpull.v1.XmlPullParserException) {
            // Some pull parsers do not expose this optional feature. In that case it
            // must already be disabled; DOCDECL tokens are rejected before parsing properties.
            if (parser.getFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL)) throw IOException(appText("서버 XML을 안전하게 처리할 수 없습니다."), e)
        }
        parser.setInput(object : FilterInputStream(stream) {
            var bytes = 0L
            private fun check(n: Int): Int { if (n > 0) bytes += n; if (bytes > 8 * 1024 * 1024) throw IOException(appText("폴더 목록이 너무 큽니다. 더 작은 폴더를 선택해 주세요.")); return n }
            override fun read(): Int { val value = super.read(); check(if (value < 0) 0 else 1); return value }
            override fun read(buffer: ByteArray, offset: Int, length: Int): Int = check(`in`.read(buffer, offset, length))
        }, null)
        val result = linkedMapOf<HttpUrl, DavItem>()
        var selfCollection = false
        var href = ""; var responseStatus = ""; var propStatus = ""; var props = Props(); var successful = Props()
        var inResponse = false; var inPropstat = false; var rootSeen = false; var hasProps = false
        fun success(status: String): Boolean { val code = status.trim().split(Regex("\\s+")).getOrNull(1)?.toIntOrNull(); return code != null && code in 200..299 }
        fun text(): String = parser.nextText().also { if (it.length > 16384) throw IOException(appText("서버 응답 필드가 너무 깁니다.")) }
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.DOCDECL) throw IOException(appText("엔터티 선언이 포함된 서버 응답은 지원하지 않습니다."))
            if (parser.depth > 32) throw IOException(appText("서버 응답 구조가 너무 깊습니다."))
            if (event == XmlPullParser.START_TAG) {
                if (!rootSeen) { if (parser.name != "multistatus" || parser.namespace != "DAV:") throw IOException(appText("WebDAV 폴더 응답이 아닙니다.")); rootSeen = true }
                if (parser.namespace == "DAV:") when (parser.name) {
                    "response" -> { inResponse = true; href = ""; responseStatus = ""; successful = Props(); hasProps = false }
                    "href" -> if (inResponse && !inPropstat) href = text()
                    "propstat" -> { inPropstat = true; props = Props(); propStatus = "" }
                    "status" -> if (inPropstat) propStatus = text() else if (inResponse) responseStatus = text()
                    "displayname" -> if (inPropstat) props.name = text()
                    "collection" -> if (inPropstat) props.directory = true
                    "getcontentlength" -> if (inPropstat) props.size = text().toLongOrNull()?.takeIf { it >= 0 }
                    "getetag" -> if (inPropstat) props.etag = text()
                }
            }
            if (event == XmlPullParser.END_TAG && parser.namespace == "DAV:") when (parser.name) {
                "propstat" -> { if (success(propStatus)) { hasProps = true; if (props.name.isNotEmpty()) successful.name = props.name; successful.directory = successful.directory || props.directory; props.size?.let { successful.size = it }; props.etag?.let { successful.etag = it } }; inPropstat = false }
                "response" -> {
                    val url = href.takeIf { it.isNotBlank() }?.let { DavAddress.child(folder, it) }
                    if (url != null && hasProps && (responseStatus.isBlank() || success(responseStatus))) {
                        if (url.encodedPath.trimEnd('/') == folder.encodedPath.trimEnd('/')) selfCollection = successful.directory
                        else if (DavAddress.directChild(folder, url)) {
                            val canonical = if (successful.directory) DavAddress.collection(url) else url
                            result[canonical] = DavItem(canonical, successful.name.ifBlank { url.pathSegments.lastOrNull { it.isNotEmpty() } ?: appText("이름 없음") }, successful.directory, successful.size, successful.etag)
                            if (result.size > 10000) throw IOException(appText("폴더 항목이 너무 많습니다."))
                        }
                    }
                    inResponse = false
                }
            }
            event = parser.nextToken()
        }
        if (!rootSeen || !selfCollection) throw IOException(appText("이 주소를 WebDAV 폴더로 확인하지 못했습니다. 주소와 권한을 확인해 주세요."))
        return result.values.sortedWith(compareByDescending<DavItem> { it.directory }.thenBy { it.name.lowercase(Locale.ROOT) })
    }
}
