package com.filepocket.app

import androidx.compose.runtime.*
import kotlinx.coroutines.*

internal data class FolderPlace(
    val id: String, val name: String,
    val readable: Boolean = true, val writable: Boolean = false, val requiresAccess: Boolean = false,
)

/** Read-only operations: choosing a destination never creates, renames or deletes anything. */
internal interface FolderPickerSource {
    suspend fun roots(): List<FolderPlace>
    suspend fun initialPath(id: String): List<FolderPlace>
    suspend fun inspect(id: String): FolderPlace
    suspend fun children(id: String): List<FolderPlace>
}

/** Owned by a pane ViewModel, so window recreation does not lose the pending destination. */
internal class FolderPickerState(
    private val scope: CoroutineScope,
    private val source: FolderPickerSource,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    var showing by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var path by mutableStateOf<List<FolderPlace>>(emptyList()); private set
    var entries by mutableStateOf<List<FolderPlace>>(emptyList()); private set
    var roots by mutableStateOf<List<FolderPlace>>(emptyList()); private set
    var error by mutableStateOf<String?>(null); private set
    val current get() = path.lastOrNull()
    val canSelect get() = showing && !loading && error == null && current?.let { it.readable && it.writable } == true
    private var job: Job? = null
    private var generation = 0
    private var retryPath: List<FolderPlace> = emptyList()

    fun open(initialId: String? = null) {
        close(); showing = true
        load(emptyList(), initialId)
    }
    fun enter(folder: FolderPlace) {
        if (!showing || loading || !folder.readable || folder.requiresAccess) return
        load(path + folder)
    }
    fun up() { if (showing) load(path.dropLast(1)) }
    fun home() { if (showing) load(emptyList()) }
    fun jump(index: Int) { if (showing && index in path.indices) load(path.take(index + 1)) }
    fun refresh() { if (showing) load(path) }
    fun storageChanged(available: (String) -> Boolean) {
        if (!showing) return
        if (path.any { !available(it.id) }) home() else refresh()
    }
    fun retry() { if (showing) load(retryPath) }
    fun reportError(message: String) { error = message }
    fun selectedId(): String? = current?.id?.takeIf { canSelect }
    fun close() {
        generation++; job?.cancel(); job = null
        showing = false; loading = false; path = emptyList(); entries = emptyList(); error = null
    }
    private fun load(target: List<FolderPlace>, initialId: String? = null) {
        val token = ++generation
        job?.cancel(); loading = true; error = null; retryPath = target
        job = scope.launch {
            try {
                val loaded = withContext(io) {
                    val locations = source.roots()
                    val requested = if (initialId != null) runCatching { source.initialPath(initialId) }
                        .getOrElse { failure ->
                            if (failure is CancellationException) throw failure
                            emptyList()
                        } else target
                    val checked = if (requested.isEmpty()) emptyList() else requested.dropLast(1) + source.inspect(requested.last().id)
                    val folders = checked.lastOrNull()?.let { source.children(it.id).sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { folder -> folder.name }) } ?: locations
                    Triple(locations, checked, folders)
                }
                if (showing && generation == token) {
                    roots = loaded.first; path = loaded.second; entries = loaded.third; retryPath = path
                }
            } catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) { if (showing && generation == token) error = FileErrors.message(failure) }
            finally { if (generation == token) loading = false }
        }
    }
}
