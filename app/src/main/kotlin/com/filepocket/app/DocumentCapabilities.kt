package com.filepocket.app

import android.provider.DocumentsContract.Document

/** Unknown flags preserve the existing fallback to attempting the provider operation. */
internal data class DocumentCapabilities(val flags: Int?) {
    private fun supports(flag: Int) = flags == null || flags and flag != 0
    val known get() = flags != null
    val create get() = supports(Document.FLAG_DIR_SUPPORTS_CREATE)
    val rename get() = supports(Document.FLAG_SUPPORTS_RENAME)
    val delete get() = supports(Document.FLAG_SUPPORTS_DELETE)
    // FLAG_SUPPORTS_COPY describes the provider's native copy API, not stream copying.
    val streamCopy get() = flags == null || flags and Document.FLAG_VIRTUAL_DOCUMENT == 0
    fun summary(directory: Boolean): String {
        if (!known) return appText("지원 정보 없음 · 실제 작업 시 확인")
        val actions = buildList {
            if (directory && create) add(appText("하위 항목 생성"))
            if (rename) add(appText("이름 변경"))
            if (delete) add(appText("삭제"))
        }
        return (if (actions.isEmpty()) appText("변경 작업 미지원") else actions.joinToString(" · ")) +
            if (!streamCopy) appText("\n가상 문서 · 직접 파일 복사 미지원") else ""
    }
}
