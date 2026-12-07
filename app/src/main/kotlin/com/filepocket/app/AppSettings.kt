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
private enum class SettingsPage(private val labelKey: String) {
    Appearance("화면 테마"), Files("파일 표시"), Connections("연결 및 저장소"),
    Permissions("권한"), Updates("업데이트"), Licenses("오픈소스 라이선스"), About("앱 정보"), Language("Language") ;
    val label get() = if (this == Language) "Language / 한국어" else appText(labelKey)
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
    var releaseState by remember { mutableStateOf<ReleaseCheckState>(ReleaseCheckState.Idle) }
    val releases = remember { ReleaseUpdates() }
    fun checkRelease() {
        if (releaseState == ReleaseCheckState.Checking) return
        releaseState = ReleaseCheckState.Checking
        scope.launch {
            releaseState = try { ReleaseCheckState.Checked(releases.latest()) }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: ReleaseCheckException) { ReleaseCheckState.Failed(e.problem) }
            catch (_: Exception) { ReleaseCheckState.Failed(ReleaseProblem.NETWORK) }
        }
    }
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
        try { context.startActivity(intent) } catch (_: Exception) { message = appText("이 기기에서 해당 화면을 열 수 없습니다.") }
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
                    else -> throw IOException(appText("폴더 접근 권한이 없습니다."))
                }
                context.contentResolver.takePersistableUriPermission(uri, grantFlags)
                revision++; onRootsChanged()
            } catch (_: Exception) { message = appText("폴더 접근 권한을 저장하지 못했습니다.") }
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
                                        if (total > 256L * 1024 * 1024) throw IOException(appText("APK가 너무 큽니다."))
                                        output.write(buffer, 0, count)
                                    }
                                }
                            } ?: throw IOException(appText("파일을 열지 못했습니다."))
                            val archive = context.packageManager.getPackageArchiveInfo(cache.path, PackageManager.GET_SIGNATURES)
                                ?: throw IOException(appText("올바른 APK를 선택해 주세요."))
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
                        message = appText("APK {0} 확인 완료. 먼저 ‘설치 권한 설정’에서 허용한 뒤 APK를 다시 선택해 주세요.", candidateVersion)
                    } else {
                        val checkedUri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".updates", checkedFile)
                        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(checkedUri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        intent.clipData = ClipData.newRawUri(appText("파일포켓 업데이트"), checkedUri)
                        launch(intent)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { message = if (e is IllegalArgumentException || e is IOException) e.message else appText("APK를 확인하지 못했습니다.") }
                finally { checkingApk = false }
            }
        }
    }
    Dialog(onDismissRequest = { if (!checkingApk) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !checkingApk, dismissOnClickOutside = !checkingApk)) {
        Surface(Modifier.widthIn(max = 800.dp).fillMaxWidth(.92f).fillMaxHeight(.86f), shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(appText("설정"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    BrowserAction(appText("설정 닫기"), BrowserSymbol.Close, enabled = !checkingApk, onClick = onDismiss)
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
                                SettingsPage.Language -> {
                                    Text("English / 한국어", style = MaterialTheme.typography.titleSmall)
                                    Text(appText("언어 변경 시 열린 파일과 위치는 유지됩니다."), style = MaterialTheme.typography.bodySmall)
                                    Text(appText("기기 언어가 한국어이면 한국어, 그 외에는 영어를 사용합니다."), style = MaterialTheme.typography.bodySmall)
                                    val savedLanguage = remember {
                                        context.getSharedPreferences("appearance", android.content.Context.MODE_PRIVATE)
                                            .getString("language", null)?.takeIf { code -> AppLanguage.entries.any { it.code == code } }
                                    }
                                    val choices = listOf(null to appText("기기 언어 사용")) + AppLanguage.entries.map { it to it.nativeName }
                                    choices.forEach { (language, label) ->
                                        val chosen = savedLanguage == language?.code
                                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                                            selected = chosen, enabled = !operationsBusy && !checkingApk,
                                            role = Role.RadioButton, onClick = {
                                                (context as? MainActivity)?.changeLanguage(language)
                                            }), verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = chosen, onClick = null, enabled = !operationsBusy && !checkingApk)
                                            Spacer(Modifier.width(8.dp)); Text(label)
                                        }
                                    }
                                }
                                SettingsPage.Appearance -> {
                                    Text(appText("앱 전체와 시스템 바에 바로 적용하며 다음 실행에도 유지합니다."), style = MaterialTheme.typography.bodySmall)
                                    ThemeMode.entries.forEach { mode ->
                                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = appearance.mode == mode, role = Role.RadioButton, onClick = { appearance.change(mode) }), verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(selected = appearance.mode == mode, onClick = null)
                                            Spacer(Modifier.width(8.dp)); Text(mode.label)
                                        }
                                    }
                                    Text(appText("현재 화면: ") + if (appearance.dark) appText("다크") else appText("라이트"), style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Files -> {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(appText("숨김 파일 표시"), Modifier.weight(1f))
                                        Switch(checked = display.showHidden, onCheckedChange = display.changeHidden, modifier = Modifier.semantics { contentDescription = appText("숨김 파일 표시") })
                                    }
                                    Text(appText("이름이 점(.)으로 시작하는 항목을 로컬·네트워크 목록에 표시합니다. 숨겨도 기존 선택은 유지되며 선택 개수에 포함됩니다."))
                                    Text(appText("삭제 전에는 항상 확인합니다. 원본을 휴지통에 보관하는 기능은 아직 지원하지 않습니다."), style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Connections -> {
                                    Text(appText("추가 폴더 연결 {0}개 · 저장한 WebDAV {1}개", roots.size, profiles.profiles.size))
                                    Text(appText("내부·외부 저장소와 원격 연결은 사이드바에서 엽니다. WebDAV 메뉴의 ‘저장한 연결’에서 편집·삭제할 수 있습니다."))
                                    OutlinedButton(enabled = !operationsBusy, onClick = { page = SettingsPage.Permissions }) { Text(appText("폴더 접근 관리")) }
                                    Text(appText("연결 정보는 이 기기에 암호화해 저장합니다. 비밀번호는 연결별로 저장 여부를 선택합니다. 앱 삭제 시 저장한 연결과 설정도 삭제됩니다."), style = MaterialTheme.typography.bodySmall)
                                }
                                SettingsPage.Permissions -> {
                                    Text(if (broadAccess) appText("전체 파일 접근 · 허용됨") else appText("전체 파일 접근 · 허용되지 않음"), style = MaterialTheme.typography.titleSmall)
                                    Text(appText("공유 저장소의 파일과 폴더를 관리합니다. 다른 앱의 비공개 데이터와 Android 보호 영역은 제한됩니다."))
                                    Button(enabled = !operationsBusy, onClick = requestStorageAccess) { Text(if (broadAccess) appText("저장소 권한 설정") else appText("전체 파일 접근 허용")) }
                                    HorizontalDivider()
                                    Text(appText("추가 폴더 연결"), style = MaterialTheme.typography.titleSmall)
                                    Text(appText("전체 접근을 사용하지 않거나 다른 앱의 문서 저장소를 연결할 때 폴더를 선택합니다. 기존 연결은 유지됩니다."), style = MaterialTheme.typography.bodySmall)
                                    Text(appText("네트워크: 서버 연결에 사용 · 인터넷 권한은 별도 승인 없이 제공됩니다."), style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(enabled = !operationsBusy, onClick = {
                                        picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION))
                                    }) { Text(appText("추가 저장소 연결")) }
                                    if (roots.isEmpty()) Text(appText("추가한 폴더가 없습니다."))
                                    roots.forEach { permission ->
                                        Column {
                                            Text(runCatching { android.provider.DocumentsContract.getTreeDocumentId(permission.uri) }.getOrDefault(appText("기기 폴더")))
                                            Text(if (permission.isWritePermission) appText("읽기·쓰기 허용") else appText("읽기 허용"), style = MaterialTheme.typography.bodySmall)
                                            TextButton(enabled = !operationsBusy, onClick = { revoke = permission.uri }) { Text(appText("접근 해제")) }
                                        }
                                    }
                                    OutlinedButton(onClick = { launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) { Text(appText("Android 앱 설정 열기")) }
                                }
                                SettingsPage.Updates -> {
                                    Text(appText("설치 버전 {0} · build{1}", info.versionName, version))
                                    val checked = releaseState as? ReleaseCheckState.Checked
                                    val release = checked?.release
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                                        when (val state = releaseState) {
                                            ReleaseCheckState.Idle -> Text(appText("업데이트 확인을 눌러 공개된 최신 버전을 확인하세요."))
                                            ReleaseCheckState.Checking -> {
                                                Text(appText("업데이트 확인 중…"))
                                                LinearProgressIndicator(Modifier.fillMaxWidth())
                                            }
                                            is ReleaseCheckState.Checked -> {
                                                if (state.release == null) Text(appText("아직 공개된 릴리스가 없습니다.")) else {
                                                    Text(appText(when (state.release.compare(version)) {
                                                        ReleaseComparison.NEWER_AVAILABLE -> "새 버전이 있습니다."
                                                        ReleaseComparison.UP_TO_DATE -> "최신 버전입니다."
                                                        ReleaseComparison.AHEAD_OF_PUBLIC -> "공개 버전보다 새로운 빌드입니다."
                                                    }), style = MaterialTheme.typography.titleMedium)
                                                    Text(appText("공개 최신 버전 {0} · build{1}", state.release.versionName, state.release.versionCode), style = MaterialTheme.typography.bodyMedium)
                                                }
                                            }
                                            is ReleaseCheckState.Failed -> Text(appText(when (state.problem) {
                                                ReleaseProblem.NETWORK -> "업데이트를 확인하지 못했습니다. 인터넷 연결을 확인한 뒤 다시 시도하세요."
                                                ReleaseProblem.RATE_LIMIT -> "업데이트 확인 요청이 많습니다. 잠시 후 다시 시도하세요."
                                                ReleaseProblem.INVALID_RELEASE -> "공개 릴리스의 업데이트 파일 정보를 확인하지 못했습니다. 전체 릴리스에서 확인해 주세요."
                                            }), color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    if (release != null && release.compare(version) == ReleaseComparison.NEWER_AVAILABLE) {
                                        Button(enabled = !checkingApk && !operationsBusy, onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse(release.downloadUrl))) }) {
                                            Text(appText("새 버전 다운로드"))
                                        }
                                        Text(appText("브라우저에서 APK를 내려받은 뒤 아래 ‘다운로드한 APK로 설치’를 선택하세요."), style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(enabled = releaseState != ReleaseCheckState.Checking && !checkingApk, onClick = ::checkRelease) {
                                        Text(appText(when (releaseState) {
                                            ReleaseCheckState.Idle -> "업데이트 확인"
                                            ReleaseCheckState.Checking -> "업데이트 확인 중…"
                                            is ReleaseCheckState.Failed -> "다시 확인"
                                            else -> "다시 확인"
                                        }))
                                    }
                                    if (release != null) TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse(release.pageUrl))) }) { Text(appText("변경 내용 보기")) }
                                    Text(appText("확인 버튼을 누를 때만 GitHub의 공개 릴리스를 조회합니다."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    HorizontalDivider()
                                    Text(appText("직접 설치"), style = MaterialTheme.typography.titleSmall)
                                    OutlinedButton(enabled = !checkingApk && !operationsBusy && releaseState != ReleaseCheckState.Checking, onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive")) }) {
                                        Text(if (checkingApk) appText("APK 확인 중…") else appText("다운로드한 APK로 설치"))
                                    }
                                    if (checkingApk) LinearProgressIndicator(Modifier.fillMaxWidth())
                                    Text(appText("공식 FilePocket의 더 높은 버전만 설치할 수 있습니다."), style = MaterialTheme.typography.bodySmall)
                                    TextButton(enabled = !checkingApk, onClick = { launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))) }) { Text(appText("설치 권한 설정")) }
                                    Text(appText("실제 설치와 설치 권한 승인은 Android 시스템 화면에서 직접 확인합니다."), style = MaterialTheme.typography.bodySmall)
                                    TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse(ReleaseUpdates.RELEASES_URL))) }) { Text(appText("전체 릴리스 보기")) }
                                }
                                SettingsPage.Licenses -> {
                                    if (licenseDetail != null) {
                                        TextButton(onClick = { licenseDetail = null }) { Text(appText("라이브러리 목록")) }
                                        SelectionContainer { Text(licenseDetail!!, style = MaterialTheme.typography.bodySmall) }
                                    } else {
                                        Text(appText("앱에 포함된 런타임 라이브러리 {0}개. 각 항목을 누르면 라이선스 전문을 오프라인에서 볼 수 있습니다.", catalog.length()), style = MaterialTheme.typography.bodySmall)
                                        for (i in 0 until catalog.length()) {
                                            val library = catalog.getJSONObject(i)
                                            TextButton(onClick = { licenseDetail = library.getString("coordinate") + "\n\n" + library.getString("attribution") + "\n\n" + library.optString("licenseBody", licenseText) + if (library.has("extraLicense")) "\n\n" + context.assets.open(library.getString("extraLicense")).bufferedReader().use { it.readText() } else "" }) { Text(library.getString("coordinate"), style = MaterialTheme.typography.bodySmall) }
                                        }
                                    }
                                }
                                SettingsPage.About -> {
                                    Text(appText("파일포켓"), style = MaterialTheme.typography.titleLarge)
                                    TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/heemoonc/FilePocket/blob/main/docs/" + if (AppText.language == AppLanguage.Korean) "USER_GUIDE.ko.md" else "USER_GUIDE.md"))) }) { Text(appText("사용 설명서")) }
                                    Text(appText("버전 {0} · build{1}", info.versionName, version))
                                    Text(appText("Kotlin · Jetpack Compose\nAndroid 8.0 이상"))
                                    Text(appText("파일 탐색·두 창 간 복사와 이동·WebDAV·SMB·FTP·FTPS·SFTP를 지원합니다. 클라우드는 Android 저장소 제공 앱으로 연결합니다."))
                                    Text(appText("파일 작업과 설정은 기기에 저장됩니다. 서버 파일과 인증 정보는 사용자가 지정한 서버로 전송합니다. 앱 자체 분석·광고 SDK는 포함하지 않습니다."), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                message?.let { Text(it, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.primary); TextButton(onClick = { message = null }) { Text(appText("확인")) } }
            }
        }
    }
    revoke?.let { uri ->
        AlertDialog(onDismissRequest = { revoke = null }, title = { Text(appText("폴더 접근을 해제할까요?")) }, text = { Text(appText("파일은 삭제하지 않습니다. 이 폴더를 다시 사용하려면 시스템 화면에서 접근을 허용해야 합니다.")) },
            confirmButton = { TextButton(onClick = {
                try {
                    val permission = roots.first { it.uri == uri }
                    val flags = (if (permission.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or (if (permission.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                    context.contentResolver.releasePersistableUriPermission(uri, flags)
                    revision++; onRootsChanged()
                } catch (_: Exception) { message = appText("폴더 접근을 해제하지 못했습니다.") }
                revoke = null
            }) { Text(appText("접근 해제")) } }, dismissButton = { TextButton(onClick = { revoke = null }) { Text(appText("취소")) } })
    }
}
