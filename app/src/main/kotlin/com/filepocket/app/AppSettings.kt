package com.filepocket.app

import android.content.ClipData
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.IOException

internal data class FileDisplayOptions(val showHidden: Boolean, val changeHidden: (Boolean) -> Unit)
internal val LocalFileDisplay = staticCompositionLocalOf { FileDisplayOptions(true) {} }
private enum class SettingsPage(val label: String) {
    Appearance("화면 테마"), Files("파일 표시"), Connections("연결 및 저장소"),
    Permissions("권한"), Updates("업데이트"), Licenses("오픈소스 라이선스"), About("앱 정보")
}

@Suppress("DEPRECATION")
@Composable internal fun AppSettingsDialog(
    profiles: DavProfilesModel, onDismiss: () -> Unit, onRootsChanged: () -> Unit,
    display: FileDisplayOptions, operationsBusy: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val compactSettings = LocalConfiguration.current.screenWidthDp < 600
    var pageMenu by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.Appearance) }
    var message by remember { mutableStateOf<String?>(null) }
    var revoke by remember { mutableStateOf<Uri?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var checkingApk by remember { mutableStateOf(false) }
    var licenseDetail by remember { mutableStateOf<String?>(null) }
    val info = remember { context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES) }
    val version = remember { if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong() }
    val requestStorageAccess = rememberStorageAccessRequest { revision++; onRootsChanged() }
    val broadAccess = remember(revision) { StorageAccess.granted(context) }
    val roots = remember(revision) { context.contentResolver.persistedUriPermissions }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { revision++; onRootsChanged() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val appearance = LocalAppearance.current
    val catalog = remember { JSONArray(context.assets.open("open-source-libraries.json").bufferedReader().use { it.readText() }) }
    val licenseText = remember { context.assets.open("APACHE-2.0.txt").bufferedReader().use { it.readText() } }
    fun launch(intent: Intent) {
        try { context.startActivity(intent) } catch (_: Exception) { message = "이 기기에서 해당 화면을 열 수 없습니다." }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.let { data -> data.data?.let { uri ->
            try {
                val read = data.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0
                val write = data.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0
                val grantFlags = when {
                    read && write -> Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    read -> Intent.FLAG_GRANT_READ_URI_PERMISSION
                    write -> Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    else -> throw IOException("폴더 접근 권한이 없습니다.")
                }
                context.contentResolver.takePersistableUriPermission(uri, grantFlags)
                revision++; onRootsChanged()
            } catch (_: Exception) { message = "폴더 접근 권한을 저장하지 못했습니다." }
        } }
    }
    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            checkingApk = true
            scope.launch {
                try {
                    val (checkedFile, candidateVersion) = withContext(Dispatchers.IO) {
                        val updateDir = File(context.cacheDir, "updates").apply { mkdirs() }
                        updateDir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60 * 1000L }?.forEach { it.delete() }
                        val cache = File.createTempFile("update-check-", ".apk", updateDir)
                        var retain = false
                        try {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                cache.outputStream().use { output ->
                                    val buffer = ByteArray(64 * 1024); var total = 0L
                                    while (true) {
                                        val count = input.read(buffer); if (count < 0) break
                                        total += count
                                        if (total > 256L * 1024 * 1024) throw IOException("APK가 너무 큽니다.")
                                        output.write(buffer, 0, count)
                                    }
                                }
                            } ?: throw IOException("파일을 열지 못했습니다.")
                            val archive = context.packageManager.getPackageArchiveInfo(cache.path, PackageManager.GET_SIGNATURES)
                                ?: throw IOException("올바른 APK를 선택해 주세요.")
                            val nextVersion = if (android.os.Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()
                            val currentSignatures = info.signatures.orEmpty().map { it.toCharsString() }.toSet()
                            val nextSignatures = archive.signatures.orEmpty().map { it.toCharsString() }.toSet()
                            validateAppUpdate(context.packageName, archive.packageName, version, nextVersion,
                                currentSignatures.isNotEmpty() && currentSignatures == nextSignatures)
                            retain = true
                            cache to archive.versionName.orEmpty()
                        } finally { if (!retain) cache.delete() }
                    }
                    if (!context.packageManager.canRequestPackageInstalls()) {
                        checkedFile.delete()
                        message = "APK $candidateVersion 확인 완료. 먼저 ‘설치 권한 설정’에서 허용한 뒤 APK를 다시 선택해 주세요."
                    } else {
                        val checkedUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".updates", checkedFile)
                        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(checkedUri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        intent.clipData = ClipData.newRawUri("파일포켓 업데이트", checkedUri)
                        launch(intent)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { message = if (e is IllegalArgumentException || e is IOException) e.message else "APK를 확인하지 못했습니다." }
                finally { checkingApk = false }
            }
        }
    }
    Dialog(onDismissRequest = { if (!checkingApk) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !checkingApk, dismissOnClickOutside = !checkingApk)) {
        Surface(Modifier.widthIn(max = 800.dp).fillMaxWidth(.92f).fillMaxHeight(.86f), shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("설정", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    BrowserAction("설정 닫기", BrowserSymbol.Close, enabled = !checkingApk, onClick = onDismiss)
                }
                HorizontalDivider()
                if (compactSettings) Box(Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { pageMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(page.label, Modifier.weight(1f)); BrowserIcon(BrowserSymbol.Down)
                    }
                    DropdownMenu(expanded = pageMenu, onDismissRequest = { pageMenu = false }) {
                        SettingsPage.entries.forEach { item -> DropdownMenuItem(text = { Text(item.label) },
                            modifier = Modifier.semantics { selected = page == item },
                            onClick = { page = item; licenseDetail = null; pageMenu = false }) }
                    }
                }
                Row(Modifier.weight(1f).padding(top = 8.dp)) {
                    if (!compactSettings) Column(Modifier.width(if (LocalConfiguration.current.screenWidthDp >= 900) 168.dp else 112.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        SettingsPage.entries.forEach { item ->
                            Surface(onClick = { page = item; licenseDetail = null }, color = if (page == item) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth().semantics { selected = page == item }) {
                                Text(item.label, Modifier.heightIn(min = 48.dp).padding(12.dp), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    if (!compactSettings) Spacer(Modifier.width(16.dp))
                    key(page, licenseDetail) {
                        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(page.label, style = MaterialTheme.typography.titleMedium)
                            when (page) {
                                SettingsPage.Appearance -> {
                                    Text("앱 전체와 시스템 바에 바로 적용하며 다음 실행에도 유지합니다.", style = MaterialTheme.typography.bodySmall)
                                    ThemeMode.entries.forEach { mode ->
                                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = appearance.mode == mode, role = Role.RadioButton, onClick = { appearance.change(mode) }), verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = appearance.mode == mode, onClick = null)
                                            Spacer(Modifier.width(8.dp)); Text(mode.label)
                                        }
                                    }
                                    Text("현재 화면: " + if (appearance.dark) "다크" else "라이트", style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Files -> {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("숨김 파일 표시", Modifier.weight(1f))
                                        Switch(checked = display.showHidden, onCheckedChange = display.changeHidden, modifier = Modifier.semantics { contentDescription = "숨김 파일 표시" })
                                    }
                                    Text("이름이 점(.)으로 시작하는 항목을 두 창의 로컬·WebDAV 목록에 표시합니다. 숨겨도 기존 선택은 유지되며 선택 개수에 포함됩니다.")
                                    Text("삭제 전에는 항상 확인합니다. 원본을 휴지통에 보관하는 기능은 아직 지원하지 않습니다.", style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Connections -> {
                                    Text("추가 폴더 연결 ${roots.size}개 · 저장한 WebDAV ${profiles.profiles.size}개")
                                    Text("내부·외부 저장소와 원격 연결은 사이드바에서 엽니다. WebDAV 메뉴의 ‘저장한 연결’에서 편집·삭제할 수 있습니다.")
                                    OutlinedButton(enabled = !operationsBusy, onClick = { page = SettingsPage.Permissions }) { Text("폴더 접근 관리") }
                                    Text("연결 정보는 이 기기에 암호화해 저장합니다. 비밀번호는 연결별로 저장 여부를 선택합니다. 앱 삭제 시 저장한 연결과 설정도 삭제됩니다.", style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Permissions -> {
                                    Text(if (broadAccess) "전체 파일 접근 · 허용됨" else "전체 파일 접근 · 허용되지 않음", style = MaterialTheme.typography.titleSmall)
                                    Text("공유 저장소의 파일과 폴더를 관리합니다. 다른 앱의 비공개 데이터와 Android 보호 영역은 제한됩니다.")
                                    Button(enabled = !operationsBusy, onClick = requestStorageAccess) { Text(if (broadAccess) "저장소 권한 설정" else "전체 파일 접근 허용") }
                                    HorizontalDivider()
                                    Text("추가 폴더 연결", style = MaterialTheme.typography.titleSmall)
                                    Text("전체 접근을 사용하지 않거나 다른 앱의 문서 저장소를 연결할 때 폴더를 선택합니다. 기존 연결은 유지됩니다.", style = MaterialTheme.typography.bodySmall)
                                    Text("네트워크: WebDAV 연결에 사용 · 인터넷 권한은 별도 승인 없이 제공됩니다.", style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(enabled = !operationsBusy, onClick = {
                                        picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
                                    }) { Text("폴더 선택으로 연결") }
                                    if (roots.isEmpty()) Text("추가한 폴더가 없습니다.")
                                    roots.forEach { permission ->
                                        Column {
                                            Text(runCatching { android.provider.DocumentsContract.getTreeDocumentId(permission.uri) }.getOrDefault("기기 폴더"))
                                            Text(if (permission.isWritePermission) "읽기·쓰기 허용" else "읽기 허용", style = MaterialTheme.typography.bodySmall)
                                            TextButton(enabled = !operationsBusy, onClick = { revoke = permission.uri }) { Text("접근 해제") }
                                        }
                                    }
                                    OutlinedButton(onClick = { launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text("Android 앱 설정 열기") }
                                }
                                SettingsPage.Updates -> {
                                    Text("설치 버전 ${info.versionName} · build$version")
                                    Text("자동 업데이트 배포 주소는 아직 없습니다. 제공받은 새 파일포켓 APK를 선택해 수동으로 업데이트할 수 있습니다.")
                                    Text("앱 ID·서명·버전을 확인하며, 다른 앱 또는 현재보다 낮거나 같은 버전은 설치로 넘기지 않습니다.", style = MaterialTheme.typography.bodySmall)
                                    Button(enabled = !checkingApk && !operationsBusy, onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) }) { Text(if (checkingApk) "APK 확인 중…" else "업데이트 APK 선택") }
                                    if (checkingApk) LinearProgressIndicator(Modifier.fillMaxWidth())
                                    TextButton(enabled = !checkingApk, onClick = { launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))) }) { Text("설치 권한 설정") }
                                    Text("실제 설치와 설치 권한 승인은 Android 시스템 화면에서 직접 확인합니다.", style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Licenses -> {
                                    if (licenseDetail != null) {
                                        TextButton(onClick = { licenseDetail = null }) { Text("라이브러리 목록") }
                                        SelectionContainer { Text(licenseDetail!!, style = MaterialTheme.typography.bodySmall) }
                                    } else {
                                        Text("앱에 포함된 런타임 라이브러리 ${catalog.length()}개. 각 항목을 누르면 라이선스 전문을 오프라인에서 볼 수 있습니다.", style = MaterialTheme.typography.bodySmall)
                                        for (i in 0 until catalog.length()) {
                                            val library = catalog.getJSONObject(i)
                                            TextButton(onClick = { licenseDetail = library.getString("coordinate") + "\n\n" + library.getString("attribution") + "\n\n" + licenseText + if (library.has("extraLicense")) "\n\n" + context.assets.open(library.getString("extraLicense")).bufferedReader().use { it.readText() } else "" }) { Text(library.getString("coordinate"), style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                                SettingsPage.About -> {
                                    Text("파일포켓", style = MaterialTheme.typography.titleLarge)
                                    Text("버전 ${info.versionName} · build$version")
                                    Text("Kotlin · Jetpack Compose\nAndroid 8.0 이상")
                                    Text("파일 탐색·두 창 간 복사와 이동·HTTPS WebDAV를 지원합니다. 원격 폴더 전송과 원격 이름 변경·이동·삭제는 준비 중입니다.")
                                    Text("파일 작업과 설정은 기기에 저장됩니다. WebDAV 파일과 인증 정보는 사용자가 지정한 서버로 전송합니다. 앱 자체 분석·광고 SDK는 포함하지 않습니다.", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                message?.let { Text(it, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.primary); TextButton(onClick = { message = null }) { Text("확인") } }
            }
        }
    }
    revoke?.let { uri ->
        AlertDialog(onDismissRequest = { revoke = null }, title = { Text("폴더 접근을 해제할까요?") }, text = { Text("파일은 삭제하지 않습니다. 이 폴더를 다시 사용하려면 시스템 화면에서 접근을 허용해야 합니다.") },
            confirmButton = { TextButton(onClick = {
                try {
                    val permission = roots.first { it.uri == uri }
                    val flags = (if (permission.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or (if (permission.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                    context.contentResolver.releasePersistableUriPermission(uri, flags)
                    revision++; onRootsChanged()
                } catch (_: Exception) { message = "폴더 접근을 해제하지 못했습니다." }
                revoke = null
            }) { Text("접근 해제") } }, dismissButton = { TextButton(onClick = { revoke = null }) { Text("취소") } })
    }
}
