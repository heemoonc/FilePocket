package com.filepocket.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract as DC
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.*

/** One dispatch point for direct shared storage and existing SAF providers. */
internal class LocalStorage(private val context: Context) {
    private val resolver = context.contentResolver
    var volumes = StorageAccess.volumes(context); private set
    private fun volumeLabels() = volumes.associate { volume ->
        runCatching { volume.directory.canonicalPath }.getOrDefault(volume.directory.absolutePath) to volume.label
    }
    private var nativeLabels = volumeLabels()
    fun refresh() { volumes = StorageAccess.volumes(context); nativeLabels = volumeLabels() }
    val native = NativeFileStore({ volumes.map { it.directory } }, { StorageAccess.granted(context) })
    fun direct(uri: Uri) = uri.scheme == "file"
    fun file(uri: Uri): File = File(uri.path ?: throw IOException(appText("파일 위치를 확인해 주세요.")))
    fun nativeEquivalent(uri: Uri): File? = runCatching {
        if (direct(uri)) return@runCatching file(uri)
        if (uri.authority != "com.android.externalstorage.documents") return@runCatching null
        val id = if (DC.isDocumentUri(context, uri)) DC.getDocumentId(uri) else DC.getTreeDocumentId(uri)
        val volume = id.substringBefore(':')
        val root = volumes.firstOrNull {
            (volume == "primary" && it.directory == android.os.Environment.getExternalStorageDirectory()) || it.directory.name.equals(volume, true)
        } ?: return@runCatching null
        File(root.directory, id.substringAfter(':', ""))
    }.getOrNull()
    fun available(uri: Uri): Boolean {
        if (direct(uri)) return native.root(file(uri)) != null
        if (uri.authority != "com.android.externalstorage.documents") return true
        val id = runCatching { if (DC.isDocumentUri(context, uri)) DC.getDocumentId(uri) else DC.getTreeDocumentId(uri) }.getOrNull() ?: return false
        val primary = android.os.Environment.getExternalStorageDirectory()
        return MountedVolumeIds.contains(id, volumes.map { if (it.directory == primary) "primary" else it.directory.name })
    }
    fun resolve(uri: Uri): Uri {
        if (!StorageAccess.granted(context)) return uri
        val equivalent = nativeEquivalent(uri) ?: return uri
        return if (runCatching { native.read(equivalent).let { it.readable && (!it.directory || it.writable) } }.getOrDefault(false)) Uri.fromFile(equivalent) else uri
    }
    fun folderUri(uri: Uri): Uri = resolve(
        if (uri.scheme == "content" && DC.isTreeUri(uri) && !DC.isDocumentUri(context, uri))
            DC.buildDocumentUriUsingTree(uri, DC.getTreeDocumentId(uri)) else uri)
    fun identity(uri: Uri): LocalFolderId = nativeEquivalent(uri)?.let { LocalFolderId("file", it.canonicalPath) }
        ?: LocalFolderId(uri.authority.orEmpty(), if (DC.isDocumentUri(context, uri)) DC.getDocumentId(uri) else DC.getTreeDocumentId(uri))
    fun same(a: Uri, b: Uri) = identity(a) == identity(b)
    fun label(uri: Uri): String = if (direct(uri)) volumes.firstOrNull { it.directory.canonicalFile == file(uri).canonicalFile }?.label ?: file(uri).name
        else runCatching { DC.getTreeDocumentId(uri).substringAfter(':').trimEnd('/').substringAfterLast('/').ifEmpty { appText("저장소") } }.getOrDefault(appText("추가 폴더"))
    private fun doc(entry: NativeEntry): Doc {
        val flags = (if (entry.directory && entry.writable) DC.Document.FLAG_DIR_SUPPORTS_CREATE else 0) or
            (if (entry.mutable) DC.Document.FLAG_SUPPORTS_DELETE or DC.Document.FLAG_SUPPORTS_RENAME else 0)
        val uri = Uri.fromFile(entry.file)
        val mime = if (entry.directory) DC.Document.MIME_TYPE_DIR else MimeTypeMap.getSingleton().getMimeTypeFromExtension(entry.file.extension.lowercase(java.util.Locale.ROOT)) ?: "application/octet-stream"
        return Doc(uri, nativeLabels[entry.file.absolutePath] ?: entry.file.name, mime, entry.size, entry.modified, flags, entry.readable)
    }
    private fun document(uri: Uri, c: android.database.Cursor): Doc {
        fun string(name: String, fallback: String): String { val index = c.getColumnIndex(name); return if (index < 0 || c.isNull(index)) fallback else c.getString(index) }
        fun number(name: String): Long { val index = c.getColumnIndex(name); return if (index < 0 || c.isNull(index)) 0L else c.getLong(index) }
        val flag = c.getColumnIndex(DC.Document.COLUMN_FLAGS)
        return Doc(uri, string(DC.Document.COLUMN_DISPLAY_NAME, appText("이름 없음")), string(DC.Document.COLUMN_MIME_TYPE, "application/octet-stream"),
            number(DC.Document.COLUMN_SIZE), number(DC.Document.COLUMN_LAST_MODIFIED), flag.takeIf { it >= 0 && !c.isNull(it) }?.let { c.getInt(it) })
    }
    fun read(uri: Uri): Doc {
        if (direct(uri)) return doc(native.read(file(uri)))
        return resolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) throw IOException(appText("폴더에 접근할 수 없습니다."))
            document(uri, c)
        } ?: throw IOException(appText("폴더에 접근할 수 없습니다."))
    }
    fun children(uri: Uri): List<Doc> {
        if (direct(uri)) return native.list(file(uri)).map { doc(it) }
        val result = mutableListOf<Doc>()
        val childUri = DC.buildChildDocumentsUriUsingTree(uri, DC.getDocumentId(uri))
        val columns = arrayOf(DC.Document.COLUMN_DOCUMENT_ID, DC.Document.COLUMN_DISPLAY_NAME, DC.Document.COLUMN_MIME_TYPE,
            DC.Document.COLUMN_SIZE, DC.Document.COLUMN_LAST_MODIFIED, DC.Document.COLUMN_FLAGS)
        resolver.query(childUri, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) result += document(DC.buildDocumentUriUsingTree(uri, cursor.getString(0)), cursor)
        } ?: throw IOException(appText("목록을 읽을 수 없습니다."))
        return result
    }
    fun create(parent: Uri, mime: String, name: String): Uri {
        if (direct(parent)) return Uri.fromFile(native.create(file(parent), name, mime == DC.Document.MIME_TYPE_DIR))
        val created = DC.createDocument(resolver, parent, mime, name) ?: throw IOException(appText("항목을 만들지 못했습니다."))
        try {
            if (read(created).name != name) throw IOException(appText("파일 제공자가 대상 이름을 변경했습니다. 다시 확인해 주세요."))
            return created
        } catch (e: Exception) {
            try { if (!delete(created)) throw IOException() }
            catch (_: Exception) { throw IOException(appText("항목 생성 확인 실패. 대상 폴더에 미완성 항목이 남아 있을 수 있습니다."), e) }
            throw e
        }
    }
    fun iconDescriptor(uri: Uri): android.os.ParcelFileDescriptor {
        if (direct(uri)) {
            val entry = native.read(file(uri))
            if (!entry.readable || entry.directory) throw IOException("Unreadable archive")
            return android.os.ParcelFileDescriptor.open(entry.file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
        }
        return resolver.openFileDescriptor(uri, "r") ?: throw IOException("Unreadable archive")
    }
    fun input(uri: Uri): InputStream = if (direct(uri)) native.input(file(uri)) else resolver.openInputStream(uri) ?: throw IOException(appText("원본 파일을 열 수 없습니다."))
    fun output(uri: Uri): OutputStream = if (direct(uri)) native.output(file(uri)) else resolver.openOutputStream(uri, "w") ?: throw IOException(appText("대상 파일을 열 수 없습니다."))
    fun delete(uri: Uri) = if (direct(uri)) native.delete(file(uri)) else DC.deleteDocument(resolver, uri)
    fun rename(uri: Uri, name: String): Uri = if (direct(uri)) Uri.fromFile(native.rename(file(uri), name))
        else DC.renameDocument(resolver, uri, name) ?: throw IOException(appText("이름을 변경하지 못했습니다."))
    fun size(uri: Uri): Long? = if (direct(uri)) native.read(file(uri)).size else resolver.query(uri, arrayOf(DC.Document.COLUMN_SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0).takeIf { it >= 0 } else null }
    fun share(uri: Uri): Uri {
        if (!direct(uri)) return uri
        val entry = native.read(file(uri))
        if (!entry.readable || entry.directory) throw IOException(appText("파일을 열 수 없습니다."))
        return FileProvider.getUriForFile(context, context.packageName + ".files", entry.file)
    }
}
