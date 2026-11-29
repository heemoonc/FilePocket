package com.filepocket.app

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import java.io.FileNotFoundException
import java.io.IOException

/** Only temporary per-URI read grants are exposed to a selected media player. */
class WebDavMediaProvider : ContentProvider() {
    override fun onCreate() = true
    private fun token(uri: Uri): String {
        if (uri.scheme != "content" || uri.authority != context!!.packageName + ".stream" ||
            uri.pathSegments.size != 2 || uri.pathSegments[0] != "media" || uri.query != null || uri.fragment != null)
            throw FileNotFoundException("Invalid stream URI")
        return uri.pathSegments[1]
    }
    private fun source(uri: Uri) = MediaStreamRegistry.shared.find(token(uri)) ?: throw FileNotFoundException("Stream expired")
    override fun getType(uri: Uri) = source(uri).mime
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val source = source(uri)
        val columns = projection?.toList() ?: listOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns.toTypedArray(), 1).apply { addRow(columns.map {
            when (it) { OpenableColumns.DISPLAY_NAME -> source.name; OpenableColumns.SIZE -> source.size; else -> null }
        }) }
    }
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read only")
        val token = token(uri)
        val lease = try { MediaStreamRegistry.shared.acquire(token) } catch (_: IOException) { throw FileNotFoundException("Stream unavailable") }
        val source = lease.source
        val thread = HandlerThread("WebDAV-media")
        try {
            thread.start()
            val reader = DavMediaReader(source)
            return context!!.getSystemService(StorageManager::class.java).openProxyFileDescriptor(
                ParcelFileDescriptor.MODE_READ_ONLY, object : ProxyFileDescriptorCallback() {
                    override fun onGetSize() = source.size
                    override fun onRead(offset: Long, size: Int, data: ByteArray): Int = try { reader.read(offset, size, data) }
                        catch (_: Exception) { throw ErrnoException("WebDAV read", OsConstants.EIO) }
                    override fun onRelease() { lease.close(); thread.quitSafely() }
                }, Handler(thread.looper))
        } catch (_: Exception) {
            lease.close(); thread.quitSafely()
            throw FileNotFoundException("Unable to open stream")
        }
    }
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException("Read only")
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException("Read only")
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException("Read only")
}
