package com.filepocket.app

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Document identity deliberately excludes the SAF tree grant used to reach it. */
internal data class LocalFolderId(val authority: String, val documentId: String)
internal data class LocalChange(val origin: Any, val folders: Set<LocalFolderId>)
internal object LocalChanges {
    private val changes = MutableSharedFlow<LocalChange>()
    val events = changes.asSharedFlow()
    suspend fun notify(origin: Any, folders: Set<LocalFolderId>) {
        if (folders.isNotEmpty()) changes.emit(LocalChange(origin, folders))
    }
}

/** Coalesce notifications while a pane is busy, then evaluate its current location. */
internal class FolderRefreshQueue {
    private val pending = mutableSetOf<LocalFolderId>()
    fun add(folders: Set<LocalFolderId>) { pending.addAll(folders) }
    fun takeIfReady(path: List<LocalFolderId>, busy: Boolean): Boolean {
        if (busy) return false
        val relevant = path.any { it in pending }
        pending.clear()
        return relevant
    }
}
