package com.filepocket.app

import android.content.Context
import android.net.Uri
import java.io.IOException

/** Uses the same storage boundaries and existing SAF grants as the main browser. */
internal class DocumentFolderSource(private val context: Context, private val storage: LocalStorage) : FolderPickerSource {
    private fun normalized(id: String): Uri = storage.folderUri(Uri.parse(id))
    private fun folder(doc: Doc): FolderPlace {
        if (!doc.dir) throw IOException(appText("폴더가 아닙니다."))
        val writeGranted = storage.direct(doc.uri) || context.checkUriPermission(doc.uri,
            android.os.Process.myPid(), android.os.Process.myUid(), android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return FolderPlace(doc.uri.toString(), doc.name, readable = doc.readable,
            writable = doc.readable && doc.canCreate && writeGranted)
    }
    override suspend fun roots(): List<FolderPlace> {
        storage.refresh()
        val broad = StorageAccess.granted(context)
        val native = storage.volumes.map { volume ->
            FolderPlace(Uri.fromFile(volume.directory).toString(), volume.label, readable = broad, requiresAccess = !broad)
        }
        val granted = context.contentResolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri }
            .filter { storage.available(it) && (!broad || storage.resolve(it) == it) }
            .map { FolderPlace(normalized(it.toString()).toString(), storage.label(it)) }
        return (native + granted).distinctBy { it.id }
    }
    override suspend fun initialPath(id: String): List<FolderPlace> {
        val uri = normalized(id)
        if (!storage.direct(uri)) return listOf(folder(storage.read(uri)))
        val file = storage.file(uri)
        val root = storage.native.root(file) ?: throw IOException(appText("저장소 위치를 확인해 주세요."))
        return generateSequence(file) { current -> current.parentFile?.takeIf { current != root } }
            .toList().asReversed().map { folder(storage.read(Uri.fromFile(it))) }
    }
    override suspend fun inspect(id: String): FolderPlace = folder(storage.read(normalized(id))).also {
        if (!it.readable) throw IOException(appText("보호된 폴더이거나 읽기 권한이 없습니다."))
    }
    override suspend fun children(id: String): List<FolderPlace> = storage.children(normalized(id)).filter { it.dir }.map(::folder)
}
