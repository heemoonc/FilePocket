package com.filepocket.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable internal fun WebDavPanel(model: DavModel, active: Boolean, activate: () -> Unit, onClose: () -> Unit, localTarget: FilesModel?, profiles: DavProfilesModel, onCloudConnected: (android.net.Uri, Int) -> Unit) {
    ObserveRemoteChanges(model)
    val draft = model.connectionDraft
    var protocol by draft.protocol
    var domain by draft.domain
    var protocolMenu by remember { mutableStateOf(false) }
    var profileId by draft.profileId
    var connectionName by draft.connectionName
    var port by draft.port
    var saveConnection by draft.saveConnection
    var savePassword by draft.savePassword
    var nameError by draft.nameError
    var addressError by draft.addressError
    var portError by draft.portError
    val nameFocus = remember { FocusRequester() }
    val addressFocus = remember { FocusRequester() }
    val portFocus = remember { FocusRequester() }
    var managerOpen by remember { mutableStateOf(false) }
    var deleteProfile by remember { mutableStateOf<DavProfile?>(null) }
    var address by draft.address
    var username by draft.username
    var password by draft.password
    var folderDialog by model.folderDialogDraft
    var folderName by model.folderNameDraft
    var menuOpen by remember { mutableStateOf(false) }
    var helpOpen by remember { mutableStateOf(false) }
    var detailsItem by remember { mutableStateOf<DavItem?>(null) }
    LaunchedEffect(model.profileRequest) { draft.load(model.profileRequest, model.requestedProfile) }
    LaunchedEffect(model.connected) { if (model.connected) password = "" }
    val connectionLabel = profiles.profiles.firstOrNull { it.id == profileId }?.name?.takeIf { it.isNotBlank() }
        ?: connectionName.takeIf { it.isNotBlank() } ?: model.requestedProfile?.name?.takeIf { it.isNotBlank() }
        ?: model.path.firstOrNull()?.host.orEmpty()
    val busy = model.busy != null
    val fileListState = rememberLazyListState()
    var showBusyProgress by remember { mutableStateOf(false) }
    LaunchedEffect(model.busy, model.refreshing) {
        showBusyProgress = false
        if (model.busy != null || model.refreshing) {
            kotlinx.coroutines.delay(200)
            showBusyProgress = true
        }
    }

    fun validateTarget(requireName: Boolean): String? {
        nameError = null; addressError = null; portError = null
        if (requireName && (connectionName.trim().isEmpty() || connectionName.trim().length > 80)) { nameError = appText("연결 이름은 1~80자로 입력해 주세요."); nameFocus.requestFocus(); return null }
        try { NetworkEndpoint.root(address) } catch (e: Exception) { addressError = e.message; addressFocus.requestFocus(); return null }
        return try { NetworkEndpoint.address(address, port) } catch (e: Exception) { portError = e.message; portFocus.requestFocus(); null }
    }
    model.hostKeyChallenge?.let { challenge ->
        AlertDialog(onDismissRequest = model::dismissHostKey,
            title = { Text(appText(if (challenge.changed) "SSH 호스트 키가 변경되었습니다" else "SSH 호스트 키 확인")) },
            text = { Column { Text(challenge.host); Text(challenge.fingerprint); Text(appText("서버 관리자의 지문과 비교한 뒤 신뢰하세요. 비밀번호는 키를 신뢰하기 전에는 전송하지 않습니다.")) } },
            confirmButton = { if (!challenge.changed) TextButton(onClick = { draft.hostKey.value = challenge.fingerprint; model.dismissHostKey() }) { Text(appText("이 키 신뢰")) } },
            dismissButton = { TextButton(onClick = model::dismissHostKey) { Text(appText("취소")) } })
    }
    BackHandler(enabled = active && LocalPhoneNavigation.current?.expanded != true) {
        when {
            busy -> model.cancel()
            model.selected.isNotEmpty() -> model.clearSelection()
            model.connected && model.path.size > 1 -> model.navigate(model.path.dropLast(1))
            else -> onClose()
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            PaneRestoreAction(0)
            LocalPhoneNavigation.current?.let { navigation -> BrowserAction(appText("탐색 메뉴 열기"), BrowserSymbol.Menu, onClick = navigation.open) }
            Text(if (model.connected) model.path.last().let { it.host + if (it.port != 443) ":${it.port}" else "" } else appText("네트워크"), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (model.connected) BrowserAction(appText("새로고침"), BrowserSymbol.Refresh, enabled = !busy && !model.refreshing) { activate(); model.refresh(manual = true) }
            Box {
                BrowserAction(appText("네트워크 메뉴"), BrowserSymbol.More) { activate(); menuOpen = true }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(appText("기기 폴더 보기")) }, enabled = !busy, onClick = { menuOpen = false; onClose() })
                    DropdownMenuItem(text = { Text(appText("새 연결")) }, enabled = !busy, onClick = { menuOpen = false; model.newConnection() })
                    DropdownMenuItem(text = { Text(appText("저장한 연결 ({0})", profiles.profiles.size)) }, enabled = !busy, onClick = { menuOpen = false; managerOpen = true })
                    DropdownMenuItem(text = { Text(appText("지원 기능 안내")) }, onClick = { menuOpen = false; helpOpen = true })
                    if (model.connected) DropdownMenuItem(text = { Text(appText("연결 해제")) }, enabled = !busy, onClick = { menuOpen = false; model.disconnect(); password = "" })
                }
            }
            PaneRestoreAction(1)
        }
        if (!model.connected) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Box {
                    OutlinedButton(enabled = !busy, onClick = { protocolMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(protocol.label, Modifier.weight(1f)); BrowserIcon(BrowserSymbol.Down)
                    }
                    DropdownMenu(expanded = protocolMenu, onDismissRequest = { protocolMenu = false }) {
                        NetworkProtocol.entries.forEach { choice ->
                            DropdownMenuItem(text = { Text(choice.label) }, modifier = Modifier.semantics { selected = protocol == choice }, onClick = {
                                protocolMenu = false
                                if (protocol != choice) {
                                    protocol = choice; profileId = null; port = ""; draft.hostKey.value = ""
                                    address = if (address.contains("://")) choice.scheme + "://" + address.substringAfter("://") else choice.scheme + "://"
                                    model.invalidateConnectionTest()
                                }
                            })
                        }
                    }
                }
                CloudStorageConnections(enabled = !busy, onConnected = onCloudConnected)
                if (protocol == NetworkProtocol.FTP) Text(appText("FTP는 계정 정보와 파일을 암호화하지 않습니다. 가능하면 FTPS 또는 SFTP를 사용하세요."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (protocol == NetworkProtocol.SMB) Text(appText("예: smb://서버/공유폴더/경로 · SMB 2/3 · 서명 필수"), style = MaterialTheme.typography.bodySmall)
                if (protocol == NetworkProtocol.FTPS) Text(appText("명시적 TLS · 기본 포트 21 · 데이터 연결도 암호화합니다."), style = MaterialTheme.typography.bodySmall)
                if (protocol == NetworkProtocol.FTPS_IMPLICIT) Text(appText("암시적 TLS · 기본 포트 990 · 데이터 연결도 암호화합니다."), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(connectionName, { connectionName = it; nameError = null; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(appText("연결 이름")) }, isError = nameError != null, supportingText = nameError?.let { error -> { Text(error) } }, singleLine = true, modifier = Modifier.fillMaxWidth().focusRequester(nameFocus))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(address, { address = it; addressError = null; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(if (protocol == NetworkProtocol.WEBDAV) appText("HTTPS 주소 (경로 포함)") else appText("서버 주소 (경로 포함)")) }, isError = addressError != null, supportingText = addressError?.let { error -> { Text(error) } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true, modifier = Modifier.weight(1f).focusRequester(addressFocus))
                    Spacer(Modifier.width(8.dp))
                    OutlinedTextField(port, { port = it; portError = null; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(appText("포트")) }, placeholder = { Text(protocol.port.toString()) }, isError = portError != null, supportingText = portError?.let { error -> { Text(error) } }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.width(100.dp).focusRequester(portFocus))
                }
                Text(appText("포트를 비우면 주소의 포트 또는 {0}을 사용합니다.", protocol.port), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(username, { username = it; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(appText(if (protocol in listOf(NetworkProtocol.SMB, NetworkProtocol.SFTP)) "사용자 이름" else "사용자 이름 (익명은 비움)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (protocol == NetworkProtocol.SMB) OutlinedTextField(domain, { domain = it; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(appText("도메인 / 작업 그룹 (선택)")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (protocol == NetworkProtocol.SFTP && draft.hostKey.value.isNotBlank()) Text(appText("신뢰한 SSH 키: {0}", draft.hostKey.value), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(password, { password = it; model.invalidateConnectionTest() }, enabled = !busy, label = { Text(appText("비밀번호")) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = saveConnection, enabled = !busy && !profiles.busy, role = Role.Checkbox, onValueChange = { saveConnection = it }), verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = saveConnection, enabled = !busy && !profiles.busy, onCheckedChange = null); Spacer(Modifier.width(8.dp)); Text(appText("연결 저장")) }
                if (saveConnection) {
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = savePassword, enabled = !busy, role = Role.Checkbox, onValueChange = { savePassword = it }), verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = savePassword, enabled = !busy, onCheckedChange = null); Spacer(Modifier.width(8.dp)); Text(appText("비밀번호도 이 기기에 저장")) }
                    Text(if (savePassword) appText("연결 정보와 비밀번호는 이 기기에서 암호화해 저장합니다.") else appText("연결 이름·주소·포트·사용자 이름을 저장하고 비밀번호는 다시 입력합니다."), style = MaterialTheme.typography.bodySmall)
                }
                if (!saveConnection && profileId != null) Text(appText("이번 변경은 저장하지 않습니다. 기존 연결은 저장한 연결 메뉴에서 삭제할 수 있습니다."), style = MaterialTheme.typography.bodySmall)

                Text(appText("테스트는 접속 가능 여부만 확인합니다. 실제로 열려면 아래 연결 버튼을 누르세요."), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !busy, modifier = Modifier.weight(1f), onClick = {
                        activate()
                        val target = validateTarget(false) ?: return@OutlinedButton
                        model.testConnection(target, username, password, draft.options())
                    }) { Text(appText("연결 테스트")) }
                    Button(enabled = !busy && (!saveConnection || !profiles.busy), modifier = Modifier.weight(1f), onClick = {
                        activate()
                        val target = validateTarget(saveConnection) ?: return@Button
                        val shouldSave = saveConnection; val retainedPassword = if (savePassword) password else null
                        val capturedOptions = draft.options()
                        val capturedName = connectionName; val capturedUser = username; val capturedId = profileId
                        model.connect(target, username, password, capturedOptions) {
                            if (shouldSave) {
                                val saved = profiles.save(capturedId, capturedName, target, capturedUser, retainedPassword, capturedOptions)
                                withContext(Dispatchers.Main.immediate) { profileId = saved.id }
                            }
                        }
                    }) { Text(if (saveConnection) appText("저장 및 연결") else appText("연결하기")) }
                }
                model.connectionTestResult?.let { Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.primary) }
                model.error?.let { Text((if (model.lastAttemptWasTest) appText("연결 테스트 실패: ") else appText("연결 실패: ")) + it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error) }
                TextButton(enabled = !busy, onClick = { managerOpen = true }) { Text(appText("저장한 연결 ({0})", profiles.profiles.size)) }
            }
        } else {
            BreadcrumbTrail(model.path.mapIndexed { index, url ->
                if (index == 0) connectionLabel else url.pathSegments.lastOrNull { it.isNotEmpty() } ?: "/"
            }, enabled = !busy, navigate = { index -> activate(); model.navigate(model.path.take(index + 1)) })
            val visibleEntries = model.entries.filter { LocalFileDisplay.current.showHidden || !it.name.startsWith(".") }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (busy && showBusyProgress) {
                    val status = model.busy.orEmpty() + if (model.progress > 0) " · " + appText("현재 파일 {0} B 전송", model.progress) else ""
                    Text(status, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = { activate(); model.cancel() }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(appText("취소")) }
                } else {
                Text(if (model.selected.isEmpty()) appText("{0}개", visibleEntries.size) else appText("{0}개 · {1}개 선택", visibleEntries.size, model.selected.size),
                    Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(enabled = !busy && model.path.size > 1, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), contentPadding = PaddingValues(horizontal = 8.dp), onClick = { activate(); model.navigate(model.path.dropLast(1)) }) { Text(appText("상위")) }
                TextButton(enabled = !busy, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface), contentPadding = PaddingValues(horizontal = 8.dp), onClick = { activate(); folderName = ""; folderDialog = true }) { Text(appText("새 폴더")) }
                }
            }
            // Always reserve the same line; progress must not resize the list viewport.
            if ((busy || model.refreshing) && showBusyProgress) LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
            else Spacer(Modifier.fillMaxWidth().height(4.dp))
            LazyColumn(Modifier.weight(1f).dragAutoScroll { fileListState.scrollBy(it) }, state = fileListState) {
                items(visibleEntries, key = { it.url.toString() }) { item ->
                    var itemMenuOpen by remember(item.url) { mutableStateOf(false) }
                    Row(Modifier.fillMaxWidth().semantics { selected = item.url in model.selected }
                        .fileDropFolder(item.url, if (item.directory) PaneDropFolder.Remote(model, item, model.path.lastOrNull()) else null)
                        .fileDragSource(item.url, !busy, payload = {
                            activate()
                            val files = if (item.url in model.selected) model.entries.filter { it.url in model.selected } else listOf(item)
                            model.dragSession?.let { PaneDragPayload.Remote(model, files, it) }
                        }, held = { activate(); itemMenuOpen = true }).clickable(enabled = !busy) { activate(); model.open(item) }.heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Temporary server work must not flash every selection box to disabled gray.
                        Checkbox(checked = item.url in model.selected, enabled = !busy,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primary,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                                disabledCheckedColor = MaterialTheme.colorScheme.primary,
                                disabledUncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                disabledIndeterminateColor = MaterialTheme.colorScheme.primary,
                            ),
                            onCheckedChange = { _ -> activate(); model.toggle(item) }, modifier = Modifier.size(48.dp).semantics { contentDescription = appText("{0} 선택", item.name) })
                        Spacer(Modifier.width(8.dp))
                        FileGlyph(item.directory, item.name)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (item.directory) appText("폴더") else item.size?.let { "${it} B" } ?: appText("크기 정보 없음"), style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box {
                            BrowserAction(appText("{0} 메뉴", item.name), BrowserSymbol.More, enabled = !busy) { activate(); itemMenuOpen = true }
                            DropdownMenu(expanded = itemMenuOpen, onDismissRequest = { itemMenuOpen = false }) {
                                if (item.directory) DropdownMenuItem(text = { Text(appText("열기")) }, onClick = { itemMenuOpen = false; model.navigate(model.path + item.url) })
                                else {
                                    if (ZipArchive.supports(item.name)) DropdownMenuItem(text = { Text(appText("ZIP 내용 보기")) }, onClick = { itemMenuOpen = false; model.viewZip(item) })
                                    if (TextDocument.supports(item.name)) DropdownMenuItem(text = { Text(appText("내장 뷰어로 열기")) }, onClick = { itemMenuOpen = false; model.viewText(item) })
                                    DropdownMenuItem(text = { Text(appText("다른 앱으로 열기")) }, onClick = { itemMenuOpen = false; activate(); model.openExternal(item) })
                                    DropdownMenuItem(text = { Text(appText("다운로드")) }, enabled = localTarget?.canCreateHere == true && localTarget.busy == null, onClick = { itemMenuOpen = false; localTarget?.let { model.downloadItem(it, item) } })
                                }
                                DropdownMenuItem(text = { Text(if (item.url in model.selected) appText("선택 해제") else appText("선택")) }, onClick = { itemMenuOpen = false; model.toggle(item) })
                                DropdownMenuItem(text = { Text(appText("상세 정보")) }, onClick = { itemMenuOpen = false; detailsItem = item })
                            }
                        }
                    }
                }
            }
            if (model.selected.isNotEmpty()) {
                Text("${model.path.last().pathSegments.lastOrNull { it.isNotEmpty() } ?: connectionLabel} → ${localTarget?.path?.lastOrNull()?.name ?: appText("반대편 로컬 폴더를 열어 주세요")}", maxLines = 2)
                Button(enabled = !busy && localTarget?.canCreateHere == true && localTarget.busy == null, onClick = { activate(); localTarget?.let { model.download(it) } }) { Text(appText("선택 파일을 반대편에 다운로드")) }
            }

        }
        if (!model.connected) model.busy?.let { Text(it); LinearProgressIndicator(Modifier.fillMaxWidth()); TextButton(onClick = { model.cancel() }) { Text(appText("취소")) } }
        if (model.connected) model.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        model.result?.let { Text(it); TextButton(onClick = { model.dismissResult() }) { Text(appText("확인")) } }
    }
    ZipViewer(model.zipViewer, localTarget?.path?.lastOrNull()?.takeIf { it.canCreate }?.let { appText("기기 / ") + localTarget.path.joinToString(" / ") { part -> part.name } },
        extractHere = { localTarget?.path?.lastOrNull()?.let { model.extractZip(it.uri) } }, pickDestination = { model.folderPicker.open(localTarget?.path?.lastOrNull()?.uri?.toString()) })
    FolderPickerDialog(model.folderPicker, model::extractZip)
    TextViewer(model.textViewer)
    detailsItem?.let { item -> AlertDialog(onDismissRequest = { detailsItem = null }, title = { Text(item.name) }, text = { Text(appText("종류: {0}\n크기: {1}\n위치: /{2}", if (item.directory) appText("폴더") else appText("파일"), item.size?.let { "${it} B" } ?: appText("정보 없음"), item.url.pathSegments.filter { it.isNotEmpty() }.joinToString("/"))) }, confirmButton = { TextButton(onClick = { detailsItem = null }) { Text(appText("확인")) } }) }
    if (managerOpen) AlertDialog(onDismissRequest = { managerOpen = false }, title = { Text(appText("저장한 네트워크 연결")) }, text = {
        LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (profiles.profiles.isEmpty()) item { Text(appText("저장한 연결이 없습니다. 연결 화면에서 이름을 정하고 연결 저장을 선택하세요.")) }
            items(profiles.profiles, key = { it.id }) { saved ->
                Column {
                    Text(saved.name, style = MaterialTheme.typography.titleSmall)
                    Text(saved.url, style = MaterialTheme.typography.bodySmall)
                    Text(if (saved.password == null && saved.username.isNotEmpty()) appText("연결할 때 비밀번호 입력") else appText("바로 연결 가능"), style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(enabled = !busy, onClick = { managerOpen = false; model.openProfile(saved) }) { Text(appText("열기")) }
                        TextButton(enabled = !busy, onClick = { managerOpen = false; model.openProfile(saved, false) }) { Text(appText("편집")) }
                        TextButton(enabled = !profiles.busy, onClick = { deleteProfile = saved }) { Text(appText("삭제")) }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { managerOpen = false }) { Text(appText("닫기")) } })
    deleteProfile?.let { saved -> AlertDialog(onDismissRequest = { deleteProfile = null }, title = { Text(appText("저장한 연결을 삭제할까요?")) }, text = { Text(appText("{0}의 기기에 저장한 연결 정보만 삭제합니다. 서버 파일은 삭제하지 않습니다.", saved.name)) }, confirmButton = { TextButton(enabled = !profiles.busy, onClick = { profiles.remove(saved.id); deleteProfile = null; if (profileId == saved.id) { profileId = null; password = ""; savePassword = false } }) { Text(appText("삭제")) } }, dismissButton = { TextButton(onClick = { deleteProfile = null }) { Text(appText("취소")) } }) }
    if (helpOpen) AlertDialog(onDismissRequest = { helpOpen = false }, title = { Text(appText("네트워크 지원 기능")) }, text = { Text(appText("파일 업로드·다운로드, 폴더 만들기를 지원합니다. 폴더 전송과 원격 이름 변경·이동·삭제는 아직 지원하지 않습니다.\n\n기존 이름은 전송 전에 확인합니다. 같은 이름의 동시 업로드 보호는 서버 지원에 따라 달라집니다. 취소한 업로드는 서버에 일부 파일이 남을 수 있습니다.")) }, confirmButton = { TextButton(onClick = { helpOpen = false }) { Text(appText("확인")) } })
    if (folderDialog) AlertDialog(onDismissRequest = { folderDialog = false }, title = { Text(appText("원격 새 폴더")) }, text = { OutlinedTextField(folderName, { folderName = it }, singleLine = true, label = { Text(appText("폴더 이름")) }) }, confirmButton = { TextButton(enabled = FileRules.validName(folderName.trim()), onClick = { folderDialog = false; model.createFolder(folderName.trim()) }) { Text(appText("만들기")) } }, dismissButton = { TextButton(onClick = { folderDialog = false }) { Text(appText("취소")) } })
}
