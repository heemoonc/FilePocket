package com.filepocket.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class FileRulesTest {
    @Test public void rejectsPathAndControlNames() {
        for (String value : new String[]{"", " ", ".", "..", "a/b", "a\\b", "a\nb", "a\u0000b"}) assertFalse(value, FileRules.validName(value));
        assertFalse(FileRules.validName(null));
    }
    @Test public void supportsKoreanAndDotFiles() {
        assertTrue(FileRules.validName("여행 사진 (2)")); assertTrue(FileRules.validName(".nomedia"));
    }
    @Test public void classifiesMimeAndApkExtension() {
        assertEquals("사진", FileRules.category("image/jpeg", "사진.jpg"));
        assertEquals("APK", FileRules.category("application/octet-stream", "APP.APK"));
        assertEquals("문서", FileRules.category("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "표.xlsx"));
        assertEquals("문서", FileRules.category("application/octet-stream", "README.MD"));
        assertEquals("문서", FileRules.category(null, "한국어.txt"));
        assertEquals("문서", FileRules.category(null, "notes.markdown"));
        assertEquals("기타", FileRules.category(null, null));
    }
}
