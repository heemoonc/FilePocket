package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class AppTextTest {
    @Test fun explicitLanguageChoicesAndTranslationsRemainAvailable() {
        assertEquals(AppLanguage.English, AppLanguage.parse(null))
        assertEquals(AppLanguage.English, AppLanguage.parse("invalid"))
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.parse(it.code)) }
        assertEquals("Settings", AppText.format("설정", AppLanguage.English))
        assertEquals("설정", AppText.format("설정", AppLanguage.Korean))
    }
    @Test fun automaticDefaultUsesKoreanOnlyForKoreanDeviceLanguage() {
        for (locale in listOf("ko", "ko-KR", "ko_KR", "KO")) {
            assertEquals(locale, AppLanguage.Korean, AppLanguage.resolve(null, locale))
            assertEquals(locale, AppLanguage.Korean, AppLanguage.resolve("invalid", locale))
        }
        for (locale in listOf(null, "", "en", "en-US", "ja", "zh-CN", "fr")) {
            assertEquals(locale, AppLanguage.English, AppLanguage.resolve(null, locale))
        }
    }
    @Test fun savedLanguageOverridesDeviceAndAutomaticModeCanBeRestored() {
        assertEquals(AppLanguage.English, AppLanguage.resolve("en", "ko"))
        assertEquals(AppLanguage.Korean, AppLanguage.resolve("ko", "en"))
        assertEquals(AppLanguage.Korean, AppLanguage.resolve(null, "ko"))
        assertEquals(AppLanguage.English, AppLanguage.resolve(null, "ja"))
    }
    @Test fun everyTranslationPreservesArgumentsAndContainsNoUntranslatedKorean() {
        val placeholders = Regex("\\{\\d+\\}")
        assertTrue(AppText.english.size >= 425)
        AppText.english.forEach { (korean, english) ->
            assertFalse(korean, english.isBlank())
            assertFalse(korean, english.any { it in '\uac00'..'\ud7a3' })
            assertEquals(korean, placeholders.findAll(korean).map { it.value }.sorted().toList(),
                placeholders.findAll(english).map { it.value }.sorted().toList())
        }
    }
    @Test fun namesRemainLiteralEvenWhenTheyContainPlaceholdersOrMenuWords() {
        val name = "설정 {1} $" + "name.md"
        assertEquals("Delete $name?", AppText.format("{0} 항목을 삭제할까요?", AppLanguage.English, name))
        assertEquals("$name 항목을 삭제할까요?", AppText.format("{0} 항목을 삭제할까요?", AppLanguage.Korean, name))
    }
    @Test fun formattingCanReorderArgumentsWithoutChangingValues() {
        assertEquals("Uploading 3 file(s) to host/folder…", AppText.format("{0}{1}로 {2}개 업로드 중…", AppLanguage.English, "host", "/folder", 3))
    }
    @Test fun contentAndClassificationStayIndependentOfUiLanguage() {
        for (language in AppLanguage.entries) {
            AppText.language = language
            assertEquals("사진", FileRules.category("image/jpeg", "설정.jpg"))
            assertEquals("설정\n# 제목 {0}", TextDocument.decode("설정\n# 제목 {0}".toByteArray()).text)
        }
        AppText.language = AppLanguage.English
    }
    @Test fun enumLabelsFollowLanguageChangesWithoutStaleInitialization() {
        try {
            AppText.language = AppLanguage.English; assertEquals("Light", ThemeMode.Light.label)
            AppText.language = AppLanguage.Korean; assertEquals("라이트", ThemeMode.Light.label)
        } finally { AppText.language = AppLanguage.English }
    }
    @Test fun englishErrorsDoNotExposeProviderDetails() {
        try {
            AppText.language = AppLanguage.English
            val message = FileErrors.message(SecurityException("content://private-provider/secret"))
            assertTrue(message.contains("access permission"))
            assertFalse(message.contains("content://"))
        } finally { AppText.language = AppLanguage.English }
    }
}
