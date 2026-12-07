package com.filepocket.app

import kotlinx.coroutines.*

/** Coalesces change bursts, defers during writes, and rejects results from an old location. */
internal class ListingRefresher<T>(
    private val scope: CoroutineScope,
    private val blocked: () -> Boolean,
    private val snapshot: () -> (suspend () -> T),
    private val apply: (T) -> Unit,
    private val failed: (Exception) -> Unit,
    private val progress: (Boolean) -> Unit,
    private val debounceMillis: Long = 250,
) {
    private var active = false
    private var revision = 0L
    private var pending = false
    private var manual = false
    private var job: Job? = null
    fun invalidate() { revision++; if (job != null) pending = true }
    fun setActive(value: Boolean) {
        if (active == value) return
        active = value; invalidate()
        if (value) request() else job?.cancel()
    }
    fun request(reportError: Boolean = false) { pending = true; manual = manual || reportError; drain() }
    fun drain() {
        if (!active || !pending || blocked() || job != null) return
        val next = scope.launch(start = CoroutineStart.LAZY) {
            try {
                while (active && pending && !blocked()) {
                    delay(debounceMillis)
                    if (!active || blocked()) break
                    pending = false
                    val report = manual; manual = false
                    val expected = revision
                    progress(true)
                    try {
                        val query = snapshot()
                        val value = query()
                        if (active && !blocked() && expected == revision) apply(value)
                        else pending = true
                    } catch (cancel: CancellationException) { throw cancel }
                    catch (failure: Exception) {
                        if (report && active && expected == revision && !blocked()) failed(failure)
                    } finally { progress(false) }
                }
            } finally {
                progress(false); job = null
                // A resume/change can arrive while a cancelled query is unwinding.
                drain()
            }
        }
        job = next; next.start()
    }
}
