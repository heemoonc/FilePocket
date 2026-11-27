package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.io.*
import java.util.zip.*

class ZipArchiveTest {
    @org.junit.Before fun useKoreanMessages() { AppText.language = AppLanguage.Korean }
    @org.junit.After fun restoreDefaultLanguage() { AppText.language = AppLanguage.English }

    private fun archive(vararg entries: Pair<String, String>, stored: Boolean = false): File {
        val file = File.createTempFile("zip-test-", ".zip"); file.deleteOnExit()
        ZipOutputStream(file.outputStream()).use { zip -> entries.forEach { (name, text) ->
            val bytes = text.toByteArray()
            val entry = ZipEntry(name)
            if (stored) { entry.method = ZipEntry.STORED; entry.size = bytes.size.toLong(); entry.compressedSize = entry.size; entry.crc = CRC32().apply { update(bytes) }.value }
            zip.putNextEntry(entry); zip.write(bytes); zip.closeEntry()
        } }
        return file
    }
    private fun rejected(file: File) { try { ZipArchive.read(file); fail("should reject") } catch (_: IOException) {} finally { file.delete() } }
    @Test fun zipExtensionOnlyAndCaseInsensitive() {
        assertTrue(ZipArchive.supports("한국어.ZIP")); assertFalse(ZipArchive.supports("a.zip.exe")); assertFalse(ZipArchive.supports("a.7z"))
    }
    @Test fun listsImplicitDirectoriesAndExtractsExactContents() {
        val file = archive("한글/안쪽/문서.txt" to "내용 😀", "빈 폴더/" to "", "root.md" to "# 제목")
        try {
            val zip = ZipArchive.read(file)
            assertTrue(zip.entries.any { it.path == "한글/안쪽" && it.directory })
            val dirs = mutableSetOf<String>(); val outputs = mutableMapOf<String, ByteArrayOutputStream>()
            zip.extract(directory = { path ->
                assertTrue(path.substringBeforeLast('/', "").let { it.isEmpty() || it in dirs }); dirs += path
            }, output = { path -> ByteArrayOutputStream().also { outputs[path] = it } })
            assertEquals("내용 😀", outputs.getValue("한글/안쪽/문서.txt").toString("UTF-8"))
            assertEquals("# 제목", outputs.getValue("root.md").toString("UTF-8"))
            assertTrue("빈 폴더" in dirs)
        } finally { file.delete() }
    }
    @Test fun rejectsTraversalAbsoluteAndAmbiguousPaths() {
        listOf("../outside", "a/../../outside", "/absolute", "C:/file", "a\\file", "a//b", "./file", "a/../b", "a/\u0001bad", "x".repeat(4097)).forEach { rejected(archive(it to "bad")) }
    }
    @Test fun rejectsDuplicateCaseAndFileFolderConflicts() {
        rejected(archive("A.txt" to "a", "a.txt" to "b"))
        rejected(archive("folder" to "a", "folder/file" to "b"))
        rejected(archive("A/x" to "a", "a/y" to "b"))
    }
    @Test fun rejectsBrokenZipAndAcceptsEmptyZip() {
        val broken = File.createTempFile("zip-bad-", ".zip"); broken.writeText("not a zip"); rejected(broken)
        val empty = archive(); try { assertTrue(ZipArchive.read(empty).entries.isEmpty()) } finally { empty.delete() }
    }
    @Test fun verifiesActualCrcInsteadOfTrustingDirectory() {
        val file = archive("file.txt" to "UNIQUE-PAYLOAD", stored = true)
        try {
            val bytes = file.readBytes(); val needle = "UNIQUE-PAYLOAD".toByteArray()
            val index = (0..bytes.size - needle.size).first { offset -> needle.indices.all { bytes[offset + it] == needle[it] } }
            bytes[index] = 'X'.code.toByte(); file.writeBytes(bytes)
            val zip = ZipArchive.read(file)
            try { zip.extract({}, { ByteArrayOutputStream() }); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("손상")) }
        } finally { file.delete() }
    }
    @Test fun refusesOversizedDeclaredEntryBeforeWriting() {
        val file = archive("huge" to "small")
        val bytes = file.readBytes()
        val central = (0..bytes.size - 4).first { i -> bytes[i] == 0x50.toByte() && bytes[i+1] == 0x4b.toByte() && bytes[i+2] == 1.toByte() && bytes[i+3] == 2.toByte() }
        val size = ZipArchive.MAX_FILE + 1
        repeat(4) { bytes[central + 24 + it] = (size shr (8 * it)).toByte() }
        file.writeBytes(bytes); rejected(file)
    }
    @Test fun cancellationStopsExtraction() {
        val file = archive("one.txt" to "a", "two.txt" to "b")
        try {
            var checks = 0
            try { ZipArchive.read(file).extract({}, { ByteArrayOutputStream() }, check = { if (++checks == 2) throw InterruptedIOException("cancel") }); fail() }
            catch (_: InterruptedIOException) { assertEquals(2, checks) }
        } finally { file.delete() }
    }
    @Test fun boundedInputRefusesUnknownOversizedStream() {
        val input = object : InputStream() {
            override fun read(): Int = 65
            override fun read(bytes: ByteArray, offset: Int, length: Int): Int = length
        }
        val output = object : OutputStream() { override fun write(value: Int) {}; override fun write(bytes: ByteArray, offset: Int, length: Int) {} }
        try { ZipArchive.copy(input, output) {}; fail() } catch (_: IOException) {}
    }
}
