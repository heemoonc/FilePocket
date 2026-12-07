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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.ui.draw.clip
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
    private var usbLaunchId by mutableStateOf(0)
    private fun isUsbStorageLaunch(intent: Intent): Boolean {
        if (intent.action != android.hardware.usb.UsbManager.ACTION_USB_DEVICE_ATTACHED) return false
        val device = androidx.core.content.IntentCompat.getParcelableExtra(intent,
            android.hardware.usb.UsbManager.EXTRA_DEVICE, android.hardware.usb.UsbDevice::class.java) ?: return false
        return UsbStorageDevices.matches(device.deviceClass,
            (0 until device.interfaceCount).map { device.getInterface(it).interfaceClass })
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isUsbStorageLaunch(intent)) usbLaunchId++
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("usbLaunchId", usbLaunchId)
        super.onSaveInstanceState(outState)
    }

    override fun attachBaseContext(base: Context) {
        val language = AppLanguage.resolve(base.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("language", null),
            android.content.res.Resources.getSystem().configuration.locales[0]?.language)
        AppText.language = language
        val locale = Locale.forLanguageTag(language.code)
        Locale.setDefault(locale)
        val configuration = android.content.res.Configuration(base.resources.configuration).apply {
            setLocales(android.os.LocaleList(locale))
        }
        super.attachBaseContext(base.createConfigurationContext(configuration))
    }
    internal fun changeLanguage(language: AppLanguage?) {
        val preferences = getSharedPreferences("appearance", Context.MODE_PRIVATE)
        if (preferences.getString("language", null) == language?.code) return
        preferences.edit().apply {
            if (language == null) remove("language") else putString("language", language.code)
        }.apply()
        AppText.language = AppLanguage.resolve(language?.code,
            android.content.res.Resources.getSystem().configuration.locales[0]?.language)
        // Recreate the UI while preserving pane ViewModels and their navigation/viewer state.
        recreate()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        usbLaunchId = savedInstanceState?.getInt("usbLaunchId") ?: if (isUsbStorageLaunch(intent)) 1 else 0
        enableEdgeToEdge()
        setContent {
            FilePocketTheme(window) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().consumeWindowInsets(WindowInsets.safeDrawing)) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        CompositionLocalProvider(LocalReaderViewport provides ReaderViewport(maxWidth, maxHeight)) {
                            AdaptiveFilePocket(usbLaunchId)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun FilePocket(home: HomeDestinations, model: FilesModel = viewModel(), other: FilesModel? = null, active: Boolean = true, activate: () -> Unit = {}, onFavorite: ((Doc) -> Unit)? = null, onConnected: () -> Unit = {}, remoteTarget: DavModel? = null) {
    val phoneNavigation = LocalPhoneNavigation.current
    val compactPhone = phoneNavigation != null
    val displayMode = model.viewMode.displayed(compactPhone)
    val paneGutter = if (compactPhone) 8.dp else 12.dp
    ObserveFolderChanges(model)
    val panelDraft = model.panelDraft
    var dialog by panelDraft.dialog
    var name by panelDraft.name
    var nameError by panelDraft.nameError
    var contextDoc by panelDraft.contextDoc
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val requestStorageAccess = LocalStorageAccess.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result -> result.data?.let { data -> data.data?.let { model.connect(it, data.flags); onConnected() } } }
    val pick = { activate(); val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION); picker.launch(intent) }
    BackHandler(enabled = active && phoneNavigation?.expanded != true && (searchOpen || model.query.isNotEmpty() || model.path.isNotEmpty() || model.canGoBack) && model.busy == null) { if (searchOpen || model.query.isNotEmpty()) { searchOpen = false; model.query = "" } else model.back() }
    val showHidden = LocalFileDisplay.current.showHidden
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val visible = remember(model.entries, model.query, model.category, model.sort, model.ascending, showHidden) {
        model.entries.filter { (showHidden || !it.name.startsWith(".")) && it.name.contains(model.query, true) && (model.category == "전체" || (!it.dir && FileRules.category(it.mime, it.name) == model.category)) }
            .sortedWith(fileComparator(model.sort, model.ascending, { it.dir }, { it.name }, { it.size }, { it.modified }))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // Restore occupies a 48dp button plus a 1dp divider and symmetric 8dp insets.
    val restoreWidth = if (LocalPaneRestore.current != null) 65.dp else 0.dp
    val contentWidth = maxWidth - paneGutter * 2
    val gridColumns = if (compactPhone) PhoneGalleryPolicy.columns(contentWidth.value) else FileGridLayout.columns(contentWidth.value)
    val toolbar = if (compactPhone) PhoneGalleryPolicy.toolbar(contentWidth.value, model.path.isNotEmpty())
        else NavigationToolbar.forWidth((contentWidth - restoreWidth).value, model.path.isNotEmpty())
    val toggleSearch = {
        activate()
        if (searchOpen || model.query.isNotEmpty()) { searchOpen = false; model.query = "" } else searchOpen = true
    }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, contentWindowInsets = WindowInsets(0, 0, 0, 0), bottomBar = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            if (remoteTarget != null && model.selected.isNotEmpty()) {
                Text("${model.path.lastOrNull()?.name.orEmpty()} → ${remoteTarget.path.lastOrNull()?.let { it.host + it.encodedPath } ?: appText("서버에 먼저 연결해 주세요")}", style = MaterialTheme.typography.bodySmall, maxLines = 2)
                TextButton(enabled = model.busy == null && remoteTarget.busy == null && remoteTarget.connected && model.canCopySelection && model.selected.values.none { it.dir }, onClick = { activate(); remoteTarget.upload(model) }) { Text(appText("선택 파일을 서버에 업로드")) }
            }
            if (other != null && model.selected.isNotEmpty() && model.path.isNotEmpty()) {
                Text("${model.path.last().name} → ${other.path.lastOrNull()?.name ?: appText("대상 폴더를 열어 주세요")}", style = MaterialTheme.typography.bodySmall, maxLines = 1)
                Row { TextButton(onClick = { activate(); model.transferTo(other, false) }, enabled = other.canCreateHere && other.busy == null && model.canCopySelection) { Text(appText("반대편에 복사")) }; TextButton(onClick = { activate(); model.transferTo(other, true) }, enabled = other.canCreateHere && other.busy == null && model.canMoveSelection) { Text(appText("반대편으로 이동")) } }
            }
            if (model.selected.isNotEmpty() && (!model.canMoveSelection || !model.canDeleteSelection)) Text(appText("일부 항목은 복사·이동·삭제를 지원하지 않습니다. 상세 정보에서 확인해 주세요."), style = MaterialTheme.typography.bodySmall)
            if (model.selected.isNotEmpty() && model.path.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(enabled = model.busy == null && model.canCopySelection, onClick = { activate(); model.capture(false) }) { Text(appText("복사")) }; TextButton(enabled = model.busy == null && model.canMoveSelection, onClick = { activate(); model.capture(true) }) { Text(appText("이동")) }; TextButton(enabled = model.busy == null && remoteTarget?.busy == null && model.canDeleteSelection, onClick = { dialog = "삭제" }) { Text(appText("삭제")) }
            }
            if (model.clipboard.isNotEmpty()) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(appText("{0}개 {1} 대기", model.clipboard.size, if (model.moving) appText("이동") else appText("복사")), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(model.clipboard.firstOrNull()?.name.orEmpty(), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(enabled = !model.transferQueue.running, onClick = { model.clearClipboard() }) { Text(appText("취소")) }
                if (model.path.isNotEmpty()) TextButton(onClick = { activate(); model.paste() }, enabled = model.busy == null && other?.busy == null && !model.transferQueue.running && model.canCreateHere) { Text(appText("여기에 붙여넣기")) }
            }
        }
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = paneGutter)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                PaneRestoreAction(0)
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    if (phoneNavigation != null) {
                        BrowserAction(appText("탐색 메뉴 열기"), BrowserSymbol.Menu, onClick = phoneNavigation.open)
                        Text(if (model.path.isEmpty()) appText("홈") else model.collection?.let { appText(it.label) } ?: model.path.last().name,
                            Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    for (command in toolbar.visible) when (command) {
                        NavigationCommand.BACK -> BrowserAction(appText("뒤로"), BrowserSymbol.Back, enabled = model.busy == null && model.canGoBack) { activate(); model.goBack() }
                        NavigationCommand.FORWARD -> BrowserAction(appText("앞으로"), BrowserSymbol.Forward, enabled = model.busy == null && model.canGoForward) { activate(); model.goForward() }
                        NavigationCommand.UP -> BrowserAction(appText("상위 폴더"), BrowserSymbol.Up, enabled = model.busy == null && model.path.isNotEmpty()) { activate(); if (model.path.size > 1) model.up() else model.home() }
                        NavigationCommand.SEARCH -> BrowserAction(if (searchOpen || model.query.isNotEmpty()) appText("검색 닫기") else appText("검색"), BrowserSymbol.Search, onClick = toggleSearch)
                        NavigationCommand.REFRESH -> BrowserAction(appText("새로고침"), BrowserSymbol.Refresh, enabled = model.busy == null && !model.refreshing) { activate(); model.refresh(manual = true) }
                    }
                    if (!compactPhone) Spacer(Modifier.weight(1f))
                    BrowserAction(appText("파일 메뉴"), BrowserSymbol.More, enabled = model.busy == null && remoteTarget?.busy == null) { activate(); dialog = "메뉴" }
                }
                PaneRestoreAction(1)
            }
            FolderLoadingIndicator(model.navigating || model.refreshing)
            if (model.path.isEmpty()) {
                HomePanel(home, model.broadAccess, requestStorageAccess,
                    addFolder = { activate(); dialog = "폴더 추가 안내" })
            } else {
                if (!model.canCreateHere && model.collection == null) Text(appText("이 폴더는 새 파일·폴더 생성을 지원하지 않습니다."), style = MaterialTheme.typography.bodySmall)
                if (searchOpen || model.query.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    CompactSearch(value = model.query, onValueChange = { model.query = it }, modifier = Modifier.weight(1f))
                    BrowserAction(appText("검색 닫기"), BrowserSymbol.Close) { model.query = ""; searchOpen = false }
                }
                BreadcrumbTrail(model.path.map { if (model.collection != null) appText(model.collection!!.label) else it.name }, enabled = model.busy == null, homeLabel = appText("저장소"),
                    onHome = { activate(); model.home() }, navigate = { index -> activate(); model.jumpTo(index) })
                val sortLabel = listOf(appText("이름"), appText("수정일"), appText("크기")).getOrElse(model.sort) { appText("이름") } + if (model.ascending) " ↑" else " ↓"
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val count: @Composable (Modifier) -> Unit = { modifier ->
                        Text(if (model.selected.isEmpty()) appText("{0}개", visible.size) else appText("{0}개 선택됨", model.selected.size),
                            modifier, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    val actions: @Composable () -> Unit = {
                    TextButton(enabled = model.busy == null, colors = ButtonDefaults.textButtonColors(contentColor = if (model.category == "전체") MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary), contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = appText("필터"); stateDescription = appText(model.category) },
                        onClick = { activate(); dialog = "필터" }) {
                        BrowserIcon(BrowserSymbol.Filter)
                        Spacer(Modifier.width(4.dp))
                        Text(if (model.category == "전체") appText("필터") else appText(model.category), maxLines = 1)
                    }
                    TextButton(enabled = model.busy == null, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = appText("정렬 변경"); stateDescription = sortLabel },
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        onClick = { activate(); dialog = "정렬 변경" }) {
                        BrowserIcon(BrowserSymbol.Sort)
                        Spacer(Modifier.width(4.dp))
                        Text(sortLabel, maxLines = 1)
                    }
                    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                        val nextMode = displayMode.next(compactPhone)
                        val currentLabel = appText("현재 보기: {0}", appText(displayMode.label))
                        val label = appText("{0} 보기로 전환", appText(nextMode.label))
                        TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("$currentLabel\n$label") } }, state = rememberTooltipState()) {
                            IconButton(enabled = model.busy == null, onClick = { activate(); model.viewMode = displayMode.next(compactPhone) },
                                modifier = Modifier.size(48.dp).semantics { contentDescription = label; stateDescription = appText(displayMode.label) }) {
                                BrowserIcon(when (displayMode) {
                                    FileViewMode.LIST -> BrowserSymbol.List
                                    FileViewMode.GRID -> BrowserSymbol.Grid
                                    FileViewMode.DETAILS -> BrowserSymbol.Details
                                })
                            }
                        }
                    }
                    TextButton(enabled = model.busy == null, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), onClick = { activate(); model.selectAll(visible) }) { Text(if (model.selected.isEmpty()) appText("전체 선택") else appText("선택 해제")) }
                    }
                    if (compactPhone) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        count(Modifier.weight(1f))
                        CompositionLocalProvider(LocalContentColor provides if (model.category == "전체") MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary) {
                            BrowserAction(appText("필터") + ": " + appText(model.category), BrowserSymbol.Filter, enabled = model.busy == null) { activate(); dialog = "필터" }
                        }
                        IconButton(enabled = model.busy == null, onClick = { activate(); dialog = "정렬 변경" },
                            modifier = Modifier.size(48.dp).semantics { contentDescription = appText("정렬 변경"); stateDescription = sortLabel }) {
                            Row(verticalAlignment = Alignment.CenterVertically) { BrowserIcon(BrowserSymbol.Sort); Text(if (model.ascending) "↑" else "↓", style = MaterialTheme.typography.labelSmall) }
                        }
                        val nextMode = displayMode.next(compactPhone)
                        BrowserAction(appText("현재 보기: {0}", appText(displayMode.label)) + ". " + appText("{0} 보기로 전환", appText(nextMode.label)),
                            when (displayMode) { FileViewMode.LIST -> BrowserSymbol.List; FileViewMode.GRID -> BrowserSymbol.Grid; FileViewMode.DETAILS -> BrowserSymbol.Details }, enabled = model.busy == null) { activate(); model.viewMode = nextMode }
                        BrowserAction(if (model.selected.isEmpty()) appText("전체 선택") else appText("선택 해제"), BrowserSymbol.SelectAll, enabled = model.busy == null) { activate(); model.selectAll(visible) }
                    } else if (maxWidth >= 360.dp) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        count(Modifier.weight(1f)); actions()
                    } else Column {
                        count(Modifier.padding(vertical = 4.dp))
                        FlowRow(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.Center) { actions() }
                    }
                }
                if (displayMode == FileViewMode.DETAILS && visible.isNotEmpty()) FileDetailsHeader()
                val renderFile: @Composable (Doc) -> Unit = { d ->
                    LocalFileCard(model, d, displayMode, activate) { action ->
                        contextDoc = d
                        if (action == "항목 이름 변경") { name = d.name; nameError = false }
                        dialog = action
                    }
                }
                if (visible.isEmpty()) Text(if (model.entries.isEmpty()) appText("폴더가 비어 있어요") else appText("조건에 맞는 파일이 없어요"), Modifier.weight(1f).dragAutoScroll { }.padding(24.dp))
                else if (displayMode == FileViewMode.GRID) LazyVerticalGrid(columns = GridCells.Fixed(gridColumns),
                    state = gridState, modifier = Modifier.weight(1f).dragAutoScroll { gridState.scrollBy(it) }, horizontalArrangement = Arrangement.spacedBy((if (compactPhone) PhoneGalleryPolicy.GAP_DP else FileGridLayout.GAP_DP).dp), verticalArrangement = Arrangement.spacedBy(if (compactPhone) 6.dp else 8.dp)) {
                    gridItems(visible, key = { it.uri.toString() }) { renderFile(it) }
                } else LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f).dragAutoScroll { listState.scrollBy(it) }) {
                    items(visible, key = { it.uri.toString() }) { renderFile(it) }
                }
            }
        }
    }
    ZipViewer(model.zipViewer, model.path.lastOrNull()?.takeIf { it.canCreate }?.let { appText("기기 / ") + model.path.joinToString(" / ") { part -> part.name } },
        extractHere = { model.path.lastOrNull()?.let { model.extractZip(it.uri) } }, pickDestination = { model.folderPicker.open(model.path.lastOrNull()?.uri?.toString()) })
    FolderPickerDialog(model.folderPicker, model::extractZip)
    TextViewer(model.textViewer, external = { model.viewedDocument?.let(model::openExternal) })
    if (model.busy != null && !model.navigating) AlertDialog(onDismissRequest = {}, title = { Text(model.busy!!) }, text = { LinearProgressIndicator(Modifier.fillMaxWidth()) }, confirmButton = {})
    model.error?.let { AlertDialog(onDismissRequest = { model.error = null }, title = { Text(appText("작업을 완료하지 못했어요")) }, text = { Text(it) }, confirmButton = { TextButton(onClick = { model.error = null }) { Text(appText("확인")) } }, dismissButton = { if (model.path.isNotEmpty()) TextButton(onClick = { model.error = null; model.refresh(manual = true) }) { Text(appText("현재 폴더 새로고침")) } }) }
    model.notice?.let { AlertDialog(onDismissRequest = { model.notice = null }, text = { Text(it) }, confirmButton = { TextButton(onClick = { model.notice = null }) { Text(appText("확인")) } }) }
    when (dialog) {
        "폴더 추가 안내" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text(appText("추가 저장소 연결")) }, text = { Text(appText("추가 접근 권한이나 다른 문서 저장소를 연결할 때 Android 시스템 화면을 사용합니다. 일반 폴더 탐색과 압축 해제 위치 선택은 앱 안에서 처리합니다.")) }, confirmButton = { TextButton(onClick = { dialog = null; pick() }) { Text(appText("시스템에서 접근 허용")) } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text(appText("취소")) } })
        "필터" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text(appText("필터")) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) { categories.forEach { category -> BrowserChoice(appText(category), model.category == category) { model.category = category; dialog = null } } } }, confirmButton = {})
        "메뉴" -> {
            val options = toolbar.overflow.map { it.label }.toMutableList()
            options.add("추가 저장소 연결")
            if (model.path.isNotEmpty()) options.addAll(listOf("새 폴더", "필터", "정렬 변경", "새로고침"))
            if (model.canDisconnect) options.add("폴더 연결 해제")
            if (onFavorite != null && model.path.isNotEmpty() && model.collection == null) options.add("현재 폴더 즐겨찾기")
            if (model.selected.isNotEmpty()) {
                options.addAll(listOf("복사", "이동"))
                if (model.selected.size == 1) options.addAll(listOf("이름 변경", "상세 정보"))
                options.add("삭제")
            }
            AlertDialog(onDismissRequest = { dialog = null }, title = { Text(appText("파일 작업")) }, text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.distinct().forEach { option ->
                        TextButton(enabled = when (option) {
                            "뒤로" -> model.busy == null && model.canGoBack
                            "앞으로" -> model.busy == null && model.canGoForward
                            "상위 폴더" -> model.busy == null && model.path.isNotEmpty()
                            "새로고침" -> model.busy == null && !model.refreshing
                            "새 폴더" -> model.canCreateHere
                            "복사" -> model.canCopySelection
                            "이동" -> model.canMoveSelection
                            "삭제" -> model.canDeleteSelection
                            "이름 변경" -> model.canRenameSelection
                            else -> true
                        }, onClick = {
                            dialog = null
                            when (option) {
                                "뒤로" -> { activate(); model.goBack() }
                                "앞으로" -> { activate(); model.goForward() }
                                "상위 폴더" -> { activate(); if (model.path.size > 1) model.up() else model.home() }
                                "검색" -> toggleSearch()
                                "추가 저장소 연결" -> dialog = "폴더 추가 안내"
                                "새로고침" -> model.refresh(manual = true)
                                "현재 폴더 즐겨찾기" -> onFavorite?.invoke(model.path.last())
                                "복사" -> model.capture(false)
                                "이동" -> model.capture(true)
                                "새 폴더" -> { name = ""; nameError = false; dialog = option }
                                "이름 변경" -> { name = model.selected.values.first().name; nameError = false; dialog = option }
                                else -> dialog = option
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(appText(option)) }
                    }
                }
            }, confirmButton = {})
        }
        "새 폴더", "이름 변경", "항목 이름 변경" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text(if (dialog == "항목 이름 변경") appText("이름 변경") else appText(dialog!!)) }, text = { OutlinedTextField(value = name, onValueChange = { name = it; nameError = false }, singleLine = true, label = { Text(if (dialog == "새 폴더") appText("폴더 이름") else appText("새 이름")) }, isError = nameError, supportingText = { if (nameError) Text(appText("올바른 파일 이름을 입력해 주세요.")) }) }, confirmButton = { TextButton(onClick = { val value = name.trim(); if (!FileRules.validName(value)) nameError = true else { if (dialog == "새 폴더") model.create(value) else model.rename(if (dialog == "항목 이름 변경") contextDoc!! else model.selected.values.first(), value); dialog = null } }) { Text(appText("저장")) } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text(appText("취소")) } })
        "정렬 변경" -> AlertDialog(onDismissRequest = { dialog = null }, title = { Text(appText("정렬")) }, text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(appText("폴더를 먼저 표시합니다."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf(appText("이름"), appText("수정일"), appText("크기")).forEachIndexed { i, label ->
                BrowserChoice(label, model.sort == i) { model.sort = i }
            }
            HorizontalDivider()
            listOf(true to appText("오름차순"), false to appText("내림차순")).forEach { (up, label) ->
                BrowserChoice(label, model.ascending == up) { model.ascending = up }
            }
        } }, confirmButton = { TextButton(onClick = { dialog = null }) { Text(appText("완료")) } })
        "상세 정보", "항목 상세 정보" -> { val d = if (dialog == "항목 상세 정보") contextDoc!! else model.selected.values.first(); AlertDialog(onDismissRequest = { dialog = null }, title = { Text(d.name) }, text = { Text(appText("종류: {0}\n크기: {1}\n수정: {2}\n가능한 작업: {3}", if (d.dir) appText("폴더") else d.mime, if (d.dir) appText("하위 파일 크기 미집계") else Formatter.formatFileSize(model.getApplication(), d.size), if (d.modified > 0) SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(d.modified) else appText("정보 없음"), d.capabilities.summary(d.dir))) }, confirmButton = { TextButton(onClick = { dialog = null }) { Text(appText("확인")) } }) }
        "삭제", "항목 삭제", "폴더 연결 해제" -> { val singleItem = dialog == "항목 삭제"; val deleting = dialog != "폴더 연결 해제"; AlertDialog(onDismissRequest = { dialog = null }, title = { Text(if (singleItem) appText("{0} 항목을 삭제할까요?", contextDoc!!.name) else if (deleting) appText("{0}개 항목을 삭제할까요?", model.selected.size) else appText("폴더 연결을 해제할까요?")) }, text = { Text(if (deleting) appText("폴더 안의 파일도 함께 삭제됩니다. 휴지통으로 이동하지 않으며 복구할 수 없습니다.") else appText("파일은 그대로 유지되고 앱의 접근 권한만 해제됩니다.")) }, confirmButton = { TextButton(onClick = { dialog = null; if (singleItem) model.deleteItem(contextDoc!!) else if (deleting) model.delete() else { model.disconnect(); onConnected() } }) { Text(if (deleting) appText("삭제") else appText("연결 해제")) } }, dismissButton = { TextButton(onClick = { dialog = null }) { Text(appText("취소")) } }) }
    }
    }
}


private data class Favorite(val uri: String, val name: String)

@Composable private fun filePaneModel(pane: String): FilesModel {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as Application
    val factory = remember(app, pane) {
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == FilesModel::class.java)
                return modelClass.cast(FilesModel(app).apply { bindDisplayPreferences(pane) })!!
            }
        }
    }
    return viewModel(key = pane, factory = factory)
}

@Composable private fun AdaptiveFilePocket(usbLaunchId: Int) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val dualPane = maxWidth >= 900.dp
    val compactWindow = PhoneGalleryPolicy.compact(maxWidth.value)
    var navigationOpen by remember { mutableStateOf(false) }
    val left = filePaneModel("left")
    val right = filePaneModel("right")
    right.shareTransfersWith(left)
    val davLeft: DavModel = viewModel(key = "dav-left")
    val davRight: DavModel = viewModel(key = "dav-right")
    listOf(left.nameConflict, right.nameConflict, davLeft.nameConflict, davRight.nameConflict).forEach { NameConflictDialog(it) }
    val profiles: DavProfilesModel = viewModel(key = "dav-profiles")
    ObserveStorageChanges {
        left.storageChanged(); right.storageChanged()
        davLeft.storageChanged(); davRight.storageChanged()
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val requestStorageAccess = rememberStorageAccessRequest { left.refreshRoots(); right.refreshRoots() }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                left.storageChanged(); right.storageChanged()
                davLeft.storageChanged(); davRight.storageChanged()
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    val prefs = remember { context.getSharedPreferences("favorites", android.content.Context.MODE_PRIVATE) }
    var favorites by remember {
        mutableStateOf<List<Favorite>>(try { val arr = JSONArray(prefs.getString("folders", "[]")); (0 until arr.length()).map { i -> val item = arr.getJSONObject(i); Favorite(item.getString("uri"), item.getString("name")) } } catch (_: Exception) { emptyList() })
    }
    var removingFavoriteUri by rememberSaveable { mutableStateOf<String?>(null) }
    var removingFavoriteName by rememberSaveable { mutableStateOf("") }
    fun save(items: List<Favorite>) {
        favorites = items
        val arr = JSONArray(); items.forEach { item -> arr.put(org.json.JSONObject().put("uri", item.uri).put("name", item.name)) }
        prefs.edit().putString("folders", arr.toString()).apply()
    }
    val layoutPrefs = remember { context.getSharedPreferences("layout", android.content.Context.MODE_PRIVATE) }
    val persistentLayout = remember(layoutPrefs) { browserPreferences(layoutPrefs) }
    var panes by rememberSaveable(stateSaver = listSaver(save = { it.saved() }, restore = { PaneLayout.restore(it) })) { mutableStateOf(persistentLayout.layout()) }
    SideEffect { persistentLayout.saveLayout(panes) }
    val active = panes.active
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
    val dragState = remember { PaneDragState() }
    val dropConfirmation = remember { DropConfirmation<PendingPaneDrop>() }
    val canDragBetweenPanes = dualPane && showPaneBorders && !settingsOpen
    fun acceptsDrop(side: Int, payload: PaneDragPayload, folder: PaneDropFolder?): Boolean {
        if (!canDragBetweenPanes || left.transferQueue.running ||
            listOf(left.busy, right.busy, davLeft.busy, davRight.busy).any { it != null } ||
            left.zipViewer.extracting || right.zipViewer.extracting || davLeft.zipViewer.extracting || davRight.zipViewer.extracting) return false
        val remote = if (side == 0) remoteLeft else remoteRight
        val local = if (side == 0) left else right
        val dav = if (side == 0) davLeft else davRight
        val localFolder = (folder as? PaneDropFolder.Local)?.takeIf {
            it.model === local && it.parent == local.path.lastOrNull()?.uri && local.entries.any { doc -> doc.uri == it.doc.uri }
        }?.doc
        if (folder is PaneDropFolder.Local && (remote || localFolder == null)) return false
        if (folder is PaneDropFolder.Remote && (!remote || folder.model !== dav || folder.parent != dav.path.lastOrNull() || dav.entries.none { it.url == folder.item.url && it.directory })) return false
        val writable = localFolder?.canCreate ?: local.canCreateHere
        return when (payload) {
            is PaneDragPayload.Local -> if (remote) dav.connected && payload.items.none { it.dir || !it.canTransfer }
                else local !== payload.model && writable && payload.items.all { it.canTransfer } &&
                    payload.items.none { source -> source.dir && (local.path.any { local.sameLocation(source.uri, it.uri) } || localFolder?.let { local.sameLocation(source.uri, it.uri) } == true) }
            is PaneDragPayload.Remote -> !remote && writable && payload.model.dragSession === payload.session && payload.items.none { it.directory }
        }
    }
    fun dropInto(side: Int, payload: PaneDragPayload, folder: PaneDropFolder?) {
        if (!acceptsDrop(side, payload, folder)) return
        val local = if (side == 0) left else right
        val dav = if (side == 0) davLeft else davRight
        val remote = if (side == 0) remoteLeft else remoteRight
        val localFolder = (folder as? PaneDropFolder.Local)?.doc
        val remoteFolder = (folder as? PaneDropFolder.Remote)?.item?.url
        val parent: Any = if (remote) dav.path.lastOrNull() ?: return else local.path.lastOrNull()?.uri ?: return
        val sourceLabel = when (payload) {
            is PaneDragPayload.Local -> appText("기기 / ") + payload.model.path.joinToString(" / ") { it.name }
            is PaneDragPayload.Remote -> payload.model.path.lastOrNull()?.let(::dropDavLocation).orEmpty()
        }
        val destinationLabel = if (remote) dropDavLocation(remoteFolder ?: dav.path.last())
            else appText("기기 / ") + local.path.joinToString(" / ") { it.name } + (localFolder?.let { " / " + it.name } ?: "")
        dropConfirmation.propose(PendingPaneDrop(side, payload, folder, remote, parent, if (remote) dav.dragSession else null, sourceLabel, destinationLabel))
    }
    fun dropStillValid(request: PendingPaneDrop): Boolean {
        val remote = if (request.side == 0) remoteLeft else remoteRight
        val local = if (request.side == 0) left else right
        val dav = if (request.side == 0) davLeft else davRight
        return remote == request.remote && request.parent == (if (remote) dav.path.lastOrNull() else local.path.lastOrNull()?.uri) &&
            (!remote || dav.dragSession === request.destinationSession) && acceptsDrop(request.side, request.payload, request.folder)
    }
    dropConfirmation.pending?.let { request ->
        val valid = dropStillValid(request)
        val names = when (val payload = request.payload) {
            is PaneDragPayload.Local -> payload.items.map { it.name }
            is PaneDragPayload.Remote -> payload.items.map { it.name }
        }
        AlertDialog(onDismissRequest = { dropConfirmation.dismiss(request) },
            title = { Text(appText("복사 확인")) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(appText("{0}개 항목을 복사할까요?", request.payload.count))
                Text(names.take(3).joinToString("\n"), maxLines = 6, overflow = TextOverflow.Ellipsis)
                if (names.size > 3) Text(appText("외 {0}개", names.size - 3), style = MaterialTheme.typography.bodySmall)
                Text(appText("원본 위치"), style = MaterialTheme.typography.labelLarge)
                Text(request.sourceLabel, style = MaterialTheme.typography.bodySmall)
                Text(appText("복사할 위치"), style = MaterialTheme.typography.labelLarge)
                Text(request.destinationLabel, style = MaterialTheme.typography.bodySmall)
                Text(appText("원본은 유지됩니다."), style = MaterialTheme.typography.bodySmall)
                if (!valid) Text(appText("대상 위치가 변경되었습니다. 창을 다시 확인한 후 드래그해 주세요."), color = MaterialTheme.colorScheme.error)
            } },
            confirmButton = { TextButton(enabled = valid, onClick = {
                dropConfirmation.confirm(request, allowed = { dropStillValid(request) }) { approved ->
                    val local = if (approved.side == 0) left else right
                    val dav = if (approved.side == 0) davLeft else davRight
                    val localFolder = (approved.folder as? PaneDropFolder.Local)?.doc
                    val remoteFolder = (approved.folder as? PaneDropFolder.Remote)?.item?.url
                    when (val payload = approved.payload) {
                        is PaneDragPayload.Local -> if (approved.remote) dav.uploadItems(payload.model, payload.items, remoteFolder) else payload.model.transferItemsTo(local, payload.items, false, localFolder)
                        is PaneDragPayload.Remote -> payload.model.downloadItems(local, payload.items, localFolder)
                    }
                }
            }) { Text(appText("복사")) } },
            dismissButton = { TextButton(onClick = { dropConfirmation.dismiss(request) }) { Text(appText("취소")) } })
    }

    fun dropDestination(side: Int): String {
        val remote = if (side == 0) remoteLeft else remoteRight
        return if (remote) (if (side == 0) davLeft else davRight).path.lastOrNull()?.encodedPath ?: appText("서버에 먼저 연결해 주세요")
        else (if (side == 0) left else right).path.lastOrNull()?.name ?: appText("대상 폴더를 열어 주세요")
    }
    LaunchedEffect(canDragBetweenPanes) { if (!canDragBetweenPanes) dragState.cancel() }
    val focused = if (active == 0) left else right
    val focusedRemote = if (active == 0) davLeft else davRight
    val canSwitch = focused.busy == null && focusedRemote.busy == null
    var handledUsbLaunchId by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(usbLaunchId) {
        if (usbLaunchId == 0 || handledUsbLaunchId == usbLaunchId) return@LaunchedEffect
        handledUsbLaunchId = usbLaunchId
        left.storageChanged(); right.storageChanged()
        davLeft.storageChanged(); davRight.storageChanged()
        // Android does not expose a reliable USB-device-to-mounted-volume mapping.
        // Show the available destinations instead of guessing a drive or disrupting a running task.
        if (canSwitch && !settingsOpen && !focused.zipViewer.extracting && !focusedRemote.zipViewer.extracting) {
            navigationOpen = false
            if (active == 0) remoteLeft = false else remoteRight = false
            focused.home()
        }
    }

    fun homeDestinations(index: Int): HomeDestinations {
        val local = if (index == 0) left else right
        val remote = if (index == 0) davLeft else davRight
        val enabled = local.busy == null && remote.busy == null
        fun showRemote() {
            panes = panes.activate(index)
            if (index == 0) remoteLeft = true else remoteRight = true
        }
        val storage = local.locations.filterNot { it.network }.map { location ->
            LocationShortcut("root-" + location.uri, location.label + if (!location.available) appText(" · 권한 필요") else "",
                BrowserSymbol.Folder, enabled = enabled) {
                panes = panes.activate(index)
                if (location.available) local.openRoot(location.uri) else requestStorageAccess()
            }
        }
        val webdav = profiles.profiles.map { saved ->
            LocationShortcut("dav-" + saved.id, saved.name + " · " + NetworkProtocol.of(saved.url).label, BrowserSymbol.Cloud, enabled = enabled && !profiles.busy) {
                showRemote(); remote.openProfile(saved)
            }
        }.toMutableList()
        webdav.addAll(local.locations.filter { it.network }.map { location ->
            LocationShortcut("cloud-" + location.uri, location.label, BrowserSymbol.Cloud, enabled = enabled) {
                panes = panes.activate(index)
                if (index == 0) remoteLeft = false else remoteRight = false
                local.openRoot(location.uri)
            }
        })
        if (remote.connected && profiles.profiles.none { it.id == remote.requestedProfile?.id }) {
            webdav.add(0, LocationShortcut("connected-dav", remote.path.first().host, BrowserSymbol.Cloud,
                enabled = enabled) { showRemote() })
        }
        val favoritePlaces = favorites.map { favorite ->
            LocationShortcut("favorite-" + favorite.uri, favorite.name, BrowserSymbol.Star, enabled = enabled) {
                panes = panes.activate(index)
                val uri = Uri.parse(favorite.uri)
                if (local.needsBroadAccess(uri)) requestStorageAccess() else local.openFavorite(uri)
            }
        }
        val collections = AndroidCollection.entries.map { kind ->
            LocationShortcut("android-" + kind.name, appText(kind.label), kind.symbol, enabled = enabled) {
                panes = panes.activate(index)
                if (index == 0) remoteLeft = false else remoteRight = false
                if (local.broadAccess) local.openCollection(kind) else requestStorageAccess()
            }
        }
        return HomeDestinations(storage + collections, webdav, favoritePlaces, enabled) {
            showRemote(); remote.newConnection()
        }
    }
    profiles.error?.let { message -> AlertDialog(onDismissRequest = { profiles.dismissError() }, title = { Text(appText("연결 저장 안내")) }, text = { Text(message) }, confirmButton = { TextButton(onClick = { profiles.dismissError() }) { Text(appText("확인")) } }) }
    removingFavoriteUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { removingFavoriteUri = null },
            title = { Text(appText("즐겨찾기 제거")) },
            text = { Text(appText("‘{0}’ 즐겨찾기를 제거할까요? 파일과 폴더는 삭제되지 않습니다.", removingFavoriteName)) },
            confirmButton = { TextButton(onClick = {
                save(favorites.filterNot { it.uri == uri })
                removingFavoriteUri = null
            }) { Text(appText("제거")) } },
            dismissButton = { TextButton(onClick = { removingFavoriteUri = null }) { Text(appText("취소")) } },
        )
    }
    CompositionLocalProvider(LocalPhoneNavigation provides if (compactWindow) PhoneNavigation(navigationOpen) { navigationOpen = true } else null,
        LocalFileDisplay provides display, LocalStorageAccess provides requestStorageAccess,
        LocalStorageLocationsChanged provides { left.refreshRoots(); right.refreshRoots() }) {
    fun addStorage() {
        navigationOpen = false
        if (active == 0) remoteLeft = false else remoteRight = false
        focused.panelDraft.dialog.value = "폴더 추가 안내"
    }
    fun addNetwork() {
        if (!canSwitch || profiles.busy) return
        navigationOpen = false
        if (active == 0) remoteLeft = true else remoteRight = true
        focusedRemote.newConnection()
    }
    fun collectionPlaces() = AndroidCollection.entries.map { kind ->
        LocationShortcut("android-" + kind.name, appText(kind.label), kind.symbol,
            selected = !(if (active == 0) remoteLeft else remoteRight) && focused.collection == kind, enabled = canSwitch) {
            navigationOpen = false
            if (active == 0) remoteLeft = false else remoteRight = false
            if (focused.broadAccess) focused.openCollection(kind) else requestStorageAccess()
        }
    }
    val navigation: @Composable (Boolean) -> Unit = { compact ->
        Column(Modifier.width(if (compact) 72.dp else 224.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp)) {
            Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (compact) IconButton(onClick = { if (dualPane) sidebar(true) else navigationOpen = true }, modifier = Modifier.size(48.dp).semantics { contentDescription = appText("파일포켓 사이드바 펼치기") }) {
                    Image(painterResource(R.drawable.ic_launcher), contentDescription = null, modifier = Modifier.size(32.dp))
                } else {
                    val collapseNavigation = { if (dualPane) sidebar(false) else navigationOpen = false }
                    Row(
                        Modifier.weight(1f).heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClickLabel = appText("사이드바 축소"), onClick = collapseNavigation),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Match the compact IconButton's 48dp slot and centered 32dp logo.
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            Image(painterResource(R.drawable.ic_launcher), contentDescription = null, modifier = Modifier.size(32.dp))
                        }
                        Text(appText("파일포켓"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    BrowserAction(appText("사이드바 축소"), BrowserSymbol.Collapse, onClick = collapseNavigation)
                }
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 0.dp)) {
                item(key = "home") {
                    SidebarPlace(appText("홈"), BrowserSymbol.Home,
                        selected = !(if (active == 0) remoteLeft else remoteRight) && focused.path.isEmpty(),
                        enabled = canSwitch, compact = compact) {
                        navigationOpen = false
                        if (active == 0) remoteLeft = false else remoteRight = false
                        focused.home()
                    }
                }
                item(key = "home-divider") { HorizontalDivider(Modifier.padding(vertical = if (compact) 8.dp else 2.dp)) }
                if (!dualPane) item(key = "pane-switcher") {
                    PaneSwitcher(compact = compact, active = active) { index ->
                        focusManager.clearFocus(force = true)
                        panes = if (panes.collapsed == index) panes.restorePane(index) else panes.activate(index)
                    }
                    HorizontalDivider(Modifier.padding(vertical = if (compact) 8.dp else 2.dp))
                }

                if (compact) {
                    item(key = "compact-device") {
                        val shortcuts = left.locations.filterNot { it.network }.map { location ->
                            LocationShortcut("root-" + location.uri, location.label + if (!location.available) appText(" · 권한 필요") else "", BrowserSymbol.Folder, enabled = canSwitch) {
                                if (location.available) {
                                    navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                                    focused.openRoot(location.uri)
                                } else requestStorageAccess()
                            }
                        }
                        CompactLocations(appText("저장소"), BrowserSymbol.Folder,
                            shortcuts + collectionPlaces() + LocationShortcut("add-storage", appText("추가 저장소 연결"), BrowserSymbol.Plus, enabled = canSwitch) { addStorage() })
                    }
                    item(key = "compact-webdav") {
                        val shortcuts = profiles.profiles.map { saved ->
                            LocationShortcut("dav-" + saved.id, saved.name + " · " + NetworkProtocol.of(saved.url).label, BrowserSymbol.Cloud, selected = (if (active == 0) remoteLeft else remoteRight) && focusedRemote.requestedProfile?.id == saved.id, enabled = canSwitch && !profiles.busy) {
                                navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true
                                focusedRemote.openProfile(saved)
                            }
                        }
                        val cloudShortcuts = left.locations.filter { it.network }.map { location ->
                            LocationShortcut("cloud-" + location.uri, location.label, BrowserSymbol.Cloud, enabled = canSwitch) {
                                navigationOpen = false
                                if (active == 0) remoteLeft = false else remoteRight = false
                                focused.openRoot(location.uri)
                            }
                        }
                        val current = if (focusedRemote.connected && profiles.profiles.none { it.id == focusedRemote.requestedProfile?.id }) listOf(
                            LocationShortcut("connected-dav", focusedRemote.path.first().host, BrowserSymbol.Cloud,
                                selected = if (active == 0) remoteLeft else remoteRight, enabled = canSwitch) {
                                navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true
                            }
                        ) else emptyList()
                        CompactLocations(appText("네트워크"), BrowserSymbol.Cloud, current + cloudShortcuts + shortcuts +
                            LocationShortcut("add-network", appText("새 네트워크 연결"), BrowserSymbol.Plus, enabled = canSwitch && !profiles.busy) { addNetwork() })
                    }
                    item(key = "compact-favorites") {
                        CompactLocations(appText("즐겨찾기"), BrowserSymbol.Star, favorites.map { favorite ->
                            LocationShortcut("fav-" + favorite.uri, favorite.name, BrowserSymbol.Star, selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrent(Uri.parse(favorite.uri)), enabled = canSwitch) {
                                navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                                if (focused.needsBroadAccess(Uri.parse(favorite.uri))) requestStorageAccess() else focused.openFavorite(Uri.parse(favorite.uri))
                            }
                        })
                    }
                } else {
                item(key = "device-heading") { SidebarSection(appText("저장소"), BrowserSymbol.Folder, rootsOpen, compact, add = { addStorage() }, enabled = canSwitch) { rootsOpen = !rootsOpen; layoutPrefs.edit().putBoolean("rootsOpen", rootsOpen).apply() } }
                if (rootsOpen) {
                items(left.locations.filterNot { it.network }, key = { "root-" + it.uri.toString() }) { location ->
                    SidebarPlace(location.label + if (!location.available) appText(" · 권한 필요") else "", BrowserSymbol.Folder,
                        selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrentRoot(location.uri), enabled = canSwitch, compact = compact) {
                        if (location.available) {
                            navigationOpen = false; if (active == 0) remoteLeft = false else remoteRight = false
                            focused.openRoot(location.uri)
                        } else requestStorageAccess()
                    }
                }
                items(collectionPlaces(), key = { it.id }) { place ->
                    SidebarPlace(place.label, place.symbol, place.selected, place.enabled, compact = compact, onClick = place.open)
                }
                }
                item(key = "webdav-divider") { HorizontalDivider(Modifier.padding(vertical = if (compact) 8.dp else 2.dp)) }
                item(key = "saved-dav-heading") { SidebarSection(appText("네트워크"), BrowserSymbol.Cloud, savedOpen, compact, add = { addNetwork() }, enabled = canSwitch && !profiles.busy, addLabel = "새 네트워크 연결") { savedOpen = !savedOpen; layoutPrefs.edit().putBoolean("savedOpen", savedOpen).apply() } }
                if (savedOpen) {
                    items(left.locations.filter { it.network }, key = { "cloud-" + it.uri }) { location ->
                        SidebarPlace(location.label, BrowserSymbol.Cloud,
                            selected = !(if (active == 0) remoteLeft else remoteRight) && focused.isCurrent(location.uri),
                            enabled = canSwitch, compact = compact) {
                            navigationOpen = false
                            if (active == 0) remoteLeft = false else remoteRight = false
                            focused.openRoot(location.uri)
                        }
                    }
                    items(profiles.profiles, key = { "dav-" + it.id }) { saved ->
                        SidebarPlace(saved.name + " · " + NetworkProtocol.of(saved.url).label, BrowserSymbol.Cloud, selected = (if (active == 0) remoteLeft else remoteRight) && focusedRemote.requestedProfile?.id == saved.id,
                            enabled = canSwitch && !profiles.busy, compact = compact) {
                            navigationOpen = false; if (active == 0) remoteLeft = true else remoteRight = true
                            focusedRemote.openProfile(saved)
                        }
                    }

                }
                item(key = "favorites-divider") { HorizontalDivider(Modifier.padding(vertical = if (compact) 8.dp else 2.dp)) }
                item(key = "favorites-heading") { SidebarSection(appText("즐겨찾기"), BrowserSymbol.Star, favoritesOpen, compact) { favoritesOpen = !favoritesOpen; layoutPrefs.edit().putBoolean("favoritesOpen", favoritesOpen).apply() } }
                if (favoritesOpen) {
                    if (favorites.isEmpty() && !compact) item(key = "favorites-empty") { Text(appText("폴더 메뉴에서 추가하세요"), Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                                BrowserAction(appText("{0} 즐겨찾기 제거", favorite.name), BrowserSymbol.Close) {
                                    removingFavoriteUri = favorite.uri; removingFavoriteName = favorite.name
                                    navigationOpen = false
                                }
                            }
                        }
                    }
                }
                }
            }
            HorizontalDivider()
            SidebarPlace(appText("설정"), BrowserSymbol.Settings, selected = settingsOpen, enabled = true, compact = compact, modifier = Modifier.padding(vertical = if (compact) 8.dp else 0.dp)) { navigationOpen = false; settingsOpen = true }
        }
    }
    if (!dualPane && !compactWindow && navigationOpen) androidx.compose.ui.window.Dialog(onDismissRequest = { navigationOpen = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 224.dp).fillMaxWidth(.92f).fillMaxHeight(.9f), shape = RoundedCornerShape(16.dp)) { navigation(false) }
    }
    PhoneDrawerFrame(compactWindow, navigationOpen, { navigationOpen = it }, drawer = { navigation(false) }) {
    Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!compactWindow) navigation(!dualPane || !showSidebar)
        val addFavorite: (Doc) -> Unit = { doc -> if (favorites.none { left.sameLocation(Uri.parse(it.uri), doc.uri) }) save(favorites + Favorite(doc.uri.toString(), doc.name)) }
        Box(Modifier.weight(1f).fillMaxHeight().padding(end = if (compactWindow) 0.dp else 12.dp)) {
        val hiddenRestore = panes.collapsed?.takeIf { dualPane }?.let { hidden -> HiddenPaneRestore(hidden) {
            focusManager.clearFocus(force = true)
            panes = panes.restorePane(hidden)
        } }
        CompositionLocalProvider(LocalPaneRestore provides hiddenRestore) {
        Row(Modifier.fillMaxSize()) {
        RetainedPane(visible = !leftCollapsed) {
        Box(Modifier.fillMaxSize().clipToBounds().then(if (showPaneBorders) Modifier.border(if (active == 0) 2.dp else 1.dp, if (active == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) else Modifier).activateOnTouch { panes = panes.activate(0) }.semantics { selected = active == 0; stateDescription = if (active == 0) appText("선택된 창") else appText("선택되지 않은 창") }) {
            CompositionLocalProvider(LocalPaneDrag provides PaneDragContext(dragState, 0)) {
            if (remoteLeft) WebDavPanel(model = davLeft, active = active == 0, activate = { panes = panes.activate(0) }, onClose = { remoteLeft = false }, localTarget = if (remoteRight) null else right, profiles = profiles, onCloudConnected = { uri, flags -> left.connect(uri, flags); right.refreshRoots(); remoteLeft = false }) else FilePocket(home = homeDestinations(0), model = left, other = if (remoteRight) null else right, active = active == 0, activate = { panes = panes.activate(0) }, onFavorite = addFavorite, onConnected = { left.refreshRoots(); right.refreshRoots() }, remoteTarget = if (remoteRight) davRight else null)
            }
            PaneDropOverlay(dragState, 0, canDragBetweenPanes, dropDestination(0), accepts = { payload, folder -> acceptsDrop(0, payload, folder) }, drop = { payload, folder -> dropInto(0, payload, folder) })
        }
        }
        Spacer(Modifier.width(if (dualPane && panes.collapsed == null) 24.dp else 0.dp))
        RetainedPane(visible = !rightCollapsed) {
        Box(Modifier.fillMaxSize().clipToBounds().then(if (showPaneBorders) Modifier.border(if (active == 1) 2.dp else 1.dp, if (active == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) else Modifier).activateOnTouch { panes = panes.activate(1) }.semantics { selected = active == 1; stateDescription = if (active == 1) appText("선택된 창") else appText("선택되지 않은 창") }) {
            CompositionLocalProvider(LocalPaneDrag provides PaneDragContext(dragState, 1)) {
            if (remoteRight) WebDavPanel(model = davRight, active = active == 1, activate = { panes = panes.activate(1) }, onClose = { remoteRight = false }, localTarget = if (remoteLeft) null else left, profiles = profiles, onCloudConnected = { uri, flags -> right.connect(uri, flags); left.refreshRoots(); remoteRight = false }) else FilePocket(home = homeDestinations(1), model = right, other = if (remoteLeft) null else left, active = active == 1, activate = { panes = panes.activate(1) }, onFavorite = addFavorite, onConnected = { left.refreshRoots(); right.refreshRoots() }, remoteTarget = if (remoteLeft) davLeft else null)
            }
            PaneDropOverlay(dragState, 1, canDragBetweenPanes, dropDestination(1), accepts = { payload, folder -> acceptsDrop(1, payload, folder) }, drop = { payload, folder -> dropInto(1, payload, folder) })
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

}
