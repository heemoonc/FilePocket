package com.filepocket.app

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** A socket may fail while its coroutine is being cancelled: cancellation takes priority. */
internal suspend fun <T> runDavTask(action: suspend () -> T): T {
    try { return action() }
    catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        throw e
    }
}
