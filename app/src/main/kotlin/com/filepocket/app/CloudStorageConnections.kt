package com.filepocket.app

import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

internal enum class CloudService(val label: String, val packageName: String) {
    GOOGLE("Google Drive", "com.google.android.apps.docs"),
    ONEDRIVE("OneDrive", "com.microsoft.skydrive"), DROPBOX("Dropbox", "com.dropbox.android")
}

/** Uses the provider's own login and Android URI grant; never requests a cloud password. */
@Composable internal fun CloudStorageConnections(enabled: Boolean, onConnected: (Uri, Int) -> Unit) {
    val context = LocalContext.current
    var service by remember { mutableStateOf<CloudService?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var selecting by remember { mutableStateOf<CloudService?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val chosen = selecting; selecting = null
        if (result.resultCode == Activity.RESULT_OK) result.data?.let { data -> data.data?.let { uri ->
            val providerPackage = context.packageManager.resolveContentProvider(uri.authority.orEmpty(), 0)?.packageName
            if (chosen == null || providerPackage != chosen.packageName) {
                message = appText("선택한 서비스의 폴더를 골라 주세요. 다른 저장소의 접근 권한은 저장하지 않았습니다.")
            } else onConnected(uri, data.flags)
        } }
    }
    Text(appText("클라우드 · Android 저장소 제공 앱으로 연결"), style = MaterialTheme.typography.labelMedium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        CloudService.entries.forEach { cloud -> TextButton(enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 48.dp), onClick = { service = cloud }) { Text(cloud.label) } }
    }
    service?.let { cloud ->
        AlertDialog(onDismissRequest = { service = null }, title = { Text(cloud.label) },
            text = { Text(appText("공식 앱에서 로그인한 뒤 Android 폴더 선택 화면에서 해당 서비스를 선택하세요. 공식 앱이 폴더 접근을 제공하는 경우에만 연결할 수 있습니다. 파일포켓 자체 계정 로그인은 개발자 앱 등록 후 지원할 수 있습니다.")) },
            confirmButton = { TextButton(onClick = {
                service = null
                val providers = context.packageManager.queryIntentContentProviders(Intent("android.content.action.DOCUMENTS_PROVIDER"), 0)
                val provider = providers.mapNotNull { it.providerInfo }.firstOrNull { it.packageName == cloud.packageName }
                if (provider == null) message = appText("이 기기에서 {0}의 Android 폴더 제공 기능을 찾을 수 없습니다. 공식 앱 설치·로그인 및 저장소 제공 여부를 확인해 주세요.", cloud.label)
                else {
                    selecting = cloud
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION)
                    intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildRootsUri(provider.authority))
                    try { picker.launch(intent) } catch (_: android.content.ActivityNotFoundException) { message = appText("Android 폴더 선택 화면을 열 수 없습니다.") }
                }
            }) { Text(appText("Android에서 폴더 연결")) } },
            dismissButton = { TextButton(onClick = { service = null }) { Text(appText("취소")) } })
    }
    message?.let { value -> AlertDialog(onDismissRequest = { message = null }, title = { Text(appText("클라우드 연결")) }, text = { Text(value) }, confirmButton = { TextButton(onClick = { message = null }) { Text(appText("확인")) } }) }
}
