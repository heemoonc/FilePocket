package com.filepocket.app

import java.util.Locale

/** Independent of filter categories: the icon must still identify octet-stream files. */
internal enum class FileIconKind(val tone: Long) {
    SHEET(0xff446d5a), SLIDES(0xff975a46), DOCUMENT(0xff466c91), PDF(0xff9c5359),
    TEXT(0xff596579), MARKDOWN(0xff696595), IMAGE(0xff75629b), VIDEO(0xff946378),
    AUDIO(0xff366b80), ARCHIVE(0xff896516), CODE(0xff526f87), APK(0xff54755d), OTHER(0xff626d7c);
    fun colors(dark: Boolean): Pair<Long, Long> =
        mix(tone, if (dark) 0xffffffff else 0xff000000, if (dark) .46 else .88) to
            mix(tone, if (dark) BrowserPalette.Dark.background else BrowserPalette.Light.background, if (dark) .21 else .10)
    companion object {
        private fun mix(a: Long, b: Long, amount: Double): Long {
            var result = 0xff000000L
            for (shift in listOf(16, 8, 0)) {
                val channel = (((a shr shift) and 255) * amount + ((b shr shift) and 255) * (1 - amount)).toInt()
                result = result or (channel.toLong() shl shift)
            }
            return result
        }
    }
}
internal data class FileIconStyle(val kind: FileIconKind, val extension: String) {
    companion object {
        fun of(name: String, mime: String = ""): FileIconStyle {
            val ext = name.substringAfterLast('.', "").takeIf { '.' in name && !name.startsWith('.') || name.drop(1).contains('.') }
                .orEmpty().uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }
            val m = mime.lowercase(Locale.ROOT)
            val kind = when {
                ext == "APK" || m == "application/vnd.android.package-archive" -> FileIconKind.APK
                ext in setOf("XLS", "XLSX", "XLSM", "XLSB", "CSV", "ODS", "TSV") || "spreadsheet" in m || "excel" in m -> FileIconKind.SHEET
                ext in setOf("PPT", "PPTX", "PPTM", "PPS", "PPSX", "ODP") || "presentation" in m || "powerpoint" in m -> FileIconKind.SLIDES
                ext == "PDF" || m == "application/pdf" -> FileIconKind.PDF
                ext in setOf("DOC", "DOCX", "DOCM", "ODT", "RTF", "HWP", "HWPX") || "word" in m || "opendocument.text" in m -> FileIconKind.DOCUMENT
                ext in setOf("MD", "MARKDOWN", "MDOWN") || m == "text/markdown" -> FileIconKind.MARKDOWN
                ext in setOf("ZIP", "7Z", "RAR", "TAR", "GZ", "BZ2", "XZ", "TGZ", "ZST") || listOf("zip", "compressed", "x-tar").any { it in m } -> FileIconKind.ARCHIVE
                ext in setOf("JPG", "JPEG", "PNG", "GIF", "WEBP", "HEIC", "HEIF", "AVIF", "BMP", "SVG", "TIFF", "ICO") || m.startsWith("image/") -> FileIconKind.IMAGE
                ext in setOf("MP4", "MKV", "AVI", "MOV", "WEBM", "WMV", "M4V", "3GP", "MPEG", "MPG", "TS") || m.startsWith("video/") -> FileIconKind.VIDEO
                ext in setOf("MP3", "WAV", "FLAC", "AAC", "M4A", "OGG", "OPUS", "WMA", "AIF", "AIFF") || m.startsWith("audio/") -> FileIconKind.AUDIO
                ext in setOf("JSON", "XML", "YAML", "YML", "KT", "KTS", "JAVA", "PY", "JS", "TSX", "JSX", "HTML", "CSS", "SQL", "SH", "C", "CPP", "H", "RS", "GO") || m in setOf("application/json", "application/xml") -> FileIconKind.CODE
                ext in setOf("TXT", "LOG", "SRT", "VTT", "ASS", "INI", "CONF", "CFG") || m.startsWith("text/") -> FileIconKind.TEXT
                else -> FileIconKind.OTHER
            }
            val label = ext.ifEmpty { when (kind) {
                FileIconKind.IMAGE -> "IMG"; FileIconKind.VIDEO -> "VIDEO"; FileIconKind.AUDIO -> "AUDIO"
                FileIconKind.APK -> "APK"; FileIconKind.PDF -> "PDF"; else -> "FILE"
            } }
            return FileIconStyle(kind, label)
        }
    }
}
