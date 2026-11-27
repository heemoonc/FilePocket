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
    internal val panelDraft = LocalPanelDraft()
    internal val zipViewer = ZipViewerState(viewModelScope, app.cacheDir)
    internal val textViewer = TextViewerState(viewModelScope)
    internal var viewedDocument: Doc? = null
    private val resolver = app.contentResolver
    private val storage = LocalStorage(app)
    var broadAccess by mutableStateOf(StorageAccess.granted(app)); private set
    internal var locations by mutableStateOf<List<StorageLocation>>(emptyList()); private set
    val canDisconnect get() = path.firstOrNull()?.uri?.let { !storage.direct(it) } == true
    fun isCurrent(uri: Uri) = path.lastOrNull()?.uri?.let { runCatching { storage.same(it, uri) }.getOrDefault(false) } == true
    fun isCurrentRoot(uri: Uri) = path.firstOrNull()?.uri?.let { runCatching { storage.same(it, uri) }.getOrDefault(false) } == true
    fun sameLocation(a: Uri, b: Uri) = runCatching { storage.same(a, b) }.getOrDefault(false)
    fun needsBroadAccess(uri: Uri) = storage.direct(uri) && !broadAccess
    internal fun input(uri: Uri) = storage.input(uri)
    internal fun size(uri: Uri) = storage.size(uri)
    var path by mutableStateOf<List<Doc>>(emptyList()); private set
    var entries by mutableStateOf<List<Doc>>(emptyList()); private set
    var selected by mutableStateOf<Map<String, Doc>>(emptyMap()); private set
    var clipboard by mutableStateOf<List<Doc>>(emptyList()); private set
    private var clipboardParent: Uri? = null
    var moving by mutableStateOf(false); private set
    var busy by mutableStateOf<String?>(null); private set
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var category by mutableStateOf("전체")
    var sort by mutableStateOf(0)
    var ascending by mutableStateOf(true)
    var largeIcons by mutableStateOf(false)
    var roots by mutableStateOf<List<Uri>>(emptyList()); private set
    private data class Location(val path: List<Doc>, val query: String = "", val category: String = "전체", val sort: Int = 0, val ascending: Boolean = true)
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
    init {
        refreshRoots()
        viewModelScope.launch {
            LocalChanges.events.collect { event ->
                if (event.origin !== changeOrigin) {
                    pendingChanges.add(event.folders)
                    refreshPendingChanges()
                }
            }
        }
    }
    private fun folderId(uri: Uri): LocalFolderId? = runCatching {
        storage.identity(uri)
    }.getOrNull()
    private fun reportChanges(folders: List<Uri>) {
        val ids = folders.mapNotNull { folderId(it) }.toSet()
        viewModelScope.launch { LocalChanges.notify(changeOrigin, ids) }
    }
    private fun refreshPendingChanges() {
        if (pendingChanges.takeIfReady(path.mapNotNull { folderId(it.uri) }, busy != null))
            load(preserveSelection = true)
    }

    private fun currentLocation() = Location(path, query, category, sort, ascending)
    private fun applyLocation(location: Location, listing: List<Doc>) {
        path = location.path; query = location.query; category = location.category; sort = location.sort; ascending = location.ascending
        entries = listing; selected = emptyMap()
    }
    private fun listing(location: Location) = location.path.lastOrNull()?.let { children(it.uri) } ?: emptyList()
    private fun visit(location: Location) {
        if (busy != null) return
        val origin = currentLocation()
        task("폴더 여는 중…", { listing(location) }, { items ->
            history = history.replaceCurrent(origin).visit(location)
            applyLocation(location, items)
        })
    }
    private fun openLocation(resolve: () -> Doc) {
        if (busy != null) return
        val origin = currentLocation()
        task("폴더 여는 중…", {
            val resolved = resolve()
            val docs = if (storage.direct(resolved.uri)) {
                val file = storage.file(resolved.uri)
                val root = storage.native.root(file) ?: throw IOException("저장소 위치를 확인해 주세요.")
                val chain = generateSequence(file) { current -> current.parentFile?.takeIf { current != root } }.toList().asReversed()
                chain.map { read(Uri.fromFile(it)) }
            } else listOf(resolved)
            val location = Location(docs, sort = sort, ascending = ascending)
            location to listing(location)
        }, { (location, items) ->
            history = history.replaceCurrent(origin).visit(location)
            applyLocation(location, items)
        })
    }
    private fun traverse(forward: Boolean) {
        if (busy != null) return
        val updated = history.replaceCurrent(currentLocation())
        val destination = if (forward) updated.next else updated.previous
        if (destination == null) return
        task("폴더 여는 중…", { listing(destination) }, { items ->
            history = if (forward) updated.forward() else updated.back()
            applyLocation(destination, items)
        })
    }
    fun goBack() = traverse(false)
    fun goForward() = traverse(true)
    fun up() { if (path.size > 1) visit(Location(path.dropLast(1), category = category, sort = sort, ascending = ascending)) }
    fun jumpTo(index: Int) { if (index in 0 until path.lastIndex) visit(Location(path.take(index + 1), category = category, sort = sort, ascending = ascending)) }

    fun refreshRoots() {
        storage.refresh()
        broadAccess = StorageAccess.granted(getApplication())
        roots = resolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri }
        locations = storage.volumes.map { StorageLocation(Uri.fromFile(it.directory), it.label, true, broadAccess) } +
            roots.filter { !broadAccess || storage.resolve(it) == it }.map { StorageLocation(it, storage.label(it), false, true) }
        val current = path.firstOrNull()?.uri ?: return
        val hasAccess = if (storage.direct(current)) broadAccess else roots.any { root ->
            root.authority == current.authority && runCatching { DC.getTreeDocumentId(root) == DC.getTreeDocumentId(current) }.getOrDefault(false)
        }
        if (!hasAccess && busy == null) {
            clearClipboard(); history = NavigationHistory(Location(emptyList())); applyLocation(history.current, emptyList())
        }
    }
    private fun read(uri: Uri) = storage.read(uri)
    private fun children(uri: Uri) = storage.children(uri)
    private fun <T> task(label: String, work: () -> T, done: (T) -> Unit, failed: () -> Unit = {}) {
        if (busy != null) return
        busy = label
        viewModelScope.launch {
            try { val result = withContext(Dispatchers.IO) { work() }; busy = null; done(result) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { busy = null; error = FileErrors.message(e); failed() }
            finally { if (busy == null) { refreshRoots(); refreshPendingChanges() } }
        }
    }
    fun connect(tree: Uri, flags: Int) { try { resolver.takePersistableUriPermission(tree, flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)); refreshRoots(); openRoot(tree) } catch (e: Exception) { error = FileErrors.message(e) } }
    internal fun clearTransferred(docs: List<Doc>) { selected = selected - docs.map { it.uri.toString() }.toSet() }
    internal fun receiveRemote(client: DavClient, item: DavItem, destination: Uri, progress: (Long) -> Unit) {
        if (!FileRules.validName(item.name)) throw IOException("지원하지 않는 파일 이름입니다.")
        if (!read(destination).canCreate) throw IOException("대상 폴더는 새 파일 생성을 지원하지 않습니다.")
        ensureAvailable(destination, item.name)
        val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(item.name.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
        val created = storage.create(destination, mime, item.name)
        try {
            if (read(created).name != item.name) throw IOException("파일 제공자가 대상 이름을 변경했습니다. 다시 확인해 주세요.")
            storage.output(created).use { client.download(item, it, progress) }
        } catch (e: Exception) {
            try { if (!storage.delete(created)) throw IOException() }
            catch (_: Exception) { throw IOException("다운로드 실패. 대상 폴더에 미완성 파일이 남아 있을 수 있습니다: ${item.name}", e) }
            throw e
        } finally { reportChanges(listOf(destination)) }
    }
    fun openFavorite(uri: Uri) { openLocation { read(storage.resolve(uri)) } }
    fun transferTo(other: FilesModel, move: Boolean) {
        val sources = selected.values.toList()
        val dest = other.path.lastOrNull()?.uri ?: return
        val changed = listOfNotNull(path.lastOrNull()?.uri, dest) + if (move) sources.filter { it.dir }.map { it.uri } else emptyList()
        if (sources.isEmpty() || other.busy != null) return
        if (!other.canCreateHere) { error = "대상 폴더는 새 항목 생성을 지원하지 않습니다."; return }
        if (!canCopySelection || (move && !canMoveSelection)) { error = "선택 항목 중 복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."; return }
        if (sources.any { s -> s.dir && other.path.any { same(s.uri, it.uri) } }) { error = "원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."; return }
        task(if (move) "이동 중… 앱을 열어 두세요." else "복사 중… 앱을 열어 두세요.", {
            var count = 0
            sources.forEach { src ->
                try {
                    if (src.dir && inside(src, dest)) throw IOException("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다.")
                    if (move && !read(src.uri).canDelete) throw IOException("원본이 삭제를 지원하지 않아 이동할 수 없습니다.")
                    if (!read(dest).canCreate) throw IOException("대상 폴더는 새 항목 생성을 지원하지 않습니다.")
                    ensureAvailable(dest, src.name)
                    copy(src, dest, 0)
                    if (move) {
                        val deleted = try { storage.delete(src.uri) } catch (e: Exception) { throw IOException("대상에 복사했지만 원본 삭제 여부를 확인하지 못했습니다. 양쪽을 확인해 주세요.", e) }
                        if (!deleted) throw IOException("대상에 복사했지만 원본이 남아 있습니다.")
                    }
                    count++
                } catch (e: Exception) { throw IOException("${count}개 완료. ${src.name}: ${e.message}", e) }
            }
            count
        }, { n -> selected = emptyMap(); notice = "${n}개 ${if (move) "이동" else "복사"} 완료"; reportChanges(changed); load() }, { selected = emptyMap(); reportChanges(changed); load() })
    }
    fun openRoot(tree: Uri) { openLocation {
        val resolved = storage.resolve(tree)
        read(if (storage.direct(resolved)) resolved else DC.buildDocumentUriUsingTree(tree, DC.getTreeDocumentId(tree)))
    } }
    fun load(preserveSelection: Boolean = false) {
        val uri = path.lastOrNull()?.uri ?: return
        if (!preserveSelection) selected = emptyMap()
        task("파일을 불러오는 중…", { children(uri) }, { items ->
            entries = items
            if (preserveSelection) selected = items.filter { it.uri.toString() in selected }.associateBy { it.uri.toString() }
        })
    }
    fun home() { visit(Location(emptyList(), sort = sort, ascending = ascending)); refreshRoots() }
    fun back() { when { selected.isNotEmpty() -> selected = emptyMap(); canGoBack -> goBack(); path.size > 1 -> up(); path.isNotEmpty() -> home() } }
    fun enter(d: Doc) { if (d.dir) visit(Location(path + d, category = category, sort = sort, ascending = ascending)) }
    fun toggle(d: Doc) { selected = if (selected.containsKey(d.uri.toString())) selected - d.uri.toString() else selected + (d.uri.toString() to d) }
    fun selectAll(visible: List<Doc>) { selected = if (selected.isEmpty()) visible.associateBy { it.uri.toString() } else emptyMap() }
    fun capture(move: Boolean) { if (!canCopySelection || (move && !canMoveSelection)) { error = "선택 항목 중 복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."; return }; clipboard = selected.values.toList(); clipboardParent = path.lastOrNull()?.uri; moving = move; selected = emptyMap(); notice = "대상 폴더에서 붙여넣기를 눌러 주세요." }
    fun clearClipboard() { clipboard = emptyList(); clipboardParent = null }
    private fun ensureAvailable(folder: Uri, name: String) { if (children(folder).any { it.name.equals(name, true) }) throw IOException("같은 이름이 이미 있습니다: $name") }
    fun create(name: String) { val folder = path.last().uri; task("폴더 만드는 중…", { if (!read(folder).canCreate) throw IOException("이 폴더는 새 항목 생성을 지원하지 않습니다."); ensureAvailable(folder, name); storage.create(folder, DC.Document.MIME_TYPE_DIR, name) }, { reportChanges(listOf(folder)); load() }, { reportChanges(listOf(folder)); load() }) }
    fun captureItem(d: Doc, move: Boolean) {
        if (busy != null) return
        if (!d.canTransfer || (move && !d.canDelete)) { error = "이 항목은 복사 또는 원본 삭제를 지원하지 않습니다."; return }
        clipboard = listOf(d); clipboardParent = path.lastOrNull()?.uri; moving = move
        notice = "대상 폴더에서 붙여넣기를 눌러 주세요."
    }
    fun rename(d: Doc, name: String) { if (d.name == name) return; val folder = path.last().uri; task("이름 변경 중…", { if (!read(d.uri).canRename) throw IOException("이 항목은 이름 변경을 지원하지 않습니다."); ensureAvailable(folder, name); storage.rename(d.uri, name) }, { reportChanges(listOf(folder, d.uri)); load() }, { reportChanges(listOf(folder, d.uri)); load() }) }
    private fun same(a: Uri, b: Uri) = storage.same(a, b)
    private fun scanInside(source: Doc, dest: Uri, depth: Int): Boolean { if (depth > 64) throw IOException("폴더가 너무 깊어 대상 위치를 확인할 수 없습니다."); return children(source.uri).filter { it.dir }.any { same(it.uri, dest) || scanInside(it, dest, depth + 1) } }
    private fun inside(source: Doc, dest: Uri): Boolean {
        val sourceFile = storage.nativeEquivalent(source.uri); val destinationFile = storage.nativeEquivalent(dest)
        if (sourceFile != null && destinationFile != null && broadAccess) return storage.native.contains(sourceFile, destinationFile)
        if (storage.direct(source.uri) || storage.direct(dest) || source.uri.authority != dest.authority) return false; if (same(source.uri, dest)) return true; if (Build.VERSION.SDK_INT < 29) return scanInside(source, dest, 0); return try { DC.isChildDocument(resolver, source.uri, dest) } catch (e: UnsupportedOperationException) { scanInside(source, dest, 0) } catch (e: IllegalArgumentException) { scanInside(source, dest, 0) } }
    private fun copy(source: Doc, dest: Uri, depth: Int): Uri {
        if (depth > 64) throw IOException("폴더가 너무 깊어 작업을 중단했습니다.")
        if (!source.canTransfer) throw IOException("가상 문서는 직접 복사할 수 없습니다. 원본 앱에서 파일로 내보내 주세요.")
        val created = storage.create(dest, source.mime, source.name)
        try {
            if (source.dir) children(source.uri).forEach { copy(it, created, depth + 1) }
            else storage.input(source.uri).use { input -> storage.output(created).use { output -> input.copyTo(output) } }
            return created
        } catch (e: Exception) { try { if (!storage.delete(created)) throw IOException() } catch (_: Exception) { throw IOException("복사 실패. 대상에 미완성 파일이 남아 있을 수 있습니다: ${source.name}", e) }; throw e }
    }
    fun paste() { val dest = path.last().uri; val sources = clipboard; val move = moving; if (!canCreateHere) { error = "대상 폴더는 새 항목 생성을 지원하지 않습니다."; return }; if (sources.any { !it.canTransfer || (move && !it.canDelete) }) { error = "복사 또는 원본 삭제를 지원하지 않는 항목이 있습니다."; return }; val changed = listOf(dest) + (if (move) listOfNotNull(clipboardParent) + sources.filter { it.dir }.map { it.uri } else emptyList()); if (sources.any { s -> s.dir && path.any { same(s.uri, it.uri) } }) { error = "원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."; return }; task(if (move) "이동 중… 앱을 열어 두세요." else "복사 중… 앱을 열어 두세요.", {
        var count = 0; sources.forEach { s -> try { if (move && !read(s.uri).canDelete) throw IOException("원본이 삭제를 지원하지 않아 이동할 수 없습니다."); if (!read(dest).canCreate) throw IOException("대상 폴더는 새 항목 생성을 지원하지 않습니다."); if (s.dir && inside(s, dest)) throw IOException("원본 폴더나 그 하위 폴더에는 붙여넣을 수 없습니다."); ensureAvailable(dest, s.name); copy(s, dest, 0); if (move && !storage.delete(s.uri)) throw IOException("복사됐지만 원본을 삭제하지 못했습니다."); count++ } catch (e: Exception) { throw IOException("${count}개 완료. ${s.name}: ${e.message}", e) } }; count
    }, { clearClipboard(); notice = "${it}개 ${if (move) "이동" else "복사"} 완료"; reportChanges(changed); load() }, { clearClipboard(); reportChanges(changed); load() }) }
    fun delete() = deleteItems(selected.values.toList())
    fun deleteItem(d: Doc) = deleteItems(listOf(d))
    private fun deleteItems(docs: List<Doc>) { if (docs.isEmpty() || busy != null) return; val changed = listOfNotNull(path.lastOrNull()?.uri) + docs.filter { it.dir }.map { it.uri }; task("삭제 중…", { var count = 0; docs.forEach { d -> try { if (!read(d.uri).canDelete) throw IOException("이 항목은 삭제를 지원하지 않습니다."); if (!storage.delete(d.uri)) throw IOException("삭제 권한을 확인해 주세요."); count++ } catch (e: Exception) { throw IOException("${count}개 삭제 완료. ${d.name}: ${e.message}", e) } }; count }, { notice = "${it}개 삭제 완료"; reportChanges(changed); load() }, { reportChanges(changed); load() }) }
    fun disconnect() { if (!canDisconnect) { home(); return }; val root = path.first().uri; try { val tree = DC.buildTreeDocumentUri(root.authority, DC.getTreeDocumentId(root)); val permission = resolver.persistedUriPermissions.find { it.uri == tree }; var flags = 0; if (permission?.isReadPermission == true) flags = flags or Intent.FLAG_GRANT_READ_URI_PERMISSION; if (permission?.isWritePermission == true) flags = flags or Intent.FLAG_GRANT_WRITE_URI_PERMISSION; resolver.releasePersistableUriPermission(tree, flags); clearClipboard(); history = NavigationHistory(Location(emptyList())); applyLocation(history.current, emptyList()); refreshRoots() } catch (e: Exception) { error = FileErrors.message(e) } }
    fun open(d: Doc) {
        if (ZipArchive.supports(d.name)) {
            zipViewer.open(d.name) { file, check ->
                if (d.size > ZipArchive.MAX_ARCHIVE) throw IOException("ZIP 파일은 256 MiB까지 지원합니다.")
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
    fun openExternal(d: Doc) { try { val shared = storage.share(d.uri); val intent = Intent(Intent.ACTION_VIEW).setDataAndType(shared, d.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK); intent.clipData = ClipData.newRawUri(d.name, shared); getApplication<Application>().startActivity(intent) } catch (e: Exception) { error = "파일을 열 수 없습니다: ${e.message}" } }
}
