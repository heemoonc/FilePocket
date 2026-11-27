package com.filepocket.app

import java.util.Locale

object FileRules {
    @JvmStatic fun validName(name: String?): Boolean = name != null && name.trim().isNotEmpty() && name != "." && name != ".." && '/' !in name && '\\' !in name && name.none { Character.isISOControl(it) }
    @JvmStatic fun category(mime: String?, name: String?): String {
        val m = mime?.lowercase(Locale.ROOT).orEmpty()
        val n = name?.lowercase(Locale.ROOT).orEmpty()
        return when {
            m.startsWith("image/") -> "사진"
            m.startsWith("video/") -> "동영상"
            m.startsWith("audio/") -> "음악"
            m == "application/vnd.android.package-archive" || n.endsWith(".apk") -> "APK"
            m.startsWith("text/") || TextDocument.supports(n) || listOf("pdf", "document", "sheet", "presentation").any { it in m } -> "문서"
            else -> "기타"
        }
    }
}
