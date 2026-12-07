package com.filepocket.app

import android.app.Application
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.util.UUID
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

internal class DavProfilesModel(app: Application) : AndroidViewModel(app) {
    var profiles by mutableStateOf<List<DavProfile>>(emptyList()); private set
    var busy by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set
    private var readable = false
    // noBackupFilesDir excludes even device-to-device transfer of this encrypted store.
    private val file = AtomicFile(File(app.noBackupFilesDir, "webdav-profiles.bin"))
    private fun key(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        if (!create) throw IOException(appText("저장 키를 사용할 수 없습니다."))
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }
    init {
        viewModelScope.launch {
            try {
                profiles = withContext(Dispatchers.IO) {
                    if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) emptyList()
                    else file.openRead().use { input ->
                        val bytes = input.readBytesLimited()
                        DavProfileCodec.decode(DavProfileCipher.decrypt(bytes, key(false)))
                    }
                }
                readable = true
            } catch (_: Exception) { error = appText("저장한 연결을 열지 못했습니다. 기존 저장 내용은 변경하지 않았습니다. 기기 키 또는 저장 파일을 확인해 주세요.") }
            finally { busy = false }
        }
    }
    suspend fun save(id: String?, name: String, url: String, username: String, password: String?, options: Map<String, String> = emptyMap()): DavProfile = withContext(Dispatchers.Main.immediate) {
        if (busy) throw IOException(appText("다른 연결을 저장하고 있습니다. 잠시 후 다시 시도해 주세요."))
        if (!readable) throw IOException(appText("기존 연결을 읽을 수 없어 덮어쓰지 않았습니다."))
        val title = name.trim()
        if (title.isBlank() || title.length > 80) throw IOException(appText("연결 이름은 1~80자로 입력해 주세요."))
        val item = DavProfile(id ?: UUID.randomUUID().toString(), title, url, username, password, options)
        val next = if (id != null && profiles.any { it.id == id }) profiles.map { if (it.id == id) item else it } else profiles + item
        busy = true; error = null
        try {
            // Finish a small durable save and its in-memory publication together.
            // Cancellation after this point prevents opening, but may retain the saved profile.
            withContext(NonCancellable) {
                withContext(Dispatchers.IO) { writeProfiles(next) }
                profiles = next
            }
            item
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            throw IOException(appText("연결을 저장하지 못했습니다. 기존 저장 내용은 유지됩니다."))
        } finally { busy = false }
    }
    fun remove(id: String) { if (!busy && readable) persist(profiles.filterNot { it.id == id }) }
    fun dismissError() { error = null }
    private fun persist(next: List<DavProfile>, onSaved: () -> Unit = {}) {
        busy = true; error = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { writeProfiles(next) }
                profiles = next
                onSaved()
            } catch (_: Exception) { error = appText("연결을 저장하지 못했습니다. 기존 저장 내용은 유지됩니다.") }
            finally { busy = false }
        }
    }
    private fun writeProfiles(next: List<DavProfile>) {
        val bytes = DavProfileCipher.encrypt(DavProfileCodec.encode(next), key(true))
        val output = file.startWrite()
        try { output.write(bytes); file.finishWrite(output) }
        catch (e: Exception) { file.failWrite(output); throw e }
    }
    private fun java.io.InputStream.readBytesLimited(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) { val n = read(buffer); if (n < 0) break; if (out.size() + n > 8 * 1024 * 1024) throw IOException(appText("저장 파일 크기 초과")); out.write(buffer, 0, n) }
        return out.toByteArray()
    }
    companion object { private const val ALIAS = "filepocket-webdav-profiles-v1" }
}
