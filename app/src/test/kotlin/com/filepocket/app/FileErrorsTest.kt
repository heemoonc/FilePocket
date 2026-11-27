package com.filepocket.app

import java.io.FileNotFoundException
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class FileErrorsTest {
    @org.junit.Before fun useKoreanMessages() { AppText.language = AppLanguage.Korean }
    @org.junit.After fun restoreDefaultLanguage() { AppText.language = AppLanguage.English }

    @Test fun inaccessibleHistoryDestinationDoesNotExposeProviderInternals() {
        val error = SecurityException("Failed to determine if primary:Download/A/check is child of primary:Download/A: java.io.FileNotFoundException: Missing file at /storage/emulated/0/Download/A/check")
        val message = FileErrors.message(error)
        assertTrue(message.contains("접근 권한"))
        assertTrue(message.contains("다시 열어"))
        assertFalse(message.contains("primary:"))
        assertFalse(message.contains("/storage/"))
        assertFalse(message.contains("java.io"))
    }
    @Test fun missingDocumentExplainsBothLocationAndPermission() {
        val message = FileErrors.message(FileNotFoundException("open failed: EACCES"))
        assertTrue(message.contains("위치와 접근 권한"))
        assertFalse(message.contains("EACCES"))
    }
    @Test fun translationRetainsPartialCompletionAndSourceName() {
        val cause = SecurityException("Permission denial: content://provider/document/private-id")
        val error = IOException("2개 완료. 사진.jpg: ${cause.message}", cause)
        val message = FileErrors.message(error)
        assertTrue(message.startsWith("2개 완료. 사진.jpg:"))
        assertTrue(message.contains("접근 권한"))
        assertFalse(message.contains("content://"))
    }
    @Test fun applicationConflictAndCleanupMessagesArePreserved() {
        val conflict = IOException("같은 이름이 이미 있습니다: report.txt")
        assertEquals(conflict.message, FileErrors.message(conflict))
        val cause = FileNotFoundException("Missing document")
        val cleanup = IOException("복사 실패. 대상에 미완성 파일이 남아 있을 수 있습니다: report.txt", cause)
        assertEquals(cleanup.message, FileErrors.message(cleanup))
    }
}
