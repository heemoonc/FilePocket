package com.filepocket.app

import android.app.Application
import android.content.*
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract as DC
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

data class Doc(val uri: Uri, val name: String, val mime: String, val size: Long, val modified: Long, val flags: Int? = null, val readable: Boolean = true) {
    val dir get() = mime == DC.Document.MIME_TYPE_DIR
    internal val capabilities get() = DocumentCapabilities(flags)
    val canCreate get() = dir && capabilities.create
    val canRename get() = capabilities.rename
    val canDelete get() = capabilities.delete
    val canTransfer get() = readable && capabilities.streamCopy
}

class FilesModel(app: Application) : AndroidViewModel(app) {
    internal val nameConflict = NameConflictState()
    internal val panelDraft = LocalPanelDraft()
    internal val zipViewer = ZipViewerState(viewModelScope, app.cacheDir)
    internal val textViewer = TextViewerState(viewModelScope)
    internal var viewedDocument: Doc? = null
    private val resolver = app.contentResolver
    private val storage = LocalStorage(app)
    private val androidCollections = AndroidCollections(app, storage)
    internal val collection get() = AndroidCollection.from(path.firstOrNull()?.uri)
    private var collectionDirty = false
    private var collectionRevision = 0
    internal val folderPicker = FolderPickerState(viewModelScope, DocumentFolderSource(app, storage))
    var broadAccess by mutableStateOf(StorageAccess.granted(app)); private set
    internal var locations by mutableStateOf<List<StorageLocation>>(emptyList()); private set
    val canDisconnect get() = collection == null && path.firstOrNull()?.uri?.let { !storage.direct(it) } == true
    fun isCurrent(uri: Uri) = path.lastOrNull()?.uri?.let { runCatching { storage.same(it, uri) }.getOrDefault(false) } == true
    fun isCurrentRoot(uri: Uri) = path.firstOrNull()?.uri?.let { runCatching { storage.same(it, uri) }.getOrDefault(false) } == true
    fun sameLocation(a: Uri, b: Uri) = runCatching { storage.same(a, b) }.getOrDefault(false)
    fun needsBroadAccess(uri: Uri) = storage.direct(uri) && !broadAccess
    internal fun iconDescriptor(uri: Uri) = storage.iconDescriptor(uri)
    internal fun input(uri: Uri) = storage.input(uri)
    internal fun size(uri: Uri) = storage.size(uri)
    var path by mutableStateOf<List<Doc>>(emptyList()); private set
    var entries by mutableStateOf<List<Doc>>(emptyList()); private set
    var selected by mutableStateOf<Map<String, Doc>>(emptyMap()); private set
    internal var transferQueue = TransferQueue<Doc, Uri>(); private set
    internal fun shareTransfersWith(other: FilesModel) { transferQueue = other.transferQueue }
    val clipboard get() = transferQueue.pending?.items.orEmpty()
    private val clipboardParent get() = transferQueue.pending?.parent
    val moving get() = transferQueue.pending?.moving == true
    var busy by mutableStateOf<String?>(null); private set
    internal var navigating by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var category by mutableStateOf("전체")
    private var displaySettings by mutableStateOf(PaneDisplaySettings())
    private var displayPreferences: BrowserPreferences? = null
    private var preferencePane: String? = null
    var sort: Int
        get() = displaySettings.sort
        set(value) { updateDisplay(displaySettings.copy(sort = value.coerceIn(0, 2))) }
    var ascending: Boolean
        get() = displaySettings.ascending
        set(value) { updateDisplay(displaySettings.copy(ascending = value)) }
    internal var viewMode: FileViewMode
        get() = displaySettings.viewMode
        set(value) { updateDisplay(displaySettings.copy(viewMode = value)) }
    private fun updateDisplay(value: PaneDisplaySettings) {
        if (displaySettings == value) return
        displaySettings = value
        preferencePane?.let { displayPreferences?.saveDisplay(it, value) }
    }
    internal fun bindDisplayPreferences(pane: String) {
        check(preferencePane == null) // Restore once, before the pane is first composed.
        preferencePane = pane
        displayPreferences = browserPreferences(getApplication<Application>().getSharedPreferences("browser", Context.MODE_PRIVATE))
        displaySettings = displayPreferences!!.display(pane)
        history = history.replaceCurrent(currentLocation())
    }
    val largeIcons: Boolean get() = viewMode == FileViewMode.GRID
    var roots by mutableStateOf<List<Uri>>(emptyList()); private set
    private data class Location(val path: List<Doc>, val query: String = "", val category: String = "전체", val sort: Int = 1, val ascending: Boolean = false)
    private var history by mutableStateOf(NavigationHistory(Location(emptyList())))
    val canCreateHere get() = path.lastOrNull()?.canCreate == true
    val canCopySelection get() = selected.isNotEmpty() && selected.values.all { it.canTransfer }
    val canMoveSelection get() = canCopySelection && selected.values.all { it.canDelete }
    val canDeleteSelection get() = selected.isNotEmpty() && selected.values.all { it.canDelete }
    val canRenameSelection get() = selected.size == 1 && selected.values.single().canRename
    val canGoBack get() = history.previous != null
    val canGoForward get() = history.next != null
    private val changeOrigin = Any()
    private val pendingChanges = FolderRefreshQueue()
    internal var refreshing by mutableStateOf(false); private set
    private val refreshLeases = mutableSetOf<Any>()
    private val listingRefresher = ListingRefresher<List<Doc>>(viewModelScope,
        blocked = { busy != null },
        snapshot = { val location = currentLocation(); suspend { withContext(Dispatchers.IO) { listing(location) } } },
        apply = { items ->
            entries = items
            selected = items.filter { it.uri.toString() in selected }.associateBy { it.uri.toString() }
        }, failed = { error = FileErrors.message(it) }, progress = { refreshing = it })
    internal fun setRefreshActive(token: Any, active: Boolean) {
        if (active) refreshLeases.add(token) else refreshLeases.remove(token)
        listingRefresher.setActive(refreshLeases.isNotEmpty())
    }
    internal fun refresh(manual: Boolean = false) {
        if (path.isEmpty()) { if (manual) refreshRoots(); return }
        listingRefresher.request(manual)
    }

    init {
        refreshRoots()
        viewModelScope.launch {
            LocalChanges.events.collect { event ->
                if (event.origin !== changeOrigin) {
                    pendingChanges.add(event.folders)
                    if (collection != null) collectionDirty = true
                    refreshPendingChanges()
                }
            }
        }
    }
    private fun folderId(uri: Uri): LocalFolderId? = runCatching {
        storage.identity(uri)
    }.getOrNull()
    /** Native writes bypass MediaStore APIs; ask Android to update its index after the bytes change. */
    private fun refreshIndex(vararg uris: Uri) {
        val files = uris.filter { storage.direct(it) }.mapNotNull { runCatching { storage.file(it) }.getOrNull() }
        if (files.isEmpty()) return
        runCatching {
            android.media.MediaScannerConnection.scanFile(getApplication(), files.map { it.absolutePath }.toTypedArray(), null) { _, _ ->
                viewModelScope.launch {
                    if (collection != null) collectionDirty = true
                    reportChanges(files.mapNotNull { it.parentFile?.let(Uri::fromFile) })
                    refreshPendingChanges()
                }
            }
        } // An indexing-service failure must never undo a completed file operation.
    }
    private fun reportChanges(folders: List<Uri>) {
        val ids = folders.mapNotNull { folderId(it) }.toSet()
        viewModelScope.launch { LocalChanges.notify(changeOrigin, ids) }
    }
    private fun refreshPendingChanges() {
        if (collectionDirty && busy == null) {
            collectionDirty = false
            if (collection != null) { refreshCollection(); return }
        }
        if (pendingChanges.takeIfReady(path.mapNotNull { folderId(it.uri) }, busy != null))
            refresh()
        listingRefresher.drain()
    }

    private fun refreshCollection() = refresh()
    private fun currentLocation() = Location(path, query, category, sort, ascending)
    private fun applyLocation(location: Location, listing: List<Doc>) {
        listingRefresher.invalidate()
        collectionRevision++
        path = location.path; query = location.query; category = location.category; sort = location.sort; ascending = location.ascending
        entries = listing; selected = emptyMap()
    }
    private suspend fun listing(location: Location): List<Doc> {
        val collection = AndroidCollection.from(location.path.firstOrNull()?.uri)
        return if (collection != null) androidCollections.list(collection)
            else location.path.lastOrNull()?.let { children(it.uri) } ?: emptyList()
    }
    internal fun openCollection(kind: AndroidCollection) = visit(Location(listOf(kind.folder()), sort = sort, ascending = ascending))
    private fun visit(location: Location) {
        if (busy != null) return
        val origin = currentLocation()
        if (location.path.isEmpty()) {
            history = history.replaceCurrent(origin).visit(location)
            applyLocation(location, emptyList())
            return
        }
        task(appText("폴더 여는 중…"), { listing(location) }, { items ->
            history = history.replaceCurrent(origin).visit(location)
            applyLocation(location, items)
        }, navigation = true)
    }
    private fun openLocation(resolve: () -> Doc) {
        if (busy != null) return
        val origin = currentLocation()
        task(appText("폴더 여는 중…"), {
            val resolved = resolve()
            val docs = if (storage.direct(resolved.uri)) {
                val file = storage.file(resolved.uri)
                val root = storage.native.root(file) ?: throw IOException(appText("저장소 위치를 확인해 주세요."))
                val chain = generateSequence(file) { current -> current.parentFile?.takeIf { current != root } }.toList().asReversed()
                chain.map { read(Uri.fromFile(it)) }
            } else listOf(resolved)
            val location = Location(docs, sort = sort, ascending = ascending)
            location to listing(location)
        }, { (location, items) ->
            history = history.replaceCurrent(origin).visit(location)
            applyLocation(location, items)
        }, navigation = true)
    }
    private fun traverse(forward: Boolean) {
        if (busy != null) return
        val updated = history.replaceCurrent(currentLocation())
        val destination = if (forward) updated.next else updated.previous
        if (destination == null) return
        task(appText("폴더 여는 중…"), { listing(destination) }, { items ->
            history = if (forward) updated.forward() else updated.back()
            applyLocation(destination, items)
        }, navigation = true)
    }
    fun goBack() = traverse(false)
    fun goForward() = traverse(true)
    fun up() { if (path.size > 1) visit(Location(path.dropLast(1), category = category, sort = sort, ascending = ascending)) }
    fun jumpTo(index: Int) { if (index in 0 until path.lastIndex) visit(Location(path.take(index + 1), category = category, sort = sort, ascending = ascending)) }

    fun refreshRoots() {
        storage.refresh()
        path = path.map { doc ->
            if (storage.direct(doc.uri) && storage.volumes.any { Uri.fromFile(it.directory) == doc.uri })
                doc.copy(name = storage.label(doc.uri)) else doc
        }
        broadAccess = StorageAccess.granted(getApplication())
        roots = resolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri }
        locations = storage.volumes.map { StorageLocation(Uri.fromFile(it.directory), it.label, true, broadAccess) } +
            roots.filter { storage.available(it) && (!broadAccess || storage.resolve(it) == it) }.map { run {
                val providerPackage = getApplication<Application>().packageManager.resolveContentProvider(it.authority.orEmpty(), 0)?.packageName
                val cloud = CloudService.entries.firstOrNull { service -> service.packageName == providerPackage }
                StorageLocation(it, (cloud?.label?.plus(" · ") ?: "") + storage.label(it), false, true, cloud != null)
            } }
        if (busy == null && clipboardParent?.let { !storage.available(it) } == true) clearClipboard()
        val current = path.firstOrNull()?.uri ?: return
        if (collection != null && broadAccess) return
        val hasAccess = storage.available(current) && (if (storage.direct(current)) broadAccess else roots.any { root ->
            root.authority == current.authority && runCatching { DC.getTreeDocumentId(root) == DC.getTreeDocumentId(current) }.getOrDefault(false)
        })
        if (!hasAccess && busy == null) {
            // A detached destination must not discard a clipboard from an unrelated mounted volume.
            if (storage.available(current)) clearClipboard()
            history = NavigationHistory(Location(emptyList(), sort = sort, ascending = ascending)); applyLocation(history.current, emptyList())
        }
    }
    internal fun storageChanged() {
        refreshRoots()
        folderPicker.storageChanged { storage.available(Uri.parse(it)) }
        if (collection != null) { collectionDirty = true; refreshPendingChanges() }
    }
    private fun read(uri: Uri) = storage.read(uri)
    private fun children(uri: Uri) = storage.children(uri)
    private fun <T> task(label: String, work: suspend () -> T, done: (T) -> Unit,
        failed: () -> Unit = {}, navigation: Boolean = false) {
        if (busy != null) return
        listingRefresher.invalidate()
        busy = label
        navigating = navigation
        viewModelScope.launch {
            var failedTask = false
            try {
                val result = withContext(Dispatchers.IO) { work() }
                busy = null; navigating = false; done(result)
            }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                failedTask = true; busy = null; navigating = false
                error = FileErrors.message(e); failed()
            }
            finally {
                if (busy == null) {
                    // Mount/grant changes have their own observers. Ordinary navigation
                    // does not need StorageManager and persisted-grant queries each time.
                    if (!navigation || failedTask) refreshRoots()
                    refreshPendingChanges()
                }
            }
        }
    }
    fun connect(tree: Uri, flags: Int) { try { resolver.takePersistableUriPermission(tree, flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)); refreshRoots(); openRoot(tree) } catch (e: Exception) { error = FileErrors.message(e) } }
    internal fun clearTransferred(docs: List<Doc>) { selected = selected - docs.map { it.uri.toString() }.toSet() }
    internal suspend fun receiveRemote(client: NetworkClient, item: DavItem, destination: Uri, targetName: String = item.name, progress: (Long) -> Unit) {
        if (!FileRules.validName(item.name)) throw IOException(appText("지원하지 않는 파일 이름입니다."))
        if (!read(destination).canCreate) throw IOException(appText("대상 폴더는 새 파일 생성을 지원하지 않습니다."))
        ensureAvailable(destination, targetName)
        val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
        val created = storage.create(destination, mime, targetName)
        try {
            if (read(created).name != targetName) throw IOException(appText("파일 제공자가 대상 이름을 변경했습니다. 다시 확인해 주세요."))
            storage.output(created).use { client.download(item, it, progress) }
            refreshIndex(created)
        } catch (e: Exception) {
            try { if (!storage.delete(created)) throw IOException() }
            catch (_: Exception) { throw IOException(appText("다운로드 실패. 대상 폴더에 미완성 파일이 남아 있을 수 있습니다: {0}", item.name), e) }
            throw e
        } finally { reportChanges(listOf(destination)) }
    }
    internal fun openContainingFolder(doc: Doc) {
        if (storage.direct(doc.uri)) storage.file(doc.uri).parentFile?.let { openFavorite(Uri.fromFile(it)) }
    }
    private fun sourceParents(docs: List<Doc>) = docs.mapNotNull {
        if (storage.direct(it.uri)) storage.file(it.uri).parentFile?.let(Uri::fromFile) else path.lastOrNull()?.uri?.takeIf { collection == null }
    }
    fun openFavorite(uri: Uri) { openLocation { read(storage.resolve(uri)) } }
    fun transferTo(other: FilesModel, move: Boolean) = transferItemsTo(other, selected.values.toList(), move)
    internal fun transferItemsTo(other: FilesModel, sources: List<Doc>, move: Boolean, targetFolder: Doc? = null) {
        if (busy != null) return
        val destination = targetFolder ?: other.path.lastOrNull() ?: return
        val dest = destination.uri
        val destinationLabel = other.path.joinToString(" / ") { it.name } + if (other.path.lastOrNull()?.uri != dest) " / " + destination.name else ""
        val changed = sourceParents(sources) + listOf(dest) + if (move) sources.filter { it.dir }.map { it.uri } else emptyList()
        if (sources.isEmpty() || other.busy != null) return
        if (!destination.canCreate) { error = appText("대상 폴더는 새 항목 생성을 지원하지 않습니다."); return }
        if (sources.any { !it.canTransfer || (move && !it.canDelete) }) { error = appText("선택 항목 중 복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."); return }
        if (sources.any { s -> s.dir && other.path.any { same(s.uri, it.uri) } }) { error = appText("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."); return }
        task(if (move) appText("이동 중… 앱을 열어 두세요.") else appText("복사 중… 앱을 열어 두세요."), {
            var count = 0
            sources.forEach { src ->
                try {
                    if (src.dir && inside(src, dest)) throw IOException(appText("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."))
                    if (move && !read(src.uri).canDelete) throw IOException(appText("원본이 삭제를 지원하지 않아 이동할 수 없습니다."))
                    if (!read(dest).canCreate) throw IOException(appText("대상 폴더는 새 항목 생성을 지원하지 않습니다."))
                    val targetName = nameConflict.resolve(src.name, src.dir, destinationLabel) { other.childNames(dest) }
                    ensureAvailable(dest, targetName)
                    copy(src, dest, 0, targetName)
                    if (move) {
                        val deleted = try { storage.delete(src.uri) } catch (e: Exception) { throw IOException(appText("대상에 복사했지만 원본 삭제 여부를 확인하지 못했습니다. 양쪽을 확인해 주세요."), e) }
                        if (!deleted) throw IOException(appText("대상에 복사했지만 원본이 남아 있습니다."))
                    }
                    count++
                } catch (e: Exception) { throw IOException(appText("{0}개 완료. {1}: {2}", count, src.name, e.message), e) }
            }
            count
        }, { n -> selected = emptyMap(); notice = appText("{0}개 {1} 완료", n, if (move) appText("이동") else appText("복사")); reportChanges(changed); load() }, { selected = emptyMap(); reportChanges(changed); load() })
    }
    fun openRoot(tree: Uri) { openLocation {
        val resolved = storage.resolve(tree)
        read(if (storage.direct(resolved)) resolved else DC.buildDocumentUriUsingTree(tree, DC.getTreeDocumentId(tree)))
    } }
    fun load(preserveSelection: Boolean = false) {
        if (path.isEmpty() || busy != null) return
        collectionRevision++
        val location = currentLocation()
        if (!preserveSelection) selected = emptyMap()
        task(appText("파일을 불러오는 중…"), { listing(location) }, { items ->
            entries = items
            if (preserveSelection) selected = items.filter { it.uri.toString() in selected }.associateBy { it.uri.toString() }
        }, navigation = true)
    }
    fun home() { visit(Location(emptyList(), sort = sort, ascending = ascending)); refreshRoots() }
    fun back() { when { selected.isNotEmpty() -> selected = emptyMap(); canGoBack -> goBack(); path.size > 1 -> up(); path.isNotEmpty() -> home() } }
    fun enter(d: Doc) { if (d.dir) visit(Location(path + d, category = category, sort = sort, ascending = ascending)) }
    fun toggle(d: Doc) { selected = if (selected.containsKey(d.uri.toString())) selected - d.uri.toString() else selected + (d.uri.toString() to d) }
    fun selectAll(visible: List<Doc>) { selected = if (selected.isEmpty()) visible.associateBy { it.uri.toString() } else emptyMap() }
    fun capture(move: Boolean) { if (busy != null) return; if (!canCopySelection || (move && !canMoveSelection)) { error = appText("선택 항목 중 복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."); return }; if (!transferQueue.capture(selected.values.toList(), path.lastOrNull()?.uri?.takeIf { collection == null }, move)) return; selected = emptyMap(); notice = null }
    fun clearClipboard() { transferQueue.clear() }
    internal fun childNames(folder: Uri) = children(folder).map { it.name }
    private fun ensureAvailable(folder: Uri, name: String) { if (children(folder).any { it.name.equals(name, true) }) throw IOException(appText("같은 이름이 이미 있습니다: {0}", name)) }
    fun create(name: String) { val folder = path.last().uri; task(appText("폴더 만드는 중…"), { if (!read(folder).canCreate) throw IOException(appText("이 폴더는 새 항목 생성을 지원하지 않습니다.")); ensureAvailable(folder, name); storage.create(folder, DC.Document.MIME_TYPE_DIR, name) }, { reportChanges(listOf(folder)); load() }, { reportChanges(listOf(folder)); load() }) }
    fun captureItem(d: Doc, move: Boolean) {
        if (busy != null) return
        if (!d.canTransfer || (move && !d.canDelete)) { error = appText("이 항목은 복사 또는 원본 삭제를 지원하지 않습니다."); return }
        if (!transferQueue.capture(listOf(d), path.lastOrNull()?.uri?.takeIf { collection == null }, move)) return
        notice = null
    }
    fun rename(d: Doc, name: String) { if (d.name == name) return; val folder = if (collection != null && storage.direct(d.uri)) Uri.fromFile(storage.file(d.uri).parentFile) else path.last().uri; task(appText("이름 변경 중…"), { if (!read(d.uri).canRename) throw IOException(appText("이 항목은 이름 변경을 지원하지 않습니다.")); ensureAvailable(folder, name); storage.rename(d.uri, name) }, { renamed -> refreshIndex(d.uri, renamed); reportChanges(listOf(folder, d.uri)); load() }, { reportChanges(listOf(folder, d.uri)); load() }) }
    private fun same(a: Uri, b: Uri) = storage.same(a, b)
    private fun scanInside(source: Doc, dest: Uri, depth: Int): Boolean { if (depth > 64) throw IOException(appText("폴더가 너무 깊어 대상 위치를 확인할 수 없습니다.")); return children(source.uri).filter { it.dir }.any { same(it.uri, dest) || scanInside(it, dest, depth + 1) } }
    private fun inside(source: Doc, dest: Uri): Boolean {
        val sourceFile = storage.nativeEquivalent(source.uri); val destinationFile = storage.nativeEquivalent(dest)
        if (sourceFile != null && destinationFile != null && broadAccess) return storage.native.contains(sourceFile, destinationFile)
        if (storage.direct(source.uri) || storage.direct(dest) || source.uri.authority != dest.authority) return false; if (same(source.uri, dest)) return true; if (Build.VERSION.SDK_INT < 29) return scanInside(source, dest, 0); return try { DC.isChildDocument(resolver, source.uri, dest) } catch (e: UnsupportedOperationException) { scanInside(source, dest, 0) } catch (e: IllegalArgumentException) { scanInside(source, dest, 0) } }
    private fun copy(source: Doc, dest: Uri, depth: Int, targetName: String = source.name): Uri {
        if (depth > 64) throw IOException(appText("폴더가 너무 깊어 작업을 중단했습니다."))
        if (!source.canTransfer) throw IOException(appText("가상 문서는 직접 복사할 수 없습니다. 원본 앱에서 파일로 내보내 주세요."))
        val created = storage.create(dest, source.mime, targetName)
        try {
            if (read(created).name != targetName) throw IOException(appText("파일 제공자가 대상 이름을 변경했습니다. 다시 확인해 주세요."))
            if (source.dir) children(source.uri).forEach { copy(it, created, depth + 1) }
            else storage.input(source.uri).use { input -> storage.output(created).use { output -> input.copyTo(output) } }
            if (!source.dir) refreshIndex(created)
            return created
        } catch (e: Exception) { try { if (!storage.delete(created)) throw IOException() } catch (_: Exception) { throw IOException(appText("복사 실패. 대상에 미완성 파일이 남아 있을 수 있습니다: {0}", source.name), e) }; throw e }
    }
    fun paste() { if (busy != null || path.isEmpty() || transferQueue.running || clipboard.isEmpty()) return; val dest = path.last().uri; val destinationLabel = path.joinToString(" / ") { it.name }; val sources = clipboard; val move = moving; if (!canCreateHere) { error = appText("대상 폴더는 새 항목 생성을 지원하지 않습니다."); return }; if (sources.any { !it.canTransfer || (move && !it.canDelete) }) { error = appText("복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."); return }; val changed = listOf(dest) + (if (move) sourceParents(sources) + listOfNotNull(clipboardParent) + sources.filter { it.dir }.map { it.uri } else emptyList()); if (sources.any { s -> s.dir && path.any { same(s.uri, it.uri) } }) { error = appText("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."); return }; val queue = transferQueue; val batch = queue.claim() ?: return; task(if (move) appText("이동 중… 앱을 열어 두세요.") else appText("복사 중… 앱을 열어 두세요."), {
        var count = 0; sources.forEach { s -> try { if (move && !read(s.uri).canDelete) throw IOException(appText("원본이 삭제를 지원하지 않아 이동할 수 없습니다.")); if (!read(dest).canCreate) throw IOException(appText("대상 폴더는 새 항목 생성을 지원하지 않습니다.")); if (s.dir && inside(s, dest)) throw IOException(appText("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다.")); val targetName = nameConflict.resolve(s.name, s.dir, destinationLabel) { childNames(dest) }; ensureAvailable(dest, targetName); copy(s, dest, 0, targetName); if (move && !storage.delete(s.uri)) throw IOException(appText("복사됐지만 원본을 삭제하지 못했습니다.")); count++ } catch (e: Exception) { throw IOException(appText("{0}개 완료. {1}: {2}", count, s.name, e.message), e) } }; count
    }, { queue.finish(batch); notice = appText("{0}개 {1} 완료", it, if (move) appText("이동") else appText("복사")); reportChanges(changed); load() }, { queue.finish(batch); reportChanges(changed); load() }) }
    fun delete() = deleteItems(selected.values.toList())
    fun deleteItem(d: Doc) = deleteItems(listOf(d))
    private fun deleteItems(docs: List<Doc>) { if (docs.isEmpty() || busy != null) return; val changed = docs.mapNotNull { if (storage.direct(it.uri)) storage.file(it.uri).parentFile?.let(Uri::fromFile) else path.lastOrNull()?.uri } + docs.filter { it.dir }.map { it.uri }; task(appText("삭제 중…"), { var count = 0; docs.forEach { d -> try { if (!read(d.uri).canDelete) throw IOException(appText("이 항목은 삭제를 지원하지 않습니다.")); if (!storage.delete(d.uri)) throw IOException(appText("삭제 권한을 확인해 주세요.")); refreshIndex(d.uri); count++ } catch (e: Exception) { throw IOException(appText("{0}개 삭제 완료. {1}: {2}", count, d.name, e.message), e) } }; count }, { notice = appText("{0}개 삭제 완료", it); reportChanges(changed); load() }, { reportChanges(changed); load() }) }
    fun disconnect() { if (!canDisconnect) { home(); return }; val root = path.first().uri; try { val tree = DC.buildTreeDocumentUri(root.authority, DC.getTreeDocumentId(root)); val permission = resolver.persistedUriPermissions.find { it.uri == tree }; var flags = 0; if (permission?.isReadPermission == true) flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION; if (permission?.isWritePermission == true) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION; resolver.releasePersistableUriPermission(tree, flags); clearClipboard(); history = NavigationHistory(Location(emptyList(), sort = sort, ascending = ascending)); applyLocation(history.current, emptyList()); refreshRoots() } catch (e: Exception) { error = FileErrors.message(e) } }
    fun open(d: Doc) {
        if (ZipArchive.supports(d.name)) {
            zipViewer.open(d.name) { file, check ->
                if (d.size > ZipArchive.MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
                input(d.uri).use { source -> file.outputStream().use { output -> ZipArchive.copy(source, output, check) } }
            }
        } else if (TextDocument.supports(d.name)) {
            viewedDocument = d
            textViewer.open(d.name) { input(d.uri).use { TextDocument.read(it, d.size.takeIf { it > 0 }) } }
        } else openExternal(d)
    }
    internal fun extractZip(uri: Uri) {
        val name = zipViewer.name ?: return
        zipViewer.extract { archive, check ->
            try { ZipExtraction.extract(storage, archive, name, uri, check) }
            finally { reportChanges(listOf(ZipExtraction.destination(storage, uri))); viewModelScope.launch { load(preserveSelection = true) } }
        }
    }
    override fun onCleared() { zipViewer.dispose(); super.onCleared() }
    fun openExternal(d: Doc) { try { val shared = storage.share(d.uri); val intent = Intent(Intent.ACTION_VIEW).setDataAndType(shared, d.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK); intent.clipData = ClipData.newRawUri(d.name, shared); getApplication<Application>().startActivity(intent) } catch (e: Exception) { error = appText("파일을 열 수 없습니다: {0}", e.message) } }
}
