package com.filepocket.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Small decoded images only; no full-size originals retained and no network fetches. */
private object Thumbnails {
    val permits = Semaphore(3)
    val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    fun decode(model: FilesModel, d: Doc): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        model.input(d.uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 384) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = model.input(d.uri).use { BitmapFactory.decodeStream(it, null, options) } ?: return null
        val orientation = runCatching { model.input(d.uri).use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) } }.getOrDefault(1)
        val matrix = Matrix().apply {
            when (orientation) {
                2 -> setScale(-1f, 1f)
                3 -> setRotate(180f)
                4 -> setScale(1f, -1f)
                5 -> { setRotate(90f); postScale(-1f, 1f) }
                6 -> setRotate(90f)
                7 -> { setRotate(-90f); postScale(-1f, 1f) }
                8 -> setRotate(-90f)
            }
        }
        return if (matrix.isIdentity) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

@Composable internal fun FileThumbnail(model: FilesModel, d: Doc, modifier: Modifier = Modifier) {
    val key = "${d.uri}|${d.modified}|${d.size}"
    val imageFile = !d.dir && d.canTransfer && (d.mime.startsWith("image/") || FileRules.category(d.mime, d.name) == "사진")
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = key, key2 = imageFile) {
        value = null
        if (imageFile) {
            value = Thumbnails.cache.get(key) ?: withContext(Dispatchers.IO) {
                Thumbnails.permits.withPermit {
                    ensureActive()
                    val decoded = try { Thumbnails.decode(model, d) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                    ensureActive()
                    decoded?.also { Thumbnails.cache.put(key, it) }
                }
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        val loaded = bitmap
        if (loaded != null) Image(loaded.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else Box(Modifier.graphicsLayer(scaleX = 2f, scaleY = 2f)) { FileGlyph(d.dir, d.name, d.mime) }
    }
}
