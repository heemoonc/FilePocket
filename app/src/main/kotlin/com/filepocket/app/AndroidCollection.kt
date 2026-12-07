package com.filepocket.app

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException

/** Virtual destinations have no writable directory and can never be paste targets. */
internal enum class AndroidCollection(val label: String, val symbol: BrowserSymbol) {
    IMAGES("이미지", BrowserSymbol.Image), VIDEOS("동영상", BrowserSymbol.Video), RECENT("새 파일", BrowserSymbol.Clock);

    val uri: Uri get() = Uri.parse("filepocket-collection://android/${name.lowercase(java.util.Locale.ROOT)}")
    fun folder() = Doc(uri, appText(label), DocumentsContract.Document.MIME_TYPE_DIR, 0, 0, flags = 0)


    fun query(sdk: Int, nowMillis: Long): CollectionQuery {
        val conditions = mutableListOf("${MediaStore.Files.FileColumns.MEDIA_TYPE} != ?")
        val args = mutableListOf(MediaStore.Files.FileColumns.MEDIA_TYPE_PLAYLIST.toString())
        when (this) {
            AndroidCollection.IMAGES -> { conditions += "${MediaStore.Files.FileColumns.MEDIA_TYPE} = ?"; args += MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString() }
            AndroidCollection.VIDEOS -> { conditions += "${MediaStore.Files.FileColumns.MEDIA_TYPE} = ?"; args += MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString() }
            AndroidCollection.RECENT -> { conditions += "${MediaStore.MediaColumns.DATE_ADDED} >= ?"; args += (nowMillis / 1000 - 7 * 24 * 60 * 60).toString() }
        }
        if (sdk >= 29) conditions += "${MediaStore.MediaColumns.IS_PENDING} = 0"
        if (sdk >= 30) conditions += "${MediaStore.MediaColumns.IS_TRASHED} = 0"
        return CollectionQuery(conditions.joinToString(" AND "), args)
    }
    companion object {
        fun from(uri: Uri?): AndroidCollection? = entries.firstOrNull { it.uri == uri }
    }
}

internal data class CollectionQuery(val selection: String, val args: List<String>)

/** Read Android's index, then validate every path through the same native-storage gate as normal browsing. */
internal class AndroidCollections(private val context: Context, private val storage: LocalStorage) {
    @Suppress("DEPRECATION")
    suspend fun list(kind: AndroidCollection): List<Doc> {
        if (!StorageAccess.granted(context)) throw IOException(appText("전체 파일 접근을 허용해 주세요."))
        val spec = kind.query(Build.VERSION.SDK_INT, System.currentTimeMillis())
        val result = LinkedHashMap<String, Doc>()
        val query = context.contentResolver.query(MediaStore.Files.getContentUri("external"),
            arrayOf(MediaStore.MediaColumns.DATA), spec.selection, spec.args.toTypedArray(),
            "${MediaStore.MediaColumns.DATE_ADDED} DESC") ?: throw IOException(appText("목록을 읽을 수 없습니다."))
        query.use { cursor ->
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val path = cursor.getString(0) ?: continue
                val file = File(path)
                // No stale rows, protected folders, symlink entries, or unmounted volumes.
                val doc = runCatching { storage.read(Uri.fromFile(file)) }.getOrNull() ?: continue
                if (!doc.dir && doc.readable) result[doc.uri.toString()] = doc
            }
        }
        return result.values.toList()
    }
}
