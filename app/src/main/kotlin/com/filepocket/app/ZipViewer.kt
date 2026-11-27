package com.filepocket.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun ZipViewer(state: ZipViewerState, destination: String?, extractHere: () -> Unit, pickDestination: () -> Unit) {
    val filename = state.name ?: return
    val viewport = LocalReaderViewport.current
    var choose by remember(filename) { mutableStateOf(false) }
    Dialog(onDismissRequest = { if (!state.extracting) { if (state.folder.isNotEmpty()) state.up() else state.close() } },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.widthIn(max = minOf(900.dp, viewport.width)).fillMaxWidth().height(viewport.height * .96f).padding(12.dp)) {
            Surface(Modifier.fillMaxSize(), shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(filename, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BrowserAction(appText("ZIP 닫기"), BrowserSymbol.Close, enabled = !state.extracting) { state.close() }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrowserAction(appText("ZIP 상위 폴더"), BrowserSymbol.Up, enabled = state.folder.isNotEmpty() && !state.extracting) { state.up() }
                        Text(if (state.folder.isEmpty()) appText("ZIP 내부") else state.folder, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(appText("{0}개", state.visible.size), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    when {
                        state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(); Text(appText("ZIP 내용을 읽는 중…"), Modifier.padding(16.dp)) } }
                        state.archive != null -> LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                            if (state.visible.isEmpty()) item { Text(appText("빈 폴더입니다."), Modifier.padding(16.dp)) }
                            items(state.visible, key = { it.path }) { item ->
                                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(enabled = item.directory && !state.extracting) { state.enter(item.path) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    FileGlyph(item.directory, item.path.substringAfterLast('/'))
                                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                        Text(item.path.substringAfterLast('/'), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(if (item.directory) appText("폴더") else zipSize(item.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (item.directory) BrowserIcon(BrowserSymbol.ChevronRight)
                                }
                            }
                        }
                        else -> Spacer(Modifier.weight(1f))
                    }
                    state.error?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
                    state.message?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium) }
                    if (state.extracting) LinearProgressIndicator(Modifier.fillMaxWidth())
                    HorizontalDivider()
                    FlowRow(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.extracting) TextButton(onClick = state::cancel, modifier = Modifier.heightIn(min = 48.dp)) { Text(appText("압축 풀기 취소")) }
                        else Button(enabled = state.archive != null && !state.loading, onClick = { choose = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text(appText("압축 풀기")) }
                    }
                }
            }
        }
    }
    if (choose) AlertDialog(onDismissRequest = { choose = false }, title = { Text(appText("압축을 풀 위치")) },
        text = { Text(appText("ZIP 전체를 새 폴더에 풉니다. 같은 이름의 폴더가 있으면 번호를 붙입니다.\n\n저장 위치: {0}", destination ?: appText("다른 위치를 선택해 주세요"))) },
        confirmButton = { TextButton(onClick = { choose = false; pickDestination() }) { Text(appText("다른 위치 선택")) } },
        dismissButton = { TextButton(enabled = destination != null, onClick = { choose = false; extractHere() }) { Text(appText("이 폴더에 풀기")) } })
}

private fun zipSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> "%.1f GiB".format(bytes / (1024.0 * 1024 * 1024))
    bytes >= 1024L * 1024 -> "%.1f MiB".format(bytes / (1024.0 * 1024))
    bytes >= 1024 -> "%.1f KiB".format(bytes / 1024.0)
    else -> "${bytes} B"
}
