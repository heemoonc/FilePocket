package com.filepocket.app

import java.util.Locale

internal object ExternalFileType {
    fun mime(name: String, platform: (String) -> String?): String {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (extension) {
            "pdf" -> "application/pdf"
            "hwp" -> "application/x-hwp"
            "hwpx" -> "application/hwp+zip"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "mkv" -> "video/x-matroska"
            "wmv" -> "video/x-ms-wmv"
            "avi" -> "video/x-msvideo"
            "mp4", "m4v" -> "video/mp4"
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "mpg", "mpeg" -> "video/mpeg"
            "ts", "m2ts", "mts" -> "video/mp2t"
            "3gp" -> "video/3gpp"
            "flv" -> "video/x-flv"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "flac" -> "audio/flac"
            "wav" -> "audio/wav"
            "ogg", "oga" -> "audio/ogg"
            "opus" -> "audio/opus"
            "aac" -> "audio/aac"
            "wma" -> "audio/x-ms-wma"
            "aiff", "aif" -> "audio/aiff"
            "md", "markdown", "txt" -> "text/plain"
            else -> platform(extension) ?: "application/octet-stream"
        }
    }
}
