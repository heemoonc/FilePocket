package com.filepocket.app

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.*
import java.net.URI
import java.net.URLDecoder
import java.util.Locale

internal enum class NetworkProtocol(val scheme: String, val label: String, val port: Int) {
    WEBDAV("https", "WebDAV (HTTPS)", 443), SMB("smb", "SMB 2/3", 445),
    FTP("ftp", "FTP", 21), FTPS("ftps", "FTPS (TLS)", 21),
    FTPS_IMPLICIT("ftpsi", "FTPS (Implicit TLS)", 990), SFTP("sftp", "SFTP (SSH)", 22);
    companion object {
        fun of(raw: String) = entries.firstOrNull { it.scheme == raw.substringBefore(":").lowercase(Locale.ROOT) }
            ?: throw IOException(appText("지원하지 않는 연결 방식입니다."))
    }
}

/** Non-HTTP sessions use HttpUrl only as an escaped, origin-scoped navigation identity. */
internal object NetworkEndpoint {
    fun address(raw: String, port: String = ""): String {
        val protocol = NetworkProtocol.of(raw.trim())
        if (protocol == NetworkProtocol.WEBDAV) return DavEndpoint.address(raw, port)
        val input = try { URI(raw.trim()) } catch (_: Exception) { throw IOException(appText("서버 주소를 확인해 주세요.")) }
        if (input.rawUserInfo != null || input.rawQuery != null || input.rawFragment != null)
            throw IOException(appText("주소에는 계정 정보나 쿼리를 넣을 수 없습니다."))
        val mapped = ("https://" + raw.trim().substringAfter("://")).toHttpUrlOrNull()
            ?: throw IOException(appText("서버 주소를 확인해 주세요."))
        val rawPath = input.rawPath.orEmpty()
        for (segment in rawPath.split('/')) {
            val decoded = URLDecoder.decode(segment.replace("+", "%2B"), "UTF-8")
            if (decoded in listOf(".", "..") || decoded.any { it == '/' || it == '\\' || it.isISOControl() })
                throw IOException(appText("서버 경로를 확인해 주세요."))
        }
        val chosen = if (port.isBlank()) input.port.takeIf { it >= 0 } ?: protocol.port else port.toIntOrNull()
        if (chosen == null || chosen !in 1..65535) throw IOException(appText("포트는 1~65535 사이의 숫자로 입력해 주세요."))
        val url = DavAddress.collection(mapped.newBuilder().port(chosen).build())
        if (protocol == NetworkProtocol.SMB && url.pathSegments.none { it.isNotBlank() })
            throw IOException(appText("SMB 주소에 공유 폴더 이름을 입력해 주세요."))
        return protocol.scheme + "://" + url.toString().substringAfter("://")
    }
    fun root(raw: String): HttpUrl {
        val canonical = address(raw)
        return DavAddress.root(if (NetworkProtocol.of(raw) == NetworkProtocol.WEBDAV) canonical else "https://" + canonical.substringAfter("://"))
    }
    fun create(raw: String, user: String, password: String, options: Map<String, String> = emptyMap()): NetworkClient {
        if (user.any { it.isISOControl() } || password.any { it == '\r' || it == '\n' }) throw IOException(appText("계정 정보에 줄바꿈이나 제어 문자를 사용할 수 없습니다."))
        return when (NetworkProtocol.of(raw)) {
        NetworkProtocol.WEBDAV -> DavClient(root(raw), user, password)
        NetworkProtocol.SMB -> SmbNetworkClient(root(raw), user, password, options["domain"].orEmpty())
        NetworkProtocol.SFTP -> SftpNetworkClient(root(raw), user, password, options["hostKey"].orEmpty())
        else -> FtpNetworkClient(root(raw), NetworkProtocol.of(raw), user, password)
        }
    }
}

internal interface MediaSource {
    val name: String
    val mime: String
    val size: Long
    fun read(offset: Long, count: Int): ByteArray
}

internal interface NetworkClient {
    val root: HttpUrl
    fun cancel()
    fun list(folder: HttpUrl): List<DavItem>
    fun download(item: DavItem, output: OutputStream, progress: (Long) -> Unit = {}): Long
    fun upload(folder: HttpUrl, name: String, length: Long?, input: () -> InputStream, progress: (Long) -> Unit = {})
    fun createFolder(folder: HttpUrl, name: String)
    fun prepareMedia(item: DavItem, mime: String): MediaSource
    fun readText(item: DavItem): ByteArray {
        if (item.directory || (item.size ?: 0) > TextDocument.MAX_BYTES) throw IOException(appText("내장 뷰어는 2 MiB 이하의 문서를 지원합니다."))
        val output = ByteArrayOutputStream()
        download(item, object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                if (output.size().toLong() + len > TextDocument.MAX_BYTES) throw IOException(appText("내장 뷰어는 2 MiB 이하의 문서를 지원합니다."))
                output.write(b, off, len)
            }
        })
        return output.toByteArray()
    }
    fun downloadZip(item: DavItem, output: OutputStream, check: () -> Unit) {
        var total = 0L
        if ((item.size ?: 0) > ZipArchive.MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
        download(item, object : OutputStream() {
            override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)
            override fun write(b: ByteArray, off: Int, len: Int) {
                check(); total += len
                if (total > ZipArchive.MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
                output.write(b, off, len)
            }
        }) { check() }
    }
}

internal abstract class NativeNetworkClient(final override val root: HttpUrl) : NetworkClient {
    private val running = java.util.concurrent.ConcurrentHashMap.newKeySet<() -> Unit>()
    override fun cancel() { running.toList().forEach { runCatching { it() } } }
    protected fun <T> cancellable(close: () -> Unit, block: () -> T): T {
        running.add(close)
        try { return block() } finally { running.remove(close); runCatching { close() } }
    }
    protected fun path(url: HttpUrl): String {
        if (!DavAddress.within(root, url)) throw IOException(appText("연결한 폴더 밖에는 접근할 수 없습니다."))
        return "/" + url.pathSegments.filter { it.isNotEmpty() }.joinToString("/")
    }
    protected fun child(folder: HttpUrl, name: String, dir: Boolean): HttpUrl? {
        if (!FileRules.validName(name)) return null
        val builder = DavAddress.collection(folder).newBuilder().addPathSegment(name)
        if (dir) builder.addPathSegment("")
        return builder.build().takeIf { DavAddress.directChild(folder, it) }
    }
    protected fun requireNew(folder: HttpUrl, name: String) {
        require(FileRules.validName(name))
        if (list(folder).any { it.name.equals(name, true) }) throw DavNameConflictException(name)
    }
    protected fun copy(input: InputStream, output: OutputStream, progress: (Long) -> Unit): Long {
        var total = 0L; val buffer = ByteArray(65536)
        while (true) { val n = input.read(buffer); if (n < 0) break; if (Thread.currentThread().isInterrupted) throw InterruptedIOException(); output.write(buffer, 0, n); total += n; progress(total) }
        return total
    }
    protected fun checkLength(actual: Long, expected: Long?) {
        if (expected != null && actual != expected) throw IOException(appText("전송 크기가 일치하지 않습니다."))
    }
    protected abstract fun readRange(item: DavItem, offset: Long, count: Int): ByteArray
    override fun prepareMedia(item: DavItem, mime: String): MediaSource {
        val length = item.size?.takeIf { it > 0 } ?: throw IOException(appText("스트리밍할 파일 크기를 확인할 수 없습니다."))
        readRange(item, 0, 1)
        return object : MediaSource {
            override val name = item.name
            override val mime = mime
            override val size = length
            override fun read(offset: Long, count: Int): ByteArray {
                require(offset >= 0 && count in 0..DavMediaSource.BLOCK_SIZE)
                if (offset >= size || count == 0) return ByteArray(0)
                return readRange(item, offset, minOf(count.toLong(), size - offset).toInt())
            }
        }
    }
}
