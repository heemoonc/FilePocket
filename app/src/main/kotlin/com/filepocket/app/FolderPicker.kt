package com.filepocket.app

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable internal fun FolderPickerDialog(state: FolderPickerState, onSelected: (Uri) -> Unit) {
    if (!state.showing) return
    val context = LocalContext.current
    val viewport = LocalReaderViewport.current
    val requestAccess = LocalStorageAccess.current
    val locationsChanged = LocalStorageLocationsChanged.current
    var menu by remember { mutableStateOf(false) }
    val additionalStorage = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        data?.data?.let { uri ->
            try {
                val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                if (flags and Intent.FLAG_GRANT_READ_URI_PERMISSION == 0) throw SecurityException()
                context.contentResolver.takePersistableUriPermission(uri,
                    if (flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0)
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    else Intent.FLAG_GRANT_READ_URI_PERMISSION)
                locationsChanged(); state.refresh()
            } catch (failure: Exception) { state.reportError(FileErrors.message(failure)) }
        }
    }
    fun connectStorage() {
        try {
            additionalStorage.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
        } catch (_: Exception) { state.reportError(appText("이 기기에서 해당 화면을 열 수 없습니다.")) }
    }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && !state.loading) state.refresh()
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Dialog(onDismissRequest = { if (state.path.isEmpty()) state.close() else state.up() },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.widthIn(max = minOf(760.dp, viewport.width)).fillMaxWidth()
            .height(viewport.height * .92f).padding(12.dp)) {
            Surface(Modifier.fillMaxSize(), shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(appText("폴더 선택"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Box {
                            BrowserAction(appText("폴더 선택 메뉴"), BrowserSymbol.More) { menu = true }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem(text = { Text(appText("새로고침")) }, onClick = { menu = false; state.refresh() })
                                DropdownMenuItem(text = { Text(appText("추가 저장소 연결")) }, onClick = { menu = false; connectStorage() })
                                if (state.roots.any { it.requiresAccess }) DropdownMenuItem(text = { Text(appText("전체 파일 접근 허용")) }, onClick = { menu = false; requestAccess() })
                            }
                        }
                        BrowserAction(appText("폴더 선택 닫기"), BrowserSymbol.Close) { state.close() }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        BrowserAction(appText("상위 폴더"), BrowserSymbol.Up, enabled = state.path.isNotEmpty() && !state.loading) { state.up() }
                        Box(Modifier.weight(1f)) {
                            if (state.path.isEmpty()) Text(appText("저장소"), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge)
                            else BreadcrumbTrail(state.path.map { it.name }, enabled = !state.loading, homeLabel = appText("저장소"),
                                onHome = state::home, navigate = state::jump)
                        }
                    }
                    if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth()) else Spacer(Modifier.height(4.dp))
                    val showHidden = LocalFileDisplay.current.showHidden
                    val folders = state.entries.filter { state.path.isEmpty() || showHidden || !it.name.startsWith(".") }
                    LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.error?.let { error -> item(key = "error") {
                            Text(error, color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = state::retry) { Text(appText("다시 시도")) }
                        } }
                        if (state.current?.writable == false) item(key = "read-only") {
                            Text(appText("이 폴더에는 쓸 수 없습니다. 다른 폴더를 선택하세요."), style = MaterialTheme.typography.bodySmall)
                        }
                        if (!state.loading && folders.isEmpty()) item(key = "empty") {
                            Text(appText("하위 폴더가 없습니다."), Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        items(folders, key = { it.id }) { folder ->
                            Surface(onClick = { if (folder.requiresAccess) requestAccess() else state.enter(folder) },
                                enabled = !state.loading && (folder.readable || folder.requiresAccess),
                                color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.heightIn(min = 56.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    BrowserIcon(BrowserSymbol.Folder); Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(folder.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        if (folder.requiresAccess) Text(appText("전체 파일 접근 필요"), style = MaterialTheme.typography.bodySmall)
                                        else if (!folder.readable) Text(appText("접근 제한"), style = MaterialTheme.typography.bodySmall)
                                    }
                                    BrowserIcon(BrowserSymbol.ChevronRight)
                                }
                            }
                        }
                        if (state.path.isEmpty()) item(key = "connect-storage") {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TextButton(onClick = { connectStorage() }) { Text(appText("추가 저장소 연결")) }
                            Text(appText("새 접근 권한은 Android 시스템 화면에서 허용합니다."), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = state::close) { Text(appText("취소")) }
                        Spacer(Modifier.weight(1f))
                        Button(enabled = state.canSelect, onClick = {
                            state.selectedId()?.let { id -> state.close(); onSelected(Uri.parse(id)) }
                        }) { Text(appText("이 폴더 선택")) }
                    }
                }
            }
        }
    }
}
