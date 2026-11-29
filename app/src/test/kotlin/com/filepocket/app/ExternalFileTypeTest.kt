package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class ExternalFileTypeTest {
    @Test fun officeAndHangulFilesHaveSpecificTypes() {
        assertEquals("application/pdf", ExternalFileType.mime("보고서.PDF") { null })
        assertEquals("application/vnd.ms-excel", ExternalFileType.mime("sheet.xls") { null })
        assertEquals("application/vnd.openxmlformats-officedocument.presentationml.presentation", ExternalFileType.mime("slides.pptx") { null })
        assertEquals("application/hwp+zip", ExternalFileType.mime("한글.hwpx") { null })
    }
    @Test fun mediaUsesKnownOrPlatformTypes() {
        assertEquals("video/x-matroska", ExternalFileType.mime("video.mkv") { null })
        assertEquals("audio/mpeg", ExternalFileType.mime("song.MP3") { if (it == "mp3") "audio/mpeg" else null })
    }
    @Test fun commonRemoteMediaTypesDoNotDependOnPlatformMappings() {
        mapOf("AVI" to "video/x-msvideo", "wmv" to "video/x-ms-wmv", "mp4" to "video/mp4",
            "mp3" to "audio/mpeg", "m4a" to "audio/mp4", "flac" to "audio/flac", "wma" to "audio/x-ms-wma").forEach { (extension, expected) ->
            assertEquals(expected, ExternalFileType.mime("sample.$extension") { null })
        }
    }
    @Test fun unknownAndPlainTextHaveUsableFallbacks() {
        assertEquals("application/octet-stream", ExternalFileType.mime("unknown.weird") { null })
        assertEquals("text/plain", ExternalFileType.mime("readme.md") { null })
    }
}
