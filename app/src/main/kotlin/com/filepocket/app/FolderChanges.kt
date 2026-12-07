package com.filepocket.app

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.FileObserver
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import java.io.File

@Suppress("DEPRECATION") // String constructor also supports Android 8–9.
private fun folderEvents(context: Context, uri: Uri, collection: Boolean) = callbackFlow<Unit> {
    val resolver = context.contentResolver
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { trySend(Unit) }
    }
    val watched = mutableListOf<Uri>()
    if (uri.scheme == "content") {
        watched += uri
        runCatching { watched += DocumentsContract.buildChildDocumentsUriUsingTree(uri, DocumentsContract.getDocumentId(uri)) }
    }
    // MediaStore catches index updates, including changes made by other apps.
    if (uri.scheme == "file" || collection) watched += MediaStore.Files.getContentUri("external")
    watched.distinct().forEach { runCatching { resolver.registerContentObserver(it, true, observer) } }
    val fileObserver = if (uri.scheme == "file") runCatching {
        object : FileObserver(uri.path.orEmpty(), FileObserver.CREATE or FileObserver.DELETE or FileObserver.MOVED_FROM or FileObserver.MOVED_TO or FileObserver.CLOSE_WRITE or FileObserver.ATTRIB or FileObserver.DELETE_SELF or FileObserver.MOVE_SELF) {
            override fun onEvent(event: Int, path: String?) { trySend(Unit) }
        }.also { it.startWatching() }
    }.getOrNull() else null
    // Start watching before the first query so creation during a refresh is not lost.
    trySend(Unit)
    awaitClose { fileObserver?.stopWatching(); runCatching { resolver.unregisterContentObserver(observer) } }
}.conflate()

/** Observe only while the app is visible. OEM/provider notifications have a polling fallback. */
@Composable internal fun ObserveFolderChanges(model: FilesModel) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val uri = model.path.lastOrNull()?.uri
    val collection = model.collection != null
    LaunchedEffect(owner, uri, collection) {
        if (uri == null) return@LaunchedEffect
        val token = Any()
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.setRefreshActive(token, true)
            try {
                coroutineScope {
                    launch { folderEvents(context, uri, collection).collect { model.refresh() } }
                    launch {
                        var stamp = withContext(Dispatchers.IO) { if (uri.scheme == "file") File(uri.path.orEmpty()).lastModified() else 0L }
                        var ticks = 0
                        while (isActive) {
                            delay(2000)
                            if (uri.scheme == "file") {
                                val next = withContext(Dispatchers.IO) { File(uri.path.orEmpty()).lastModified() }
                                // Cheap mtime checks; bounded full check covers coarse FUSE timestamps.
                                if (next != stamp || ++ticks >= 15) { stamp = next; ticks = 0; model.refresh() }
                            } else {
                                // SAF and MediaStore providers are not required to send notifications.
                                if (++ticks >= 5) { ticks = 0; model.refresh() }
                            }
                        }
                    }
                }
            } finally { model.setRefreshActive(token, false) }
        }
    }
}

@Composable internal fun ObserveRemoteChanges(model: DavModel) {
    val owner = LocalLifecycleOwner.current
    val uri = model.path.lastOrNull()
    LaunchedEffect(owner, uri) {
        if (uri == null || !model.connected) return@LaunchedEffect
        val token = Any()
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.setRefreshActive(token, true)
            try { while (isActive) { delay(30_000); model.refresh() } }
            finally { model.setRefreshActive(token, false) }
        }
    }
}
