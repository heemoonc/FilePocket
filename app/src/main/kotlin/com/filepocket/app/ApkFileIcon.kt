package com.filepocket.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.system.Os
import android.system.OsConstants
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** No APK copies or remote downloads. Only seekable, already authorized local files. */
private object ApkFileIcons {
    val permits = Semaphore(2)
    val cache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    val misses = LruCache<String, Boolean>(128)
    @Suppress("DEPRECATION")
    fun decode(model: FilesModel, d: Doc): Bitmap? {
        val context = model.getApplication<android.app.Application>()
        return model.iconDescriptor(d.uri).use { descriptor ->
            // Providers may expose pipes. Package archives require random access.
            Os.lseek(descriptor.fileDescriptor, 0, OsConstants.SEEK_SET)
            val path = if (d.uri.scheme == "file") d.uri.path!! else "/proc/self/fd/${descriptor.fd}"
            val info = context.packageManager.getPackageArchiveInfo(path, 0)?.applicationInfo ?: return@use null
            if (info.icon == 0) return@use null
            info.sourceDir = path; info.publicSourceDir = path
            val drawable = info.loadIcon(context.packageManager)
            val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            val w = drawable.intrinsicWidth.coerceAtLeast(1); val h = drawable.intrinsicHeight.coerceAtLeast(1)
            val factor = 128f / maxOf(w, h)
            val width = (w * factor).toInt().coerceAtLeast(1); val height = (h * factor).toInt().coerceAtLeast(1)
            drawable.setBounds((128-width)/2, (128-height)/2, (128+width)/2, (128+height)/2)
            drawable.draw(Canvas(bitmap))
            bitmap
        }
    }
}

@Composable internal fun LocalDocGlyph(model: FilesModel, d: Doc, iconSize: Dp = 40.dp) {
    if (d.dir || !d.readable || FileIconStyle.of(d.name, d.mime).kind != FileIconKind.APK) {
        FileGlyph(d.dir, d.name, d.mime, iconSize); return
    }
    val density = LocalDensity.current
    val cacheKey = "${d.uri}|${d.modified}|${d.size}|${density.density}"
    key(cacheKey) {
        val bitmap by produceState(initialValue = ApkFileIcons.cache.get(cacheKey)) {
            if (value == null && ApkFileIcons.misses.get(cacheKey) != true) {
                delay(120) // scrolling past a row should not start expensive package parsing
                value = withContext(Dispatchers.IO) {
                    ApkFileIcons.permits.withPermit {
                        ensureActive()
                        val decoded = try { ApkFileIcons.decode(model, d) }
                            catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                        ensureActive()
                        if (decoded != null) ApkFileIcons.cache.put(cacheKey, decoded)
                        else ApkFileIcons.misses.put(cacheKey, true)
                        decoded
                    }
                }
            }
        }
        val loaded = bitmap
        if (loaded == null) FileGlyph(false, d.name, d.mime, iconSize)
        else Box(Modifier.size(iconSize * density.fontScale.coerceIn(1f, 1.5f)).clearAndSetSemantics { }) {
            Image(loaded.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)))
            Text("APK", color = Color.White, fontSize = 8.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd).background(Color(0xff334155), RoundedCornerShape(3.dp)).padding(horizontal = 3.dp, vertical = 1.dp))
        }
    }
}
