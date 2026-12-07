package com.filepocket.app

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

internal enum class ThumbnailKind {
    NONE, RASTER, SVG;
    companion object {
        fun of(name: String, mime: String): ThumbnailKind = when {
            name.endsWith(".svg", true) || mime.substringBefore(';').trim().equals("image/svg+xml", true) -> SVG
            FileIconStyle.of(name, mime).kind == FileIconKind.IMAGE -> RASTER
            else -> NONE
        }
    }
}

/** Budgets apply only to previews; opening/copying the original remains independent. */
internal object ThumbnailGeometry {
    const val EDGE = 384
    fun fit(ratio: Float): Pair<Int, Int> {
        val r = ratio.takeIf { it.isFinite() && it > 0f } ?: 1f
        return if (r >= 1) EDGE to (EDGE / r).toInt().coerceIn(1, EDGE)
        else (EDGE * r).toInt().coerceIn(1, EDGE) to EDGE
    }
    fun sample(width: Int, height: Int): Int {
        var result = 1
        while (maxOf(width, height) / result > EDGE) result *= 2
        return result
    }
}

internal object SvgThumbnailSource {
    const val MAX_BYTES = 4 * 1024 * 1024
    fun read(input: InputStream, check: () -> Unit = {}): ByteArray {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            check()
            val count = input.read(buffer)
            if (count < 0) return bytes.toByteArray()
            if (bytes.size() + count > MAX_BYTES) throw IOException("SVG preview budget exceeded")
            bytes.write(buffer, 0, count)
        }
    }
    /** Parse tokens first: no DTD/entity expansion, bounded tree, native raster checks before rendering. */
    fun inspect(bytes: ByteArray): List<String> {
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = true }.newPullParser()
        // Some Android/JVM pull parsers do not expose this optional feature.
        // They already leave DTD processing disabled; require that state either way.
        runCatching { parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false) }
        if (parser.getFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL)) throw IOException("DTD processing is not allowed")
        parser.setInput(ByteArrayInputStream(bytes), null)
        var nodes = 0; var root = false
        val images = mutableListOf<String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.DOCDECL) throw IOException("DTD is not used in previews")
            if (event == XmlPullParser.START_TAG) {
                if (!root) { if (parser.name != "svg") throw IOException("Not an SVG"); root = true }
                if (++nodes > 20_000 || parser.depth > 96) throw IOException("SVG preview is too complex")
                if (parser.name == "image") {
                    for (i in 0 until parser.attributeCount) if (parser.getAttributeName(i) == "href") {
                        val href = parser.getAttributeValue(i)
                        if (href.startsWith("data:", true)) images += href
                    }
                }
            }
            event = parser.nextToken()
        }
        if (!root) throw IOException("Empty SVG")
        return images
    }
}
