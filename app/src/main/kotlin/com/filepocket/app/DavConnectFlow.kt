package com.filepocket.app

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal enum class DavConnectIntent { Test, Connect }

/** A test verifies only; a real connection must finish saving before opening. */
internal suspend fun <T> runDavConnectFlow(
    intent: DavConnectIntent,
    verify: suspend () -> T,
    save: (suspend (T) -> Unit)? = null,
    open: suspend (T) -> Unit,
): T {
    val verified = verify()
    currentCoroutineContext().ensureActive()
    if (intent == DavConnectIntent.Connect) {
        save?.invoke(verified)
        currentCoroutineContext().ensureActive()
        open(verified)
    }
    return verified
}
