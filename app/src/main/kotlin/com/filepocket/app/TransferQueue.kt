package com.filepocket.app

import androidx.compose.runtime.*

/** One in-memory queue shared by both panes; never written to Android's clipboard. */
internal class TransferQueue<T, P> {
    class Batch<T, P>(val items: List<T>, val parent: P?, val moving: Boolean)
    var pending by mutableStateOf<Batch<T, P>?>(null); private set
    var running by mutableStateOf(false); private set
    fun capture(items: List<T>, parent: P?, moving: Boolean): Boolean {
        if (running || items.isEmpty()) return false
        pending = Batch(items.toList(), parent, moving)
        return true
    }
    fun clear() { if (!running) pending = null }
    fun claim(): Batch<T, P>? {
        if (running) return null
        val batch = pending ?: return null
        running = true
        return batch
    }
    fun finish(batch: Batch<T, P>) {
        if (pending !== batch) return
        pending = null
        running = false
    }
}
