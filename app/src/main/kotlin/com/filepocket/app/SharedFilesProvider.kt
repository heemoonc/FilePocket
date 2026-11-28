package com.filepocket.app

/** Separate component from the APK-update provider, with read grants per selected file. */
class SharedFilesProvider : androidx.core.content.FileProvider() {
    override fun getType(uri: android.net.Uri): String {
        val detected = super.getType(uri)
        return ExternalFileType.mime(uri.lastPathSegment.orEmpty()) { detected }
    }
}
