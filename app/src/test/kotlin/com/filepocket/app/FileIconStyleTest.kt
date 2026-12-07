package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.pow

class FileIconStyleTest {
    @Test fun officeFormatsStayDistinctWithGenericMime() {
        for (ext in listOf("xls", "xlsx", "csv", "ods")) assertEquals(FileIconKind.SHEET, FileIconStyle.of("report.$ext", "application/octet-stream").kind)
        for (ext in listOf("ppt", "pptx", "odp")) assertEquals(FileIconKind.SLIDES, FileIconStyle.of("report.$ext").kind)
        for (ext in listOf("doc", "docx", "hwp", "hwpx")) assertEquals(FileIconKind.DOCUMENT, FileIconStyle.of("report.$ext").kind)
        assertEquals(FileIconKind.PDF, FileIconStyle.of("report.pdf").kind)
    }
    @Test fun distinctMediaAndApkFallbacks() {
        assertEquals(FileIconKind.IMAGE, FileIconStyle.of("photo.HEIC").kind)
        assertEquals(FileIconKind.VIDEO, FileIconStyle.of("movie.mkv").kind)
        assertEquals(FileIconKind.AUDIO, FileIconStyle.of("song.flac").kind)
        assertEquals(FileIconKind.APK, FileIconStyle.of("app.apk").kind)
        assertEquals(FileIconKind.ARCHIVE, FileIconStyle.of("app.apk.zip").kind)
        assertEquals(FileIconKind.MARKDOWN, FileIconStyle.of("readme.md", "text/plain").kind)
        assertEquals(FileIconKind.CODE, FileIconStyle.of("data.json", "text/plain").kind)
    }
    @Test fun labelsHandleHiddenFilesAndUnknownTypes() {
        assertEquals("FILE", FileIconStyle.of("README").extension)
        assertEquals("FILE", FileIconStyle.of(".nomedia").extension)
        assertEquals("JSON", FileIconStyle.of(".config.json").extension)
        assertEquals("BIN", FileIconStyle.of("file.bin").extension)
        assertEquals("XLSX", FileIconStyle.of("한글.XLSX").extension)
        assertEquals(FileIconKind.SHEET, FileIconStyle.of("download", "application/vnd.ms-excel").kind)
        assertEquals(FileIconKind.IMAGE, FileIconStyle.of("download", "image/png").kind)
    }
    @Test fun extensionTextHasContrastInBothThemes() {
        fun luminance(c: Long): Double {
            fun ch(s: Int): Double { val v = ((c shr s) and 255) / 255.0; return if (v <= .04045) v / 12.92 else ((v+.055)/1.055).pow(2.4) }
            return .2126*ch(16)+.7152*ch(8)+.0722*ch(0)
        }
        for (kind in FileIconKind.entries) for (dark in listOf(false, true)) {
            val (fg,bg) = kind.colors(dark)
            val a=luminance(fg);val b=luminance(bg)
            assertTrue("$kind dark=$dark", (maxOf(a,b)+.05)/(minOf(a,b)+.05) >= 4.5)
        }
    }
}
