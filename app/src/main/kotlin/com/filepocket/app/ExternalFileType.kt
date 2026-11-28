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
            "md", "markdown", "txt" -> "text/plain"
            else -> platform(extension) ?: "application/octet-stream"
        }
    }
}
