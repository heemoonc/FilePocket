package com.filepocket.app

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

/** Seekable HTTPS reads. Credentials stay on authenticated requests inside this process. */
internal class DavMediaSource(private val http: OkHttpClient, private val base: Request, override val name: String, override val mime: String, etag: String?) : MediaSource {
    override var size: Long = 0; private set
    private var validator = etag?.takeIf { it.startsWith('"') && it.endsWith('"') }
    private var modified: String? = null
    fun request(start: Long, end: Long): Request = base.newBuilder()
        .header("Accept-Encoding", "identity").header("Range", "bytes=$start-$end")
        .apply { validator?.let { header("If-Match", it) }; if (validator == null) modified?.let { header("If-Unmodified-Since", it) } }.get().build()

    private fun range(response: Response, start: Long, end: Long, expectedTotal: Long? = null): Long {
        if (response.code == 401 || response.code == 403) throw IOException(appText("스트리밍 인증 또는 접근 권한을 확인해 주세요."))
        if (response.code != 206) throw IOException(appText("서버가 구간 요청을 지원하지 않거나 파일이 변경되었습니다. 파일을 다운로드한 뒤 열어 주세요."))
        val match = Regex("bytes ([0-9]+)-([0-9]+)/([0-9]+)").matchEntire(response.header("Content-Range").orEmpty())
            ?: throw IOException(appText("스트리밍 구간 응답이 올바르지 않습니다."))
        val values = match.groupValues.drop(1).map { it.toLongOrNull() ?: throw IOException(appText("스트리밍 구간 응답이 올바르지 않습니다.")) }
        val total = values[2]
        if (values[0] != start || values[1] != end || total <= end || expectedTotal != null && total != expectedTotal)
            throw IOException(appText("스트리밍 중 파일 크기 또는 구간이 변경되었습니다."))
        val encoding = response.header("Content-Encoding")
        if (encoding != null && !encoding.equals("identity", true)) throw IOException(appText("스트리밍 구간 응답이 올바르지 않습니다."))
        val receivedEtag = response.header("ETag")
        if (validator != null && receivedEtag != null && receivedEtag != validator) throw IOException(appText("스트리밍 중 원격 파일이 변경되었습니다."))
        if (validator == null && modified != null && response.header("Last-Modified")?.let { it != modified } == true)
            throw IOException(appText("스트리밍 중 원격 파일이 변경되었습니다."))
        val length = response.body?.contentLength() ?: throw IOException(appText("파일 응답이 비어 있습니다."))
        if (length >= 0 && length != end - start + 1) throw IOException(appText("스트리밍 구간 응답이 올바르지 않습니다."))
        return total
    }
    private fun body(response: Response, count: Int): ByteArray {
        val bytes = ByteArray(count)
        val input = response.body?.byteStream() ?: throw IOException(appText("파일 응답이 비어 있습니다."))
        var offset = 0
        while (offset < count) {
            val read = input.read(bytes, offset, count - offset)
            if (read < 0) throw IOException(appText("스트리밍 데이터가 중간에 끊겼습니다."))
            offset += read
        }
        if (input.read() != -1) throw IOException(appText("스트리밍 구간 응답이 올바르지 않습니다."))
        return bytes
    }
    fun initialize(response: Response) {
        size = range(response, 0, 0)
        body(response, 1)
        if (validator == null) validator = response.header("ETag")?.takeIf { it.startsWith('"') && it.endsWith('"') }
        modified = response.header("Last-Modified")
    }
    override fun read(offset: Long, count: Int): ByteArray {
        require(offset >= 0 && count in 0..BLOCK_SIZE)
        if (count == 0 || offset >= size) return ByteArray(0)
        val length = minOf(count.toLong(), size - offset).toInt()
        return http.newCall(request(offset, offset + length - 1)).execute().use { response ->
            range(response, offset, offset + length - 1, size)
            body(response, length)
        }
    }
    companion object { const val BLOCK_SIZE = 256 * 1024 }
}

/** One bounded block per open descriptor, shared by sequential reads until a seek needs another block. */
internal class DavMediaReader(private val source: MediaSource) {
    private var start = -1L
    private var block = ByteArray(0)
    @Synchronized fun read(offset: Long, requested: Int, destination: ByteArray): Int {
        require(offset >= 0 && requested >= 0 && requested <= destination.size)
        if (requested == 0 || offset >= source.size) return 0
        if (offset < start || offset - start >= block.size) {
            val next = offset / DavMediaSource.BLOCK_SIZE * DavMediaSource.BLOCK_SIZE
            val bytes = source.read(next, DavMediaSource.BLOCK_SIZE)
            start = next; block = bytes
        }
        val from = (offset - start).toInt()
        val count = minOf(requested, block.size - from)
        block.copyInto(destination, 0, from, from + count)
        return count
    }
}
