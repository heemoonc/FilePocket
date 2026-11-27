package com.filepocket.app

import android.provider.DocumentsContract.Document
import org.junit.Assert.*
import org.junit.Test

class DocumentCapabilitiesTest {
    @org.junit.Before fun useKoreanMessages() { AppText.language = AppLanguage.Korean }
    @org.junit.After fun restoreDefaultLanguage() { AppText.language = AppLanguage.English }

    @Test fun readOnlyDocumentDoesNotOfferMutationsButCanBeCopied() {
        val capabilities = DocumentCapabilities(0)
        assertFalse(capabilities.create)
        assertFalse(capabilities.rename)
        assertFalse(capabilities.delete)
        assertTrue(capabilities.streamCopy)
    }
    @Test fun writeSupportDoesNotImplyRenameDeleteOrChildCreation() {
        val capabilities = DocumentCapabilities(Document.FLAG_SUPPORTS_WRITE)
        assertFalse(capabilities.rename)
        assertFalse(capabilities.delete)
        assertFalse(capabilities.create)
        assertTrue(capabilities.streamCopy)
    }
    @Test fun nativeCopyAndMoveFlagsAreNotRequiredForStreamCopy() {
        val capabilities = DocumentCapabilities(Document.FLAG_SUPPORTS_DELETE)
        assertTrue(capabilities.streamCopy)
        assertTrue(capabilities.delete)
    }
    @Test fun virtualDocumentCannotUseRawTransferEvenWithOtherCapabilities() {
        val capabilities = DocumentCapabilities(Document.FLAG_VIRTUAL_DOCUMENT or Document.FLAG_SUPPORTS_DELETE)
        assertFalse(capabilities.streamCopy)
        assertTrue(capabilities.delete)
        assertTrue(capabilities.summary(false).contains("가상 문서"))
    }
    @Test fun unknownMetadataRetainsProviderFallbackAndIsNotLabelledReadOnly() {
        val capabilities = DocumentCapabilities(null)
        assertFalse(capabilities.known)
        assertTrue(capabilities.create)
        assertTrue(capabilities.rename)
        assertTrue(capabilities.delete)
        assertTrue(capabilities.streamCopy)
        assertTrue(capabilities.summary(true).contains("정보 없음"))
    }
    @Test fun supportedMutationsAreReportedSeparatelyForFilesAndDirectories() {
        val capabilities = DocumentCapabilities(Document.FLAG_DIR_SUPPORTS_CREATE or Document.FLAG_SUPPORTS_RENAME or Document.FLAG_SUPPORTS_DELETE)
        assertTrue(capabilities.summary(true).contains("하위 항목 생성"))
        assertFalse(capabilities.summary(false).contains("하위 항목 생성"))
        assertTrue(capabilities.summary(false).contains("이름 변경"))
        assertTrue(capabilities.summary(false).contains("삭제"))
    }
}
