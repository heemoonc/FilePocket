package com.filepocket.app

import android.net.Uri
import android.provider.DocumentsContract as DC
import java.io.IOException

/** All writes are confined to one newly-created child folder, for native and SAF storage. */
internal object ZipExtraction {
    fun destination(storage: LocalStorage, uri: Uri): Uri = storage.resolve(
        if (uri.scheme == "content" && "document" !in uri.pathSegments) DC.buildDocumentUriUsingTree(uri, DC.getTreeDocumentId(uri)) else uri)
    fun extract(storage: LocalStorage, archive: ZipArchive, name: String, destination: Uri, check: () -> Unit): String {
        val parent = destination(storage, destination)
        if (!storage.read(parent).canCreate) throw IOException(appText("대상 폴더에 새 파일을 만들 수 없습니다."))
        val base = name.substringBeforeLast('.', name).take(180).ifBlank { appText("압축 해제") }
        val used = storage.children(parent).map { it.name.lowercase(java.util.Locale.ROOT) }.toSet()
        var folderName = base; var number = 1
        while (folderName.lowercase(java.util.Locale.ROOT) in used) { folderName = "${base} (${number++})" }
        if (!FileRules.validName(folderName)) throw IOException(appText("ZIP 파일 이름을 변경한 후 다시 시도해 주세요."))
        check()
        val root = storage.create(parent, DC.Document.MIME_TYPE_DIR, folderName)
        try {
            val directories = mutableMapOf("" to root)
            archive.extract(directory = { path ->
                val parentPath = path.substringBeforeLast('/', "")
                directories[path] = storage.create(directories.getValue(parentPath), DC.Document.MIME_TYPE_DIR, path.substringAfterLast('/'))
            }, output = { path ->
                val filename = path.substringAfterLast('/')
                val mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(filename.substringAfterLast('.', "").lowercase()) ?: "application/octet-stream"
                val file = storage.create(directories.getValue(path.substringBeforeLast('/', "")), mime, filename)
                storage.output(file)
            }, check = check)
            check()
            return folderName
        } catch (e: Exception) {
            try { if (!storage.delete(root)) throw IOException("cleanup") }
            catch (_: Exception) { throw IOException(appText("압축 풀기가 중단됐으며 미완성 폴더가 남아 있을 수 있습니다: {0}", folderName), e) }
            throw e
        }
    }
}
