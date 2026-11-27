package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class TextDocumentTest {
    @org.junit.Before fun useKoreanMessages() { AppText.language = AppLanguage.Korean }
    @org.junit.After fun restoreDefaultLanguage() { AppText.language = AppLanguage.English }

    @Test fun supportedExtensionsAreCaseInsensitiveAndNarrow() {
        listOf("한글.TXT", "a.Md", "notes.markdown").forEach { assertTrue(TextDocument.supports(it)) }
        listOf("a.txt.exe", "md", "photo.jpg", "file.pdf").forEach { assertFalse(TextDocument.supports(it)) }
    }
    @Test fun decodesUtf8BomAndNormalizesLineEndings() {
        val result = TextDocument.decode(byteArrayOf(0xEF.toByte(),0xBB.toByte(),0xBF.toByte()) + "한글\r\n둘\r셋".toByteArray())
        assertEquals("UTF-8", result.encoding)
        assertEquals("한글\n둘\n셋", result.text)
    }
    @Test fun detectsUtf16BothByteOrders() {
        for ((encoding,bom) in listOf("UTF-16LE" to byteArrayOf(-1,-2), "UTF-16BE" to byteArrayOf(-2,-1))) {
            assertEquals("한글 문서", TextDocument.decode(bom + "한글 문서".toByteArray(charset(encoding))).text)
        }
    }
    @Test fun malformedUtf8RequiresExplicitLegacyChoice() {
        val bytes = "한국어 문서".toByteArray(charset("EUC-KR"))
        try { TextDocument.decode(bytes); fail() } catch (e: IOException) { assertTrue(e.message!!.contains("인코딩")) }
        assertEquals("한국어 문서", TextDocument.decode(bytes, "EUC-KR").text)
    }
    @Test fun rejectsBinaryAndAllowsEmptyFile() {
        try { TextDocument.decode(byteArrayOf(0,1,2)); fail() } catch (_: IOException) { }
        assertEquals("", TextDocument.decode(byteArrayOf()).text)
    }
    @Test fun enforcesLimitEvenWithoutKnownSizeAndDoesNotTruncate() {
        val max = ByteArray(TextDocument.MAX_BYTES) { 65 }
        assertArrayEquals(max, max.inputStream().use { TextDocument.read(it) })
        try { (max + 65.toByte()).inputStream().use { TextDocument.read(it) }; fail() } catch (_: IOException) { }
        try { byteArrayOf().inputStream().use { TextDocument.read(it, TextDocument.MAX_BYTES + 1L) }; fail() } catch (_: IOException) { }
    }
    @Test fun chunksPreserveSupplementaryCharactersAndWholeDocument() {
        val text = "a".repeat(2999) + "😀" + "한글".repeat(9000)
        val chunks = TextDocument.chunks(text)
        assertEquals(text, chunks.joinToString(""))
        assertTrue(chunks.all { it.length <= 3000 && !it.last().isHighSurrogate() })
    }
    @Test fun markdownKeepsCodeLiteralAndParsesBlocks() {
        val blocks = MarkdownBlocks.parse("# 제목\n\n문단 **강조**\n\n- 항목\n> 인용\n---\n```kt\n# 코드 제목 아님\n<script>literal</script>\n```\n")
        assertEquals(listOf("heading", "paragraph", "list", "quote", "rule", "code"), blocks.map { it.kind })
        assertEquals(1, blocks.first().level)
        assertEquals("# 코드 제목 아님\n<script>literal</script>", blocks.last().text)
    }
    @Test fun unclosedFenceAndLongParagraphRemainReadable() {
        assertEquals("hello", MarkdownBlocks.parse("~~~\nhello").single().text)
        val long = "x".repeat(10000)
        assertEquals(long, MarkdownBlocks.parse(long).joinToString("") { it.text })
    }
    @Test fun excessiveMarkdownBlocksAreBoundedForSourceFallback() {
        try { MarkdownBlocks.parse("- item\n".repeat(11000)); fail() }
        catch (e: IOException) { assertTrue(e.message!!.contains("원문 보기")) }
    }

    @Test fun markdownTableHasHeaderRowsAndAlignment() {
        val blocks = MarkdownBlocks.parse("# 검증\n\n| ID | 항목 | 결과 |\n| :--- | :---: | ---: |\n| U01 | **한국어** | 통과 |\n| U02 | 짧음 |\n\n다음 문단")
        assertEquals(listOf("heading", "table_header", "table_row", "table_row", "paragraph"), blocks.map { it.kind })
        assertEquals(listOf("left", "center", "right"), blocks[1].alignments)
        assertEquals(listOf("U02", "짧음", ""), blocks[3].cells)
        assertEquals(blocks[1].tableId, blocks[3].tableId)
    }
    @Test fun markdownTablePreservesEscapedAndCodePipes() {
        val blocks = MarkdownBlocks.parse("A | B\n--- | ---\nhello \\| world | `a|b`\n")
        assertEquals(listOf("hello | world", "`a|b`"), blocks.last().cells)
    }
    @Test fun invalidTablesAndFencedTablesRemainLiteral() {
        assertTrue(MarkdownBlocks.parse("| A | B |\n| -- | --- |\n| 1 | 2 |").none { it.tableId >= 0 })
        assertEquals("code", MarkdownBlocks.parse("```\n| A | B |\n| --- | --- |\n```").single().kind)
        assertTrue(MarkdownBlocks.parse("A | B\n---\n").none { it.tableId >= 0 })
    }
    @Test fun separateTablesHaveIndependentIdentities() {
        val blocks = MarkdownBlocks.parse("A | B\n--- | ---\n1 | 2\n\nC | D\n--- | ---\n3 | 4")
        assertEquals(listOf(0, 1), blocks.filter { it.kind == "table_header" }.map { it.tableId })
    }
    @Test fun pathologicalTableCellsUseSourceFallback() {
        try { MarkdownBlocks.parse("A | B\n--- | ---\n" + "a".repeat(3001) + " | b"); fail() }
        catch (e: IOException) { assertTrue(e.message!!.contains("원문 보기")) }
    }
}
