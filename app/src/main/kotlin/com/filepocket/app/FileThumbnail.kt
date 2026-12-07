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
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.sp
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
    val misses = LruCache<String, Boolean>(128)
    fun decode(model: FilesModel, d: Doc, check: () -> Unit): Bitmap? {
        if (ThumbnailKind.of(d.name, d.mime) == ThumbnailKind.SVG) {
            val bytes = model.input(d.uri).use { SvgThumbnailSource.read(it, check) }
            return SvgThumbnail.decode(bytes)
        }
        check()
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        model.input(d.uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val sample = ThumbnailGeometry.sample(bounds.outWidth, bounds.outHeight)
        check()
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


/** Same 40dp footprint as category/APK icons, including the existing font-scale behavior. */
@Composable internal fun SmallFilePreview(model: FilesModel, d: Doc) {
    val side = 40.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    FileThumbnail(model, d, Modifier.size(side), compact = true)
}

@Composable internal fun FileThumbnail(model: FilesModel, d: Doc, modifier: Modifier = Modifier, compact: Boolean = false, crop: Boolean = false) {
    val cacheKey = "${d.uri}|${d.modified}|${d.size}|${d.mime}|${d.name}"
    val imageFile = !d.dir && d.canTransfer && ThumbnailKind.of(d.name, d.mime) != ThumbnailKind.NONE
    key(cacheKey, imageFile) {
        val bitmap by produceState<Bitmap?>(initialValue = if (imageFile) Thumbnails.cache.get(cacheKey) else null) {
            if (imageFile && value == null && Thumbnails.misses.get(cacheKey) != true) {
                delay(80)
                value = withContext(Dispatchers.IO) {
                    Thumbnails.permits.withPermit {
                        ensureActive()
                        val task = currentCoroutineContext()
                        val decoded = try { Thumbnails.decode(model, d) { task.ensureActive() } }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { null }
                            catch (_: StackOverflowError) { null } // cyclic/unusually nested third-party vectors
                        ensureActive()
                        if (decoded != null) Thumbnails.cache.put(cacheKey, decoded)
                        else Thumbnails.misses.put(cacheKey, true)
                        decoded
                    }
                }
            }
        }
        Box(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
            val loaded = bitmap
            if (loaded != null) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    if (loaded.hasAlpha()) TransparencyBackground(Modifier.fillMaxSize())
                    Image(loaded.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = if (crop && ThumbnailKind.of(d.name, d.mime) != ThumbnailKind.SVG) ContentScale.Crop else ContentScale.Fit)
                    Text(FileIconStyle.of(d.name, d.mime).extension, color = Color.White, fontSize = if (compact) 8.sp else 10.sp,
                        lineHeight = if (compact) 10.sp else 14.sp, maxLines = 1,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(if (compact) 1.dp else 4.dp)
                            .background(Color(0xff334155), RoundedCornerShape(3.dp)).padding(horizontal = if (compact) 2.dp else 4.dp, vertical = 1.dp))
                }
            } else LocalDocGlyph(model, d, if (compact) 40.dp else 64.dp)
        }
    }
}

@Composable private fun TransparencyBackground(modifier: Modifier) {
    Canvas(modifier) {
        val tile = 8.dp.toPx()
        drawRect(Color.White)
        for (y in 0..(size.height / tile).toInt()) for (x in 0..(size.width / tile).toInt())
            if ((x+y) % 2 == 0) drawRect(Color(0xffd9dee7), Offset(x*tile, y*tile), Size(tile, tile))
    }
}
