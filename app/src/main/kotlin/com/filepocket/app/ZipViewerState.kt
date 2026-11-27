package com.filepocket.app

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.io.File

internal class ZipViewerState(private val scope: CoroutineScope, private val cache: File) {
    var name by mutableStateOf<String?>(null); private set
    var archive by mutableStateOf<ZipArchive?>(null); private set
    var folder by mutableStateOf(""); private set
    var loading by mutableStateOf(false); private set
    var extracting by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    var error by mutableStateOf<String?>(null); private set
    private var job: Job? = null
    private var generation = 0
    private var cancelRead: (() -> Unit)? = null
    fun open(filename: String, cancel: () -> Unit = {}, read: (File, () -> Unit) -> Unit) {
        close(); name = filename; loading = true
        val token = generation
        cancelRead = cancel
        job = scope.launch {
            var temp: File? = null
            try {
                val context = currentCoroutineContext()
                val result = withContext(Dispatchers.IO) {
                    temp = File.createTempFile("zip-preview-", ".zip", cache)
                    read(temp!!, { context.ensureActive() })
                    ZipArchive.read(temp!!) { context.ensureActive() }
                }
                if (token == generation) { archive = result; temp = null }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (token == generation) error = appText("ZIP을 열 수 없습니다. 암호화·손상 여부와 압축 방식을 확인해 주세요.\n{0}", e.message.orEmpty()) }
            finally { temp?.delete(); if (token == generation) { loading = false; cancelRead = null } }
        }
    }
    fun enter(path: String) { folder = path }
    fun up() { folder = folder.substringBeforeLast('/', "") }
    val visible get() = archive?.entries.orEmpty().filter { it.path.substringBeforeLast('/', "") == folder }
        .sortedWith(compareBy<ZipItem> { !it.directory }.thenBy { it.path.lowercase() })
    fun extract(work: (ZipArchive, () -> Unit) -> String) {
        val source = archive ?: return
        if (extracting) return
        extracting = true; error = null; message = appText("압축을 푸는 중…")
        job = scope.launch {
            try {
                val context = currentCoroutineContext()
                val result = withContext(Dispatchers.IO) { work(source) { context.ensureActive() } }
                message = appText("압축 풀기 완료: {0}", result)
            } catch (_: CancellationException) { message = appText("압축 풀기를 취소했습니다.") }
            catch (e: Exception) { error = e.message ?: appText("압축을 풀지 못했습니다."); message = null }
            finally { extracting = false }
        }
    }
    fun cancel() { job?.cancel() }
    fun close() {
        if (extracting) return
        generation++; job?.cancel(); cancelRead?.invoke(); cancelRead = null; job = null; archive?.file?.delete(); archive = null
        name = null; folder = ""; message = null; error = null; loading = false
    }
    fun dispose() { job?.cancel(); cancelRead?.invoke(); archive?.file?.delete() }
}
