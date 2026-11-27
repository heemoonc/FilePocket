package com.filepocket.app

import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyListState
import kotlinx.coroutines.*

/** Owned by a pane ViewModel: resize keeps the document, scroll and controls in memory. */
internal class TextViewerState(private val scope: CoroutineScope) {
    var name by mutableStateOf<String?>(null); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var text by mutableStateOf<String?>(null); private set
    var blocks by mutableStateOf<List<MarkdownBlock>>(emptyList()); private set
    var sourceChunks by mutableStateOf<List<String>>(emptyList()); private set
    var encoding by mutableStateOf("자동"); private set
    var detectedEncoding by mutableStateOf(""); private set
    var previewNotice by mutableStateOf<String?>(null); private set
    var preview by mutableStateOf(true)
    var fontSize by mutableIntStateOf(16)
    private var previewScroll = LazyListState()
    private var sourceScroll = LazyListState()
    val scroll: LazyListState get() = if (preview) previewScroll else sourceScroll
    private fun resetScroll() { previewScroll = LazyListState(); sourceScroll = LazyListState() }
    private var bytes: ByteArray? = null
    private var job: Job? = null
    private var cancelRead: (() -> Unit)? = null
    private var generation = 0
    fun open(filename: String, cancel: () -> Unit = {}, read: () -> ByteArray) {
        close(); name = filename; preview = TextDocument.markdown(filename); resetScroll()
        cancelRead = cancel
        val token = generation
        loading = true
        job = scope.launch {
            try {
                val data = withContext(Dispatchers.IO) { read() }
                if (token == generation) { bytes = data; decode(token) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (token == generation) error = e.message ?: appText("문서를 읽을 수 없습니다.") }
            finally { if (token == generation) { loading = false; cancelRead = null } }
        }
    }
    fun changeEncoding(value: String) {
        if (loading || bytes == null) return
        encoding = value; detectedEncoding = ""; previewNotice = null; text = null; error = null; resetScroll()
        val token = generation
        loading = true
        job = scope.launch { try { decode(token) } finally { if (token == generation) loading = false } }
    }
    private suspend fun decode(token: Int) {
        try {
            val data = bytes ?: return
            val requested = encoding
            val filename = name.orEmpty()
            val result = withContext(Dispatchers.Default) {
                val decoded = TextDocument.decode(data, requested)
                val parsed = if (TextDocument.markdown(filename)) runCatching { MarkdownBlocks.parse(decoded.text) } else Result.success(emptyList())
                Triple(decoded, parsed, TextDocument.chunks(decoded.text))
            }
            if (token == generation) { text = result.first.text; detectedEncoding = result.first.encoding; blocks = result.second.getOrDefault(emptyList()); sourceChunks = result.third; error = null
                previewNotice = result.second.exceptionOrNull()?.message
                if (previewNotice != null) preview = false }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { if (token == generation) error = e.message ?: appText("문서를 읽을 수 없습니다.") }
    }
    fun close() {
        generation++; job?.cancel(); cancelRead?.invoke(); cancelRead = null; job = null
        name = null; bytes = null; text = null; blocks = emptyList(); sourceChunks = emptyList()
        loading = false; error = null; encoding = "자동"; detectedEncoding = ""; previewNotice = null
    }
}
