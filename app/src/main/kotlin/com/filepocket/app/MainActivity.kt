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
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.semantics.*
import androidx.compose.ui.res.painterResource
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

private val categories = listOf("전체", "사진", "동영상", "음악", "문서", "APK", "기타")
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FilePocketTheme(window) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().consumeWindowInsets(WindowInsets.safeDrawing)) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        CompositionLocalProvider(LocalReaderViewport provides ReaderViewport(maxWidth, maxHeight)) {
                            AdaptiveFilePocket()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun FilePocket(model: FilesModel = viewModel(), other: FilesModel? = null, active: Boolean = true, activate: () -> Unit = {}, onFavorite: ((Doc) -> Unit)? = null, onConnected: () -> Unit = {}, remoteTarget: DavModel? = null) {
    val panelDraft = model.panelDraft
    var dialog by panelDraft.dialog
    var name by panelDraft.name
    var nameError by panelDraft.nameError
    var contextDoc by panelDraft.contextDoc
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val requestStorageAccess = LocalStorageAccess.current
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> uri?.let(model::extractZip) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result -> result.data?.let { data -> data.data?.let { model.connect(it, data.flags); onConnected() } } }
    val pick = { activate(); val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION); picker.launch(intent) }
    BackHandler(enabled = active && (searchOpen || model.query.isNotEmpty() || model.path.isNotEmpty() || model.canGoBack) && model.busy == null) { if (searchOpen || model.query.isNotEmpty()) { searchOpen = false; model.query = "" } else model.back() }
    val showHidden = LocalFileDisplay.current.showHidden
    val visible = remember(model.entries, model.query, model.category, model.sort, model.ascending, showHidden) {
        model.entries.filter { (showHidden || !it.name.startsWith(".")) && it.name.contains(model.query, true) && (model.category == "전체" || (!it.dir && FileRules.category(it.mime, it.name) == model.category)) }
            .sortedWith(fileComparator(model.sort, model.ascending, { it.dir }, { it.name }, { it.size }, { it.modified }))
    }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (remoteTarget != null && model.selected.isNotEmpty()) {
                Text("${model.path.lastOrNull()?.name.orEmpty()} → ${remoteTarget.path.lastOrNull()?.let { it.host + it.encodedPath } ?: "WebDAV에 먼저 연결해 주세요"}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                TextButton(enabled = model.busy == null && remoteTarget.busy == null && remoteTarget.connected && model.canCopySelection && model.selected.values.none { it.dir }, onClick = { activate(); remoteTarget.upload(model) }) { Text("선택 파일을 WebDAV에 업로드") }
            }
            if (other != null && model.selected.isNotEmpty() && model.path.isNotEmpty()) {
                Text("${model.path.last().name} → ${other.path.lastOrNull()?.name ?: "대상 폴더를 열어 주세요"}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Row { TextButton(onClick = { activate(); model.transferTo(other, false) }, enabled = other.canCreateHere && other.busy == null && model.canCopySelection) { Text("반대편에 복사") }; TextButton(onClick = { activate(); model.transferTo(other, true) }, enabled = other.canCreateHere && other.busy == null && model.canMoveSelection) { Text("반대편으로 이동") } }
            }
            if (model.selected.isNotEmpty() && (!model.canMoveSelection || !model.canDeleteSelection)) Text("일부 항목은 복사·이동·삭제를 지원하지 않습니다. 상세 정보에서 확인해 주세요.", style = MaterialTheme.typography.bodySmall)
            if (model.selected.isNotEmpty() && model.path.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(enabled = model.canCopySelection, onClick = { activate(); model.capture(false) }) { Text("복사") }; TextButton(enabled = model.canMoveSelection, onClick = { activate(); model.capture(true) }) { Text("이동") }; TextButton(enabled = remoteTarget?.busy == null && model.canDeleteSelection, onClick = { dialog = "삭제" }) { Text("삭제") }
            }
            if (model.clipboard.isNotEmpty()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${model.clipboard.size}개 ${if (model.moving) "이동" else "복사"} 대기", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { model.clearClipboard() }) { Text("취소") }
                if (model.path.isNotEmpty()) TextButton(onClick = { activate(); model.paste() }, enabled = model.busy == null && model.canCreateHere) { Text("여기에 붙여넣기") }
            }
        }
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PaneRestoreAction(0)
                BrowserAction("뒤로", BrowserSymbol.Back, enabled = model.busy == null && model.canGoBack) { activate(); model.goBack() }
                BrowserAction("앞으로", BrowserSymbol.Forward, enabled = model.busy == null && model.canGoForward) { activate(); model.goForward() }
                BrowserAction("상위 폴더", BrowserSymbol.Up, enabled = model.busy == null && model.path.isNotEmpty()) { activate(); if (model.path.size > 1) model.up() else model.home() }
                if (model.path.isNotEmpty()) BrowserAction(if (searchOpen || model.query.isNotEmpty()) "검색 닫기" else "검색", BrowserSymbol.Search) { activate(); if (searchOpen || model.query.isNotEmpty()) { searchOpen = false; model.query = "" } else searchOpen = true }
                BrowserAction("파일 메뉴", BrowserSymbol.More, enabled = remoteTarget?.busy == null) { activate(); dialog = "메뉴" }
                Spacer(Modifier.weight(1f))
                PaneRestoreAction(1)
            }
            if (model.path.isEmpty()) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Text("저장소", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (!model.broadAccess) {
                            Text("내부 저장소 전체를 탐색하려면 파일 접근을 허용해 주세요.", Modifier.padding(vertical = 8.dp))
                            Button(onClick = requestStorageAccess) { Text("전체 파일 접근 허용") }
                        } else Text("탐색할 저장소를 선택하세요.", Modifier.padding(vertical = 8.dp))
                        TextButton(onClick = { dialog = "폴더 추가 안내" }) { Text("폴더 선택으로 연결") }
                    }
                    items(model.locations, key = { it.uri.toString() }) { location ->
                        Card(Modifier.fillMaxWidth().clickable(enabled = model.busy == null) {
                            activate(); if (location.available) model.openRoot(location.uri) else requestStorageAccess()
                        }) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                FileGlyph(true); Spacer(Modifier.width(12.dp))
                                Column { Text(location.label, color = MaterialTheme.colorScheme.primary)
                                    if (!location.available) Text("전체 파일 접근 필요", style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                }
            } else {
                if (!model.canCreateHere) Text("이 폴더는 새 파일·폴더 생성을 지원하지 않습니다.", style = MaterialTheme.typography.bodySmall)
                if (searchOpen || model.query.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    CompactSearch(value = model.query, onValueChange = { model.query = it }, modifier = Modifier.weight(1f))
                    BrowserAction("검색 닫기", BrowserSymbol.Close) { model.query = ""; searchOpen = false }
                }
                BreadcrumbTrail(model.path.map { it.name }, enabled = model.busy == null, homeLabel = "저장소",
                    onHome = { activate(); model.home() }, navigate = { index -> activate(); model.jumpTo(index) })
                val sortLabel = listOf("이름", "수정일", "크기").getOrElse(model.sort) { "이름" } + if (model.ascending) " ↑" else " ↓"
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val count: @Composable (Modifier) -> Unit = { modifier ->
                        Text(if (model.selected.isEmpty()) "${visible.size}개" else "${model.selected.size}개 선택됨",
                            modifier, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val actions: @Composable () -> Unit = {
                    TextButton(enabled = model.busy == null, colors = ButtonDefaults.textButtonColors(contentColor = if (model.category == "전체") MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary), contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "필터"; stateDescription = model.category },
                        onClick = { activate(); dialog = "필터" }) {
                        BrowserIcon(BrowserSymbol.Filter)
                        Spacer(Modifier.width(4.dp))
                        Text(if (model.category == "전체") "필터" else model.category, maxLines = 1)
                    }
                    TextButton(enabled = model.busy == null, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "정렬 변경"; stateDescription = sortLabel },
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        onClick = { activate(); dialog = "정렬 변경" }) {
                        BrowserIcon(BrowserSymbol.Sort)
                        Spacer(Modifier.width(4.dp))
                        Text(sortLabel, maxLines = 1)
                    }
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        BrowserAction("보기 모드", if (model.largeIcons) BrowserSymbol.Grid else BrowserSymbol.List, enabled = model.busy == null) { activate(); dialog = "보기 모드" }
                    }
                    TextButton(colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), onClick = { activate(); model.selectAll(visible) }) { Text(if (model.selected.isEmpty()) "전체 선택" else "선택 해제") }
                    }
                    if (maxWidth >= 360.dp) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        count(Modifier.weight(1f)); actions()
                    } else Column {
                        count(Modifier.padding(vertical = 4.dp))
                        FlowRow(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) { actions() }
                    }
                }
                val renderFile: @Composable (Doc) -> Unit = { d ->
                    LocalFileCard(model, d, model.largeIcons, activate) { action ->
                        contextDoc = d
                        if (action == "항목 이름 변경") { name = d.name; nameError = false }
                        dialog = action
                    }
                }
                if (visible.isEmpty()) Text(if (model.entries.isEmpty()) "폴더가 비어 있어요" else "조건에 맞는 파일이 없어요", Modifier.weight(1f).padding(24.dp))
                else if (model.largeIcons) LazyVerticalGrid(columns = GridCells.Adaptive(144.dp),
                    modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    gridItems(visible, key = { it.uri.toString() }) { renderFile(it) }
                } else LazyColumn(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
                    items(visible, key = { it.uri.toString() }) { renderFile(it) }
                }
            }
        }
    }
    ZipViewer(model.zipViewer, model.path.lastOrNull()?.takeIf { it.canCreate }?.let { "기기 / " + model.path.joinToString(" / ") { part -> part.name } },
        extractHere = { model.path.lastOrNull()?.let { model.extractZip(it.uri) } }, pickDestination = { zipPicker.launch(null) })
    TextViewer(model.textViewer, external = { model.viewedDocument?.let(model::openExternal) })
    if (model.busy != null) AlertDialog(onDismissRequest = {}, title = { Text(model.busy!!) }, text = { LinearProgressIndicator(Modifier.fillMaxWidth()) }, confirmButton = {})
    model.error?.let { AlertDialog(onDismissRequest = { model.error = null }, title = { Text("작업을 완료하지 못했어요") }, text = { Text(it) }, confirmButton = { TextButton(onClick = { model.error = null }) { Text("확인") } }, dismissButton = { if (model.path.isNotEmpty()) TextButton(onClick = { model.error = null; model.load() }) { Text("현재 폴더 새로고침") } }) }
    model.notice?.let { AlertDialog(onDismissRequest = { model.notice = null }, text = { Text(it) }, confirmButton = { TextButton(onClick = { model.notice = null }) { Text("확인") } }) }
    when (dialog) {
        "폴더 추가 안내" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text("기기 폴더 추가") }, text = { Text("시스템 화면에서 사용할 폴더를 선택하고 접근을 허용합니다. 선택한 폴더가 내 위치에 추가되며, 그 안의 파일을 관리할 수 있습니다.") }, confirmButton = { TextButton(onClick = { dialog = null; pick() }) { Text("폴더 선택") } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text("취소") } })
        "필터" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text("필터") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { categories.forEach { category -> BrowserChoice(category, model.category == category) { model.category = category; dialog = null } } } }, confirmButton = {})
        "메뉴" -> { val options = mutableListOf("기기 폴더 추가"); if (model.path.isNotEmpty()) options.addAll(listOf("새 폴더", "필터", "정렬 변경", "새로고침")); if (model.canDisconnect) options.add("폴더 연결 해제"); if (onFavorite != null && model.path.isNotEmpty()) options.add("현재 폴더 즐겨찾기"); if (model.selected.isNotEmpty()) { options.addAll(listOf("복사", "이동")); if (model.selected.size == 1) options.addAll(listOf("이름 변경", "상세 정보")); options.add("삭제") }; AlertDialog(onDismissRequest = { dialog = null }, title = { Text("파일 작업") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { options.forEach { option -> TextButton(enabled = when (option) { "새 폴더" -> model.canCreateHere; "복사" -> model.canCopySelection; "이동" -> model.canMoveSelection; "삭제" -> model.canDeleteSelection; "이름 변경" -> model.canRenameSelection; else -> true }, onClick = { dialog = null; when (option) { "기기 폴더 추가" -> dialog = "폴더 추가 안내"; "새로고침" -> model.load(); "현재 폴더 즐겨찾기" -> onFavorite?.invoke(model.path.last()); "복사" -> model.capture(false); "이동" -> model.capture(true); "새 폴더" -> { name = ""; nameError = false; dialog = option }; "이름 변경" -> { name = model.selected.values.first().name; nameError = false; dialog = option }; else -> dialog = option } }, modifier = Modifier.fillMaxWidth()) { Text(option) } } } }, confirmButton = {}) }
        "새 폴더", "이름 변경", "항목 이름 변경" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text(if (dialog == "항목 이름 변경") "이름 변경" else dialog!!) }, text = { OutlinedTextField(value = name, onValueChange = { name = it; nameError = false }, singleLine = true, label = { Text(if (dialog == "새 폴더") "폴더 이름" else "새 이름") }, isError = nameError, supportingText = { if (nameError) Text("올바른 파일 이름을 입력해 주세요.") }) }, confirmButton = { TextButton(onClick = { val value = name.trim(); if (!FileRules.validName(value)) nameError = true else { if (dialog == "새 폴더") model.create(value) else model.rename(if (dialog == "항목 이름 변경") contextDoc!! else model.selected.values.first(), value); dialog = null } }) { Text("저장") } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text("취소") } })
        "정렬 변경" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text("정렬") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("폴더를 먼저 표시합니다.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf("이름", "수정일", "크기").forEachIndexed { i, label ->
                BrowserChoice(label, model.sort == i) { model.sort = i }
            }
            HorizontalDivider()
            listOf(true to "오름차순", false to "내림차순").forEach { (up, label) ->
                BrowserChoice(label, model.ascending == up) { model.ascending = up }
            }
        } }, confirmButton = { TextButton(onClick = { dialog = null }) { Text("완료") } })
        "보기 모드" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text("보기 모드") }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            listOf(false to "리스트", true to "큰 아이콘 · 썸네일").forEach { (grid, label) ->
                BrowserChoice(label, model.largeIcons == grid) { model.largeIcons = grid; dialog = null }
            }
        } }, confirmButton = { TextButton(onClick = { dialog = null }) { Text("닫기") } })
        "상세 정보", "항목 상세 정보" -> { val d = if (dialog == "항목 상세 정보") contextDoc!! else model.selected.values.first(); AlertDialog(onDismissRequest = { dialog = null }, title = { Text(d.name) }, text = { Text("종류: ${if (d.dir) "폴더" else d.mime}\n크기: ${if (d.dir) "하위 파일 크기 미집계" else Formatter.formatFileSize(model.getApplication(), d.size)}\n수정: ${if (d.modified > 0) SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(d.modified) else "정보 없음"}\n가능한 작업: ${d.capabilities.summary(d.dir)}") }, confirmButton = { TextButton(onClick = { dialog = null }) { Text("확인") } }) }
        "삭제", "항목 삭제", "폴더 연결 해제" -> { val singleItem = dialog == "항목 삭제"; val deleting = dialog != "폴더 연결 해제"; AlertDialog(onDismissRequest = { dialog = null }, title = { Text(if (singleItem) "${contextDoc!!.name} 항목을 삭제할까요?" else if (deleting) "${model.selected.size}개 항목을 삭제할까요?" else "폴더 연결을 해제할까요?") }, text = { Text(if (deleting) "폴더 안의 파일도 함께 삭제됩니다. 휴지통으로 이동하지 않으며 복구할 수 없습니다." else "파일은 그대로 유지되고 앱의 접근 권한만 해제됩니다.") }, confirmButton = { TextButton(onClick = { dialog = null; if (singleItem) model.deleteItem(contextDoc!!) else if (deleting) model.delete() else { model.disconnect(); onConnected() } }) { Text(if (deleting) "삭제" else "연결 해제") } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text("취소") } }) }
    }
}


private data class Favorite(val uri: String, val name: String)

@Composable private fun AdaptiveFilePocket() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val dualPane = maxWidth >= 900.dp
    var navigationOpen by remember { mutableStateOf(false) }
    val left: FilesModel = viewModel(key = "left")
    val right: FilesModel = viewModel(key = "right")
    val davLeft: DavModel = viewModel(key = "dav-left")
    val davRight: DavModel = viewModel(key = "dav-right")
    val profiles: DavProfilesModel = viewModel(key = "dav-profiles")
    val context = androidx.compose.ui.platform.LocalContext.current
    val requestStorageAccess = rememberStorageAccessRequest { left.refreshRoots(); right.refreshRoots() }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { left.refreshRoots(); right.refreshRoots() }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val prefs = remember { context.getSharedPreferences("favorites", android.content.Context.MODE_PRIVATE) }
    var favorites by remember {
        mutableStateOf<List<Favorite>>(try { val arr = JSONArray(prefs.getString("folders", "[]")); (0 until arr.length()).map { i -> val item = arr.getJSONObject(i); Favorite(item.getString("uri"), item.getString("name")) } } catch (_: Exception) { emptyList() })
    }
    fun save(items: List<Favorite>) {
        favorites = items
        val arr = JSONArray(); items.forEach { item -> arr.put(org.json.JSONObject().put("uri", item.uri).put("name", item.name)) }
        prefs.edit().putString("folders", arr.toString()).apply()
    }
    var panes by rememberSaveable(stateSaver = listSaver(save = { it.saved() }, restore = { PaneLayout.restore(it) })) { mutableStateOf(PaneLayout()) }
    val active = panes.active
    val layoutPrefs = remember { context.getSharedPreferences("layout", android.content.Context.MODE_PRIVATE) }
    var showSidebar by rememberSaveable { mutableStateOf(!layoutPrefs.getBoolean("compact", false)) }
    var savedOpen by rememberSaveable { mutableStateOf(layoutPrefs.getBoolean("savedOpen", true)) }
    var rootsOpen by rememberSaveable { mutableStateOf(layoutPrefs.getBoolean("rootsOpen", true)) }
    var favoritesOpen by rememberSaveable { mutableStateOf(layoutPrefs.getBoolean("favoritesOpen", true)) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val leftCollapsed = panes.collapsed == 0 || (!dualPane && active != 0)
    val rightCollapsed = panes.collapsed == 1 || (!dualPane && active != 1)
    val showPaneBorders = !leftCollapsed && !rightCollapsed
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    fun sidebar(expanded: Boolean) { showSidebar = expanded; layoutPrefs.edit().putBoolean("compact", !expanded).apply() }
    val filePrefs = remember { context.getSharedPreferences("files", android.content.Context.MODE_PRIVATE) }
    var showHidden by remember { mutableStateOf(filePrefs.getBoolean("showHidden", true)) }
    val display = FileDisplayOptions(showHidden) { showHidden = it; filePrefs.edit().putBoolean("showHidden", it).apply() }
    if (settingsOpen) AppSettingsDialog(profiles = profiles, onDismiss = { settingsOpen = false }, onRootsChanged = { left.refreshRoots(); right.refreshRoots() }, display = display, operationsBusy = left.busy != null || right.busy != null || davLeft.busy != null || davRight.busy != null)
    var remoteLeft by rememberSaveable { mutableStateOf(false) }
    var remoteRight by rememberSaveable { mutableStateOf(false) }
    val focused = if (active == 0) left else right
    val focusedRemote = if (active == 0) davLeft else davRight
    val canSwitch = focused.busy == null && focusedRemote.busy == null
    profiles.error?.let { message -> AlertDialog(onDismissRequest = { profiles.dismissError() }, title = { Text("연결 저장 안내") }, text = { Text(message) }, confirmButton = { TextButton(onClick = { profiles.dismissError() }) { Text("확인") } }) }
    CompositionLocalProvider(LocalFileDisplay provides display, LocalStorageAccess provides requestStorageAccess) {
    val navigation: @Composable (Boolean) -> Unit = { compact ->
        Column(Modifier.width(if (compact) 72.dp else 224.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp)) {
            Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                if (compact) IconButton(onClick = { if (dualPane) sidebar(true) else navigationOpen = true }, modifier = Modifier.size(48.dp).semantics { contentDescription = "파일포켓 사이드바 펼치기" }) {
                    Image(painterResource(R.drawable.ic_launcher), contentDescription = null, modifier = Modifier.size(32.dp))
                } else {
                    Image(painterResource(R.drawable.ic_launcher), contentDescription = null, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("파일포켓", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    BrowserAction("사이드바 축소", BrowserSymbol.Collapse) { if (dualPane) sidebar(false) else navigationOpen = false }
                }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!dualPane && compact) item(key = "pane-switcher") {
                    for (index in 0..1) Surface(onClick = {
                        focusManager.clearFocus(force = true)
                        panes = if (panes.collapsed == index) panes.restorePane(index) else panes.activate(index)
                    }, shape = RoundedCornerShape(8.dp), color = if (active == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(48.dp).semantics { selected = active == index; contentDescription = if (index == 0) "첫 번째 창으로 전환" else "두 번째 창으로 전환" }) {
                        Box(contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.titleMedium) }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                }

                if (compact) {
                    item(key = "compact-webdav") {
                        val shortcuts = listOf(
                            LocationShortcut("current-dav", "WebDAV 보기", BrowserSymbol.Cloud, selected = if (active == 0) remoteLeft else remoteRight, enabled = canSwitch) { navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true },
                            LocationShortcut("new-dav", "새 WebDAV 연결", BrowserSymbol.Cloud, enabled = canSwitch) { focusedRemote.newConnection(); navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true },
                        ) + profiles.profiles.map { saved ->
                            LocationShortcut("dav-" + saved.id, saved.name, BrowserSymbol.Cloud, selected = (if (active == 0) remoteLeft else remoteRight) && focusedRemote.requestedProfile?.id == saved.id, enabled = canSwitch && !profiles.busy) {
                                navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true
                                focusedRemote.openProfile(saved)
                            }
                        }
                        CompactLocations("WebDAV", BrowserSymbol.Cloud, shortcuts)
                    }
                    item(key = "compact-device") {
                        val shortcuts = listOf(LocationShortcut("current-local", "저장소 보기", BrowserSymbol.Home, enabled = canSwitch) { navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false; focused.home() }) + left.locations.map { location ->
                            LocationShortcut("root-" + location.uri, location.label + if (!location.available) " · 권한 필요" else "", BrowserSymbol.Folder, enabled = canSwitch) {
                                if (location.available) {
                                    navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                                    focused.openRoot(location.uri)
                                } else requestStorageAccess()
                            }
                        }
                        CompactLocations("저장소", BrowserSymbol.Home, shortcuts)
                    }
                    item(key = "compact-favorites") {
                        CompactLocations("즐겨찾기", BrowserSymbol.Star, favorites.map { favorite ->
                            LocationShortcut("fav-" + favorite.uri, favorite.name, BrowserSymbol.Star, selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrent(Uri.parse(favorite.uri)), enabled = canSwitch) {
                                navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                                if (focused.needsBroadAccess(Uri.parse(favorite.uri))) requestStorageAccess() else focused.openFavorite(Uri.parse(favorite.uri))
                            }
                        })
                    }
                } else {
                item(key = "navigation") {
                    SidebarPlace("WebDAV 연결", BrowserSymbol.Cloud, selected = if (active == 0) remoteLeft else remoteRight, enabled = canSwitch, compact = compact) { navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true }
                    SidebarPlace("홈", BrowserSymbol.Home, selected = !(if (active == 0) remoteLeft else remoteRight) && focused.path.isEmpty(), enabled = canSwitch, compact = compact) { navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false; focused.home() }
                }
                if (profiles.profiles.isNotEmpty()) {
                    item(key = "saved-dav-heading") { SidebarSection("저장한 WebDAV", BrowserSymbol.Cloud, savedOpen, compact) { savedOpen = !savedOpen; layoutPrefs.edit().putBoolean("savedOpen", savedOpen).apply() } }
                    if (savedOpen) items(profiles.profiles, key = { "dav-" + it.id }) { saved ->
                        SidebarPlace(saved.name, BrowserSymbol.Cloud, selected = (if (active == 0) remoteLeft else remoteRight) && focusedRemote.requestedProfile?.id == saved.id, enabled = canSwitch && !profiles.busy, compact = compact) {
                            navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true
                            focusedRemote.openProfile(saved)
                        }
                    }
                }
                item(key = "device-heading") { SidebarSection("저장소", BrowserSymbol.Home, rootsOpen, compact) { rootsOpen = !rootsOpen; layoutPrefs.edit().putBoolean("rootsOpen", rootsOpen).apply() } }
                if (rootsOpen) items(left.locations, key = { "root-" + it.uri.toString() }) { location ->
                    SidebarPlace(location.label + if (!location.available) " · 권한 필요" else "", BrowserSymbol.Folder,
                        selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrentRoot(location.uri), enabled = canSwitch, compact = compact) {
                        if (location.available) {
                            navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                            focused.openRoot(location.uri)
                        } else requestStorageAccess()
                    }
                }
                item(key = "favorites-heading") { SidebarSection("즐겨찾기", BrowserSymbol.Star, favoritesOpen, compact) { favoritesOpen = !favoritesOpen; layoutPrefs.edit().putBoolean("favoritesOpen", favoritesOpen).apply() } }
                if (favoritesOpen) {
                    if (favorites.isEmpty() && !compact) item(key = "favorites-empty") { Text("폴더 메뉴에서 추가하세요", Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(favorites, key = { "fav-" + it.uri }) { favorite ->
                        val selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrent(Uri.parse(favorite.uri))
                        Surface(onClick = {
                            navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                            if (focused.needsBroadAccess(Uri.parse(favorite.uri))) requestStorageAccess() else focused.openFavorite(Uri.parse(favorite.uri))
                        }, enabled = canSwitch, shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().semantics { this.selected = selected; contentDescription = favorite.name }) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                BrowserIcon(BrowserSymbol.Star)
                                Spacer(Modifier.width(12.dp))
                                Text(favorite.name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BrowserAction("${favorite.name} 즐겨찾기 제거", BrowserSymbol.Close) { save(favorites.filterNot { it.uri == favorite.uri }) }
                            }
                        }
                    }
                }
                }
            }
            HorizontalDivider()
            SidebarPlace("설정", BrowserSymbol.Settings, selected = settingsOpen, enabled = true, compact = compact, modifier = Modifier.padding(vertical = 8.dp)) { navigationOpen = false; settingsOpen = true }
        }
    }
    if (!dualPane && navigationOpen) androidx.compose.ui.window.Dialog(onDismissRequest = { navigationOpen = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 224.dp).fillMaxWidth(.92f).fillMaxHeight(.9f), shape = RoundedCornerShape(16.dp)) { navigation(false) }
    }
    Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        navigation(!dualPane || !showSidebar)
        val addFavorite: (Doc) -> Unit = { doc -> if (favorites.none { left.sameLocation(Uri.parse(it.uri), doc.uri) }) save(favorites + Favorite(doc.uri.toString(), doc.name)) }
        Box(Modifier.weight(1f).fillMaxHeight().padding(end = 12.dp)) {
        val hiddenRestore = panes.collapsed?.takeIf { dualPane }?.let { hidden -> HiddenPaneRestore(hidden) {
            focusManager.clearFocus(force = true)
            panes = panes.restorePane(hidden)
        } }
        CompositionLocalProvider(LocalPaneRestore provides hiddenRestore) {
        Row(Modifier.fillMaxSize()) {
        RetainedPane(visible = !leftCollapsed) {
        Box(Modifier.fillMaxSize().clipToBounds().then(if (showPaneBorders) Modifier.border(if (active == 0) 2.dp else 1.dp, if (active == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) else Modifier).activateOnTouch { panes = panes.activate(0) }.semantics { selected = active == 0; stateDescription = if (active == 0) "선택된 창" else "선택되지 않은 창" }) {
            if (remoteLeft) WebDavPanel(model = davLeft, active = active == 0, activate = { panes = panes.activate(0) }, onClose = { remoteLeft = false }, localTarget = if (remoteRight) null else right, profiles = profiles) else FilePocket(model = left, other = if (remoteRight) null else right, active = active == 0, activate = { panes = panes.activate(0) }, onFavorite = addFavorite, onConnected = { left.refreshRoots(); right.refreshRoots() }, remoteTarget = if (remoteRight) davRight else null)
        }
        }
        Spacer(Modifier.width(if (dualPane && panes.collapsed == null) 24.dp else 0.dp))
        RetainedPane(visible = !rightCollapsed) {
        Box(Modifier.fillMaxSize().clipToBounds().then(if (showPaneBorders) Modifier.border(if (active == 1) 2.dp else 1.dp, if (active == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) else Modifier).activateOnTouch { panes = panes.activate(1) }.semantics { selected = active == 1; stateDescription = if (active == 1) "선택된 창" else "선택되지 않은 창" }) {
            if (remoteRight) WebDavPanel(model = davRight, active = active == 1, activate = { panes = panes.activate(1) }, onClose = { remoteRight = false }, localTarget = if (remoteLeft) null else left, profiles = profiles) else FilePocket(model = right, other = if (remoteLeft) null else left, active = active == 1, activate = { panes = panes.activate(1) }, onFavorite = addFavorite, onConnected = { left.refreshRoots(); right.refreshRoots() }, remoteTarget = if (remoteLeft) davLeft else null)
        }
        }
        }
        if (dualPane && panes.collapsed == null) PaneControls(panes, left.busy != null || davLeft.busy != null, right.busy != null || davRight.busy != null, collapse = { index ->
            focusManager.clearFocus(force = true)
            val busy = if (index == 0) left.busy != null || davLeft.busy != null else right.busy != null || davRight.busy != null
            panes = panes.collapse(index, busy)
        }, restore = { index ->
            focusManager.clearFocus(force = true)
            panes = panes.restorePane(index)
        }, modifier = Modifier.align(when (panes.collapsed) {
            0 -> Alignment.CenterStart
            1 -> Alignment.CenterEnd
            else -> Alignment.Center
        }))
        }
        }
    }
    }
}

}
