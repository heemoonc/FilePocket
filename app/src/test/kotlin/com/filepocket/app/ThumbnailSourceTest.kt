package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class ThumbnailSourceTest {
    private fun bytes(s: String) = s.toByteArray(Charsets.UTF_8)
    private fun rejects(block: () -> Unit) {
        try { block(); fail("Expected invalid thumbnail source to be rejected") }
        catch (expected: Exception) { /* a broken preview falls back to the file icon */ }
    }
    @Test fun svgAndRasterRecognitionDoesNotDependOnMimeAccuracy() {
        assertEquals(ThumbnailKind.SVG, ThumbnailKind.of("drawing.SVG", "application/octet-stream"))
        assertEquals(ThumbnailKind.SVG, ThumbnailKind.of("download", "image/svg+xml; charset=UTF-8"))
        assertEquals(ThumbnailKind.RASTER, ThumbnailKind.of("photo.JPG", "application/octet-stream"))
        assertEquals(ThumbnailKind.RASTER, ThumbnailKind.of("photo", "image/png"))
        assertEquals(ThumbnailKind.NONE, ThumbnailKind.of("readme.md", "text/plain"))
    }
    @Test fun validViewboxGradientTextAndUnicodeRemainIntact() {
        val s = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 80"><defs><linearGradient id="g"><stop offset="0" stop-color="red"/></linearGradient></defs><rect width="200" height="80" fill="url(#g)"/><text x="10" y="40">한글 &amp; SVG</text></svg>"""
        val source = SvgThumbnailSource.read(ByteArrayInputStream(bytes(s)))
        assertArrayEquals(bytes(s), source)
        assertTrue(SvgThumbnailSource.inspect(source).isEmpty())
    }
    @Test fun utf16XmlIsInspectedWithoutAssumingUtf8() {
        val s = """<?xml version="1.0" encoding="UTF-16"?><svg xmlns="http://www.w3.org/2000/svg"><path d="M0 0L10 10"/></svg>"""
        assertTrue(SvgThumbnailSource.inspect(s.toByteArray(Charsets.UTF_16)).isEmpty())
    }
    @Test fun dtdAndEntityDeclarationsAreNotExpanded() {
        rejects { SvgThumbnailSource.inspect(bytes("""<!DOCTYPE svg [<!ENTITY e "expanded">]><svg xmlns="http://www.w3.org/2000/svg"><text>&e;</text></svg>""")) }
        rejects { SvgThumbnailSource.inspect(bytes("""<!DOCTYPE svg SYSTEM "https://example.invalid/test.dtd"><svg xmlns="http://www.w3.org/2000/svg"/>""")) }
    }
    @Test fun brokenEmptyAndNonSvgDocumentsFallBack() {
        rejects { SvgThumbnailSource.inspect(bytes("<svg><path")) }
        rejects { SvgThumbnailSource.inspect(bytes("")) }
        rejects { SvgThumbnailSource.inspect(bytes("<html><svg/></html>")) }
    }
    @Test fun previewByteAndTreeBudgetsAreEnforced() {
        rejects { SvgThumbnailSource.read(ByteArrayInputStream(ByteArray(SvgThumbnailSource.MAX_BYTES+1))) }
        rejects { SvgThumbnailSource.inspect(bytes("<svg>"+"<g>".repeat(100)+"</g>".repeat(100)+"</svg>")) }
    }
    @Test fun embeddedImagesAreCollectedForBoundsCheckingAndExternalReferencesAreNotFetched() {
        val refs = SvgThumbnailSource.inspect(bytes("""<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink"><image xlink:href="data:image/png;base64,AAAA"/><image href="https://example.invalid/image.png"/></svg>"""))
        assertEquals(listOf("data:image/png;base64,AAAA"), refs)
    }
    @Test fun largeAndInvalidDimensionsNeverAllocateAnUnboundedCanvas() {
        assertEquals(384 to 192, ThumbnailGeometry.fit(2f))
        assertEquals(192 to 384, ThumbnailGeometry.fit(.5f))
        for (r in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY, Float.MAX_VALUE, Float.MIN_VALUE)) {
            val (w,h) = ThumbnailGeometry.fit(r); assertTrue(w in 1..384 && h in 1..384)
        }
        val sample = ThumbnailGeometry.sample(12000,8000)
        assertTrue(12000/sample <= 384)
    }
}
