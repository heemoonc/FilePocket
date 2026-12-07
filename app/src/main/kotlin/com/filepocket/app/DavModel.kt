package com.filepocket.app

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import okhttp3.HttpUrl
import java.io.IOException

/** Credentials and sessions stay in this process and survive configuration changes only. */
internal class DavModel(app: Application) : AndroidViewModel(app) {
    internal val nameConflict = NameConflictState()
    private val zipStorage = LocalStorage(app)
    val folderPicker = FolderPickerState(viewModelScope, DocumentFolderSource(app, zipStorage))
    internal fun storageChanged() {
        zipStorage.refresh()
        folderPicker.storageChanged { zipStorage.available(Uri.parse(it)) }
    }

    val zipViewer = ZipViewerState(viewModelScope, app.cacheDir)
    fun viewZip(item: DavItem) {
        if (busy != null || item.directory || !ZipArchive.supports(item.name)) return
        val connection = client ?: return
        zipViewer.open(item.name, cancel = connection::cancel) { file, check ->
            file.outputStream().use { connection.downloadZip(item, it, check) }
        }
    }
    fun extractZip(uri: android.net.Uri) {
        val name = zipViewer.name ?: return
        zipViewer.extract { archive, check ->
            val destination = ZipExtraction.destination(zipStorage, uri)
            try { ZipExtraction.extract(zipStorage, archive, name, destination, check) }
            finally { viewModelScope.launch { LocalChanges.notify(this@DavModel, setOf(zipStorage.identity(destination))) } }
        }
    }
    val textViewer = TextViewerState(viewModelScope)
    fun viewText(item: DavItem) {
        if (busy != null || item.directory || !TextDocument.supports(item.name)) return
        val connection = client ?: return
        textViewer.open(item.name, cancel = connection::cancel) { connection.readText(item) }
    }
    private val externalCache = RemoteOpenCache(java.io.File(app.cacheDir, "webdav-open"))
    fun open(item: DavItem) {
        when {
            item.directory -> navigate(path + item.url)
            ZipArchive.supports(item.name) -> viewZip(item)
            TextDocument.supports(item.name) -> viewText(item)
            else -> openExternal(item)
        }
    }
    fun openExternal(item: DavItem) {
        if (item.directory || busy != null) return
        val connection = client ?: return
        val mime = ExternalFileType.mime(item.name) { android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
        if (mime.startsWith("video/") || mime.startsWith("audio/")) { streamMedia(connection, item, mime); return }
        work(appText("다른 앱에서 열기 위해 다운로드 중…"), {
            val coroutine = currentCoroutineContext()
            externalCache.prepare(item.name, item.size, { coroutine.ensureActive() }) { output ->
                connection.download(item, output) { bytes -> coroutine.ensureActive(); reportProgress(bytes) }
            }
        }, { file ->
            val context = getApplication<Application>()
            try {
                val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".files", file)
                val mime = ExternalFileType.mime(item.name) { android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, mime)
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                intent.clipData = android.content.ClipData.newRawUri(item.name, uri)
                context.startActivity(intent)
            } catch (_: android.content.ActivityNotFoundException) {
                error = appText("이 파일 형식을 열 수 있는 앱이 없습니다. 지원 앱을 설치하거나 파일을 다운로드해 주세요.")
            } catch (failure: Exception) { error = appText("파일을 열 수 없습니다: {0}", failure.message) }
        })
    }
    private fun streamMedia(connection: NetworkClient, item: DavItem, mime: String) {
        work(appText("스트리밍을 준비하는 중…"), { connection.prepareMedia(item, mime) }, { source ->
            val context = getApplication<Application>()
            var token: String? = null
            try {
                token = MediaStreamRegistry.shared.register(source)
                val uri = Uri.Builder().scheme("content").authority(context.packageName + ".stream").appendPath("media").appendPath(token).build()
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, mime)
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                intent.clipData = android.content.ClipData.newRawUri(item.name, uri)
                context.startActivity(intent)
            } catch (_: android.content.ActivityNotFoundException) {
                token?.let { MediaStreamRegistry.shared.revoke(it) }
                error = appText("이 미디어를 재생할 앱이 없습니다. 호환되는 재생 앱을 설치해 주세요.")
            } catch (_: Exception) {
                token?.let { MediaStreamRegistry.shared.revoke(it) }
                error = appText("스트리밍을 시작할 수 없습니다. 파일을 다운로드한 뒤 열어 주세요.")
            }
        })
    }
    val connectionDraft = DavConnectionDraft()
    val folderDialogDraft = mutableStateOf(false)
    val folderNameDraft = mutableStateOf("")
    var path by mutableStateOf<List<HttpUrl>>(emptyList()); private set
    var entries by mutableStateOf<List<DavItem>>(emptyList()); private set
    var selected by mutableStateOf<Set<HttpUrl>>(emptySet()); private set
    var busy by mutableStateOf<String?>(null); private set
    var progress by mutableStateOf(0L); private set
    var error by mutableStateOf<String?>(null); private set
    var result by mutableStateOf<String?>(null); private set
    private var client: NetworkClient? = null
    internal var refreshing by mutableStateOf(false); private set
    private val refreshLeases = mutableSetOf<Any>()
    private val listingRefresher = ListingRefresher<List<DavItem>>(viewModelScope,
        blocked = { busy != null },
        snapshot = {
            val connection = client ?: throw IOException("Disconnected")
            val folder = path.last()
            suspend { withContext(Dispatchers.IO) { connection.list(folder) } }
        }, apply = { items ->
            entries = items; selected = selected.intersect(items.map { it.url }.toSet())
        }, failed = { error = friendly(it) }, progress = { refreshing = it })
    internal fun setRefreshActive(token: Any, active: Boolean) {
        if (active) refreshLeases.add(token) else refreshLeases.remove(token)
        listingRefresher.setActive(refreshLeases.isNotEmpty())
    }
    internal fun refresh(manual: Boolean = false) { if (connected) listingRefresher.request(manual) }

    var hostKeyChallenge by mutableStateOf<SshHostKeyRequired?>(null); private set
    fun dismissHostKey() { hostKeyChallenge = null }
    private var job: Job? = null
    private var pendingConnection: NetworkClient? = null
    var connectionTestResult by mutableStateOf<String?>(null); private set
    var lastAttemptWasTest by mutableStateOf(false); private set
    fun invalidateConnectionTest() {
        if (busy != null) return
        connectionTestResult = null; lastAttemptWasTest = false; error = null; result = null
    }
    val connected get() = client != null && path.isNotEmpty()
    var requestedProfile by mutableStateOf<DavProfile?>(null); private set
    var profileRequest by mutableStateOf(0); private set
    fun openProfile(profile: DavProfile, autoConnect: Boolean = true) {
        if (busy != null) return
        disconnect()
        requestedProfile = profile; profileRequest++
        if (autoConnect && (profile.username.isEmpty() || profile.password != null)) connect(profile.url, profile.username, profile.password.orEmpty(), profile.options)
    }
    fun newConnection() {
        if (busy != null) return
        disconnect(); hostKeyChallenge = null; requestedProfile = null; profileRequest++
    }

    private fun <T> work(label: String, action: suspend () -> T, done: (T) -> Unit) {
        if (busy != null) return
        listingRefresher.invalidate()
        busy = label; error = null; result = null; progress = 0
        job = viewModelScope.launch {
            try { val value = runDavTask { withContext(Dispatchers.IO) { action() } }; done(value) }
            catch (e: CancellationException) { result = appText("작업을 취소했습니다. 전송 중이었다면 대상에 일부 파일이 남았는지 확인해 주세요.") }
            catch (e: Exception) { if (e is SshHostKeyRequired) hostKeyChallenge = e else error = friendly(e) }
            finally { busy = null; job = null; pendingConnection = null; listingRefresher.drain() }
        }
    }
    fun testConnection(raw: String, username: String, password: String, options: Map<String, String> = emptyMap()) = attemptConnection(raw, username, password, options, DavConnectIntent.Test) {}
    fun connect(raw: String, username: String, password: String, options: Map<String, String> = emptyMap(), beforeOpen: suspend () -> Unit = {}) = attemptConnection(raw, username, password, options, DavConnectIntent.Connect, beforeOpen)
    private fun attemptConnection(raw: String, username: String, password: String, options: Map<String, String>, intent: DavConnectIntent, beforeOpen: suspend () -> Unit) {
        if (busy != null) return
        invalidateConnectionTest()
        lastAttemptWasTest = intent == DavConnectIntent.Test
        val connection = try { NetworkEndpoint.create(raw, username, password, options) } catch (e: Exception) { error = friendly(e); return }
        pendingConnection = connection
        work(if (intent == DavConnectIntent.Test) appText("네트워크 연결 테스트 중…") else appText("네트워크 연결 중…"), {
            runDavConnectFlow(intent, verify = { connection.list(connection.root) }, save = { beforeOpen() }, open = { list ->
                withContext(Dispatchers.Main.immediate) {
                    client = connection; path = listOf(connection.root); entries = list; selected = emptySet()
                }
            })
        }, { list ->
            if (intent == DavConnectIntent.Test) connectionTestResult = appText("연결 테스트 성공 · {0}개 항목을 확인했습니다. 입력값을 저장하지 않았습니다.", list.size)
        })
    }
    fun navigate(next: List<HttpUrl>) {
        val connection = client ?: return
        if (next.isEmpty()) return
        work(appText("폴더를 불러오는 중…"), { connection.list(next.last()) }, { list -> path = next; entries = list; selected = emptySet() })
    }
    fun toggle(item: DavItem) { if (busy == null) selected = if (item.url in selected) selected - item.url else selected + item.url }
    fun clearSelection() { if (busy == null) selected = emptySet() }
    fun dismissResult() { result = null; error = null }
    fun cancel() {
        // Mark the coroutine cancelled before closing the socket. Closing the socket
        // first can win the race and expose an IOException as an ordinary failure.
        job?.cancel()
        pendingConnection?.cancel()
        client?.cancel()
    }
    fun disconnect() { if (busy != null) return; listingRefresher.invalidate(); client = null; path = emptyList(); entries = emptyList(); selected = emptySet(); error = null; result = null; connectionTestResult = null; lastAttemptWasTest = false }
    fun upload(local: FilesModel) = uploadItems(local, local.selected.values.toList())
    internal fun uploadItems(local: FilesModel, sources: List<Doc>, destinationFolder: HttpUrl? = null) {
        if (busy != null || local.busy != null) return
        val destination = destinationFolder ?: path.lastOrNull() ?: return
        val connection = client ?: return
        if (sources.isEmpty()) return
        if (sources.any { it.dir }) { error = appText("네트워크 업로드는 파일만 지원합니다. 폴더 선택을 해제해 주세요."); return }
        if (sources.any { !it.canTransfer }) { error = appText("가상 문서는 원본 앱에서 파일로 내보낸 후 업로드해 주세요."); return }
        val visibleFolder = path.lastOrNull() ?: return
        work(appText("{0}{1}로 {2}개 업로드 중…", destination.host, destination.encodedPath, sources.size), {
            var completed = 0
            for (source in sources) {
                currentCoroutineContext().ensureActive()
                try {
                    val targetName = nameConflict.resolve(source.name, false, dropDavLocation(destination)) { connection.list(destination).map { it.name } }
                    val size = local.size(source.uri)
                    connection.upload(destination, targetName, size, { local.input(source.uri) }) { bytes ->
                        reportProgress(bytes)
                    }
                    completed++
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    throw IOException(appText("{0}개 업로드 완료. {1}: {2}", completed, source.name, friendly(e)) + if (e is DavNameConflictException || e is NameConflictCancelled) "" else appText("\n서버 응답을 확인하지 못했다면 원격 폴더에 일부 파일이 남았을 수 있습니다. 새로고침해 확인해 주세요."))
                }
            }
            completed to runCatching { connection.list(visibleFolder) }.getOrNull()
        }, { outcome -> local.clearTransferred(sources); selected = emptySet(); outcome.second?.let { entries = it }; result = appText("{0}개 업로드 완료. 원본은 유지됩니다.", outcome.first) + if (outcome.second == null) appText(" 목록은 새로고침해 주세요.") else "" })
    }
    fun download(local: FilesModel) = downloadItems(local, entries.filter { it.url in selected })
    fun downloadItem(local: FilesModel, item: DavItem) = downloadItems(local, listOf(item))
    internal val dragSession: Any? get() = client
    internal fun downloadItems(local: FilesModel, sources: List<DavItem>, destinationFolder: Doc? = null) {
        if (busy != null || local.busy != null) return
        val folder = destinationFolder ?: local.path.lastOrNull() ?: run { error = appText("반대편에서 대상 로컬 폴더를 먼저 열어 주세요."); return }
        if (!folder.canCreate) { error = appText("대상 폴더는 새 항목 생성을 지원하지 않습니다."); return }
        val destination = folder.uri
        val destinationLabel = local.path.joinToString(" / ") { it.name } + if (local.path.lastOrNull()?.uri != destination) " / " + folder.name else ""
        val connection = client ?: return
        if (sources.isEmpty()) return
        if (sources.any { it.directory }) { error = appText("네트워크 다운로드는 파일만 지원합니다. 폴더 선택을 해제해 주세요."); return }
        work(appText("{0}에 {1}개 다운로드 중…", folder.name, sources.size), {
            var completed = 0
            for (source in sources) {
                currentCoroutineContext().ensureActive()
                try {
                    val targetName = nameConflict.resolve(source.name, false, destinationLabel) { local.childNames(destination) }
                    local.receiveRemote(connection, source, destination, targetName) { bytes -> reportProgress(bytes) }; completed++
                }
                catch (e: Exception) { if (e is CancellationException) throw e; throw IOException(appText("{0}개 다운로드 완료. {1}: {2}", completed, source.name, friendly(e))) }
            }
            completed
        }, { count -> selected = selected - sources.map { it.url }.toSet(); local.load(); result = appText("{0}개 다운로드 완료. 원격 원본은 유지됩니다.", count) })
    }
    fun createFolder(name: String) {
        val connection = client ?: return
        val destination = path.lastOrNull() ?: return
        work(appText("원격 폴더 만드는 중…"), { connection.createFolder(destination, name); runCatching { connection.list(destination) }.getOrNull() }, { list -> list?.let { entries = it }; result = appText("원격 폴더를 만들었습니다.") + if (list == null) appText(" 목록은 새로고침해 주세요.") else "" })
    }
    private val lastProgress = java.util.concurrent.atomic.AtomicLong(0)
    private fun reportProgress(bytes: Long) {
        if (job?.isActive == false || Thread.currentThread().isInterrupted) throw CancellationException(appText("전송 취소"))
        val now = System.nanoTime()
        val previous = lastProgress.get()
        if (now - previous > 100_000_000 && lastProgress.compareAndSet(previous, now)) viewModelScope.launch { progress = bytes }
    }
    private fun friendly(e: Exception): String = when (e) {
        is javax.net.ssl.SSLException -> appText("서버 인증서를 확인할 수 없습니다. 서버의 인증서 설정을 확인해 주세요.")
        is java.net.UnknownHostException -> appText("서버 주소를 찾을 수 없습니다.")
        is java.net.SocketTimeoutException -> appText("서버 응답 시간이 초과되었습니다.")
        is java.net.SocketException -> appText("서버 연결이 끊어졌습니다. 네트워크를 확인하고 다시 시도해 주세요.")
        else -> e.message ?: appText("서버 작업을 완료하지 못했습니다.")
    }
    override fun onCleared() { zipViewer.dispose(); pendingConnection?.cancel(); client?.cancel(); super.onCleared() }
}
