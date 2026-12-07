package com.filepocket.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.io.File

internal data class SharedVolume(val directory: File, val label: String)
internal data class StorageLocation(val uri: Uri, val label: String, val direct: Boolean, val available: Boolean, val network: Boolean = false)

internal val LocalStorageLocationsChanged = staticCompositionLocalOf<() -> Unit> { {} }

internal val LocalStorageAccess = staticCompositionLocalOf<() -> Unit> { {} }

internal object StorageAccess {
    fun granted(context: Context): Boolean = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    fun volumes(context: Context): List<SharedVolume> {
        val manager = context.getSystemService(StorageManager::class.java)
        val volumes = manager.storageVolumes
        val result = mutableListOf(SharedVolume(Environment.getExternalStorageDirectory(), appText("내부 저장소")))
        if (Build.VERSION.SDK_INT >= 30) {
            volumes.filter { it.state == Environment.MEDIA_MOUNTED || it.state == Environment.MEDIA_MOUNTED_READ_ONLY }.forEach { volume ->
                volume.directory?.let { result += SharedVolume(it, if (volume.isPrimary) appText("내부 저장소") else volume.getDescription(context)) }
            }
        } else {
            context.getExternalFilesDirs(null).filterNotNull().forEach { dir ->
                val root = File(dir.absolutePath.substringBefore("/Android/"))
                val state = Environment.getExternalStorageState(root)
                if (state == Environment.MEDIA_MOUNTED || state == Environment.MEDIA_MOUNTED_READ_ONLY)
                    result += SharedVolume(root, if (root == result.first().directory) appText("내부 저장소") else appText("외부 저장소 · {0}", root.name))
            }
        }
        return result.distinctBy { it.directory.absolutePath }
    }
}

/** Only opens the system permission UI. Never grants access itself. */
@Composable internal fun rememberStorageAccessRequest(onChanged: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val updated by rememberUpdatedState(onChanged)
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { updated() }
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { updated() }
    return {
        if (Build.VERSION.SDK_INT >= 30) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
            try { settings.launch(intent) }
            catch (_: android.content.ActivityNotFoundException) { settings.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
        } else permissions.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
    }
}
