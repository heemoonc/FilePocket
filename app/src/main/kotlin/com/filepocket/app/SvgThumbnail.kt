package com.filepocket.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.Base64
import com.caverock.androidsvg.SVG
import java.io.IOException

/** Static native rendering. No WebView, scripting, or external resource resolver. */
internal object SvgThumbnail {
    init { SVG.setInternalEntitiesEnabled(false) }
    fun decode(bytes: ByteArray): Bitmap {
        for (data in SvgThumbnailSource.inspect(bytes)) {
            val comma = data.indexOf(',')
            if (comma < 0 || !data.substring(0, comma).endsWith(";base64", true)) throw IOException("Unsupported inline preview image")
            val image = Base64.decode(data.substring(comma+1), Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(image, 0, image.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 || bounds.outWidth.toLong() * bounds.outHeight > 4_194_304L)
                throw IOException("Inline preview image budget exceeded")
        }
        val svg = bytes.inputStream().use { SVG.getFromInputStream(it) }
        val sourceWidth = svg.documentWidth; val sourceHeight = svg.documentHeight
        if (svg.documentViewBox == null && sourceWidth.isFinite() && sourceHeight.isFinite() && sourceWidth > 0 && sourceHeight > 0)
            svg.setDocumentViewBox(0f, 0f, sourceWidth, sourceHeight)
        val (width, height) = ThumbnailGeometry.fit(svg.documentAspectRatio)
        svg.setDocumentWidth(width.toFloat()); svg.setDocumentHeight(height.toFloat())
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { svg.renderToCanvas(Canvas(it)) }
    }
}
