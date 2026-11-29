package com.filepocket.app

import java.io.IOException
import java.util.UUID

/** Bounded, process-only leases. Nothing is persisted, and tokens never encode server addresses. */
internal class MediaStreamRegistry(private val now: () -> Long = System::currentTimeMillis) {
    class Lease internal constructor(val source: DavMediaSource, private val release: () -> Unit) : java.io.Closeable {
        private val closed = java.util.concurrent.atomic.AtomicBoolean()
        override fun close() { if (closed.compareAndSet(false, true)) release() }
    }
    private class Entry(val source: DavMediaSource, var touched: Long, var readers: Int = 0)
    private val entries = linkedMapOf<String, Entry>()
    private var readers = 0
    private fun prune() { entries.entries.removeAll { it.value.readers == 0 && now() - it.value.touched >= RETENTION } }
    @Synchronized fun register(source: DavMediaSource): String {
        prune()
        if (entries.size >= MAX_SESSIONS) {
            val oldest = entries.filterValues { it.readers == 0 }.minByOrNull { it.value.touched }?.key
                ?: throw IOException(appText("열린 스트리밍이 너무 많습니다. 재생 창을 닫고 다시 시도해 주세요."))
            entries.remove(oldest)
        }
        val token = UUID.randomUUID().toString()
        entries[token] = Entry(source, now())
        return token
    }
    @Synchronized fun find(token: String): DavMediaSource? {
        prune()
        return entries[token]?.also { it.touched = now() }?.source
    }
    @Synchronized fun acquire(token: String): Lease {
        val source = find(token) ?: throw IOException(appText("스트리밍 연결이 만료되었습니다. 파일을 다시 열어 주세요."))
        if (readers >= MAX_READERS) throw IOException(appText("열린 스트리밍이 너무 많습니다. 재생 창을 닫고 다시 시도해 주세요."))
        entries.getValue(token).readers++; readers++
        return Lease(source) { release(token) }
    }
    @Synchronized private fun release(token: String) {
        val entry = entries[token] ?: return
        if (entry.readers > 0) { entry.readers--; readers--; entry.touched = now() }
    }
    @Synchronized fun revoke(token: String) { if (entries[token]?.readers == 0) entries.remove(token) }
    companion object {
        const val RETENTION = 60L * 60 * 1000
        const val MAX_SESSIONS = 16
        const val MAX_READERS = 8
        val shared = MediaStreamRegistry()
    }
}
