package com.filepocket.app

import java.io.FileNotFoundException

/** Translate provider failures while retaining our partial-completion context. */
internal object FileErrors {
    fun message(error: Throwable): String = describe(error, 0)
    private fun describe(error: Throwable, depth: Int): String {
        val original = error.message ?: appText("파일 작업을 완료하지 못했습니다.")
        if (depth >= 8) return original
        return when (error) {
            is SecurityException -> appText("파일이나 폴더가 이동·삭제되었거나 접근 권한이 없습니다. 연결된 위치에서 다시 열어 주세요.")
            is FileNotFoundException -> appText("파일이나 폴더를 찾을 수 없거나 열 수 없습니다. 위치와 접근 권한을 확인해 주세요.")
            is IllegalArgumentException -> appText("파일 위치를 확인할 수 없습니다. 연결된 폴더에서 다시 열어 주세요.")
            else -> {
                val cause = error.cause
                val causeMessage = cause?.message
                if (cause != null && !causeMessage.isNullOrEmpty() && original.contains(causeMessage))
                    original.replace(causeMessage, describe(cause, depth + 1))
                else original
            }
        }
    }
}
