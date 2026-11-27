package com.filepocket.app

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Bounded reads and decoding have no Android dependencies. No document is persisted. */
internal object TextDocument {
    const val MAX_BYTES = 2 * 1024 * 1024
    fun supports(name: String) = name.substringAfterLast('.', "").lowercase() in setOf("txt", "md", "markdown")
    fun markdown(name: String) = !name.endsWith(".txt", true)
    fun read(input: InputStream, expected: Long? = null): ByteArray {
        if (expected != null && expected > MAX_BYTES) throw IOException(appText("내장 뷰어는 2 MiB 이하의 문서를 지원합니다."))
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            if (Thread.currentThread().isInterrupted) throw IOException(appText("읽기를 취소했습니다."))
            val count = input.read(buffer)
            if (count < 0) break
            if (out.size() + count > MAX_BYTES) throw IOException(appText("내장 뷰어는 2 MiB 이하의 문서를 지원합니다."))
            out.write(buffer, 0, count)
        }
        return out.toByteArray()
    }
    data class Decoded(val text: String, val encoding: String)
    fun decode(bytes: ByteArray, requested: String = "자동"): Decoded {
        fun has(vararg prefix: Int) = bytes.size >= prefix.size && prefix.indices.all { bytes[it].toInt() and 255 == prefix[it] }
        val bom = when { has(0xEF,0xBB,0xBF) -> "UTF-8" to 3; has(0xFF,0xFE) -> "UTF-16LE" to 2; has(0xFE,0xFF) -> "UTF-16BE" to 2; else -> null }
        fun strict(charset: String, offset: Int): String = java.nio.charset.Charset.forName(charset).newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString()
        val encoding = if (requested == "자동") bom?.first ?: "UTF-8" else requested
        val offset = if (bom?.first == encoding) bom.second else 0
        val text = try { strict(encoding, offset) } catch (_: java.nio.charset.CharacterCodingException) {
            throw IOException(appText("{0} 인코딩으로 읽을 수 없습니다. 인코딩 메뉴에서 EUC-KR 또는 UTF-16을 선택해 주세요.", encoding))
        }
        if (text.any { it == '\u0000' }) throw IOException(appText("텍스트가 아닌 파일이거나 인코딩이 다릅니다. 인코딩을 확인해 주세요."))
        return Decoded(text.replace("\r\n", "\n").replace('\r', '\n'), encoding)
    }
    // Bound each text layout, including documents containing a single very long line.
    fun chunks(text: String): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            var end = minOf(start + 3000, text.length)
            if (end < text.length && text[end - 1].isHighSurrogate() && text[end].isLowSurrogate()) end--
            result += text.substring(start, end)
            start = end
        }
        return result
    }
}

internal data class MarkdownBlock(val kind: String, val text: String, val level: Int = 0, val cells: List<String> = emptyList(),
    val alignments: List<String> = emptyList(), val tableId: Int = -1)
internal object MarkdownBlocks {
    /** Only unescaped pipes outside inline code divide cells. */
    private fun cells(line: String): List<String>? {
        val text = line.trim()
        val result = mutableListOf<String>()
        val cell = StringBuilder()
        var codeTicks = 0
        var index = 0
        var pipes = 0
        while (index < text.length) {
            val char = text[index]
            if (char == '\\' && index + 1 < text.length && text[index + 1] in "|\\") {
                cell.append(text[index + 1]); index += 2; continue
            }
            if (char == '`') {
                val start = index
                while (index < text.length && text[index] == '`') index++
                val count = index - start
                if (codeTicks == 0) codeTicks = count else if (codeTicks == count) codeTicks = 0
                cell.append(text.substring(start, index)); continue
            }
            if (char == '|' && codeTicks == 0) { result += cell.toString().trim(); cell.clear(); pipes++ }
            else cell.append(char)
            index++
        }
        if (pipes == 0) return null
        result += cell.toString().trim()
        if (text.startsWith("|") && result.first().isEmpty()) result.removeAt(0)
        if (text.endsWith("|") && result.lastOrNull().isNullOrEmpty()) result.removeAt(result.lastIndex)
        return result.takeIf { it.isNotEmpty() }
    }

    fun parse(text: String): List<MarkdownBlock> {
        val result = mutableListOf<MarkdownBlock>()
        val paragraph = StringBuilder()
        var fence: Char? = null
        var fenceLength = 0
        val code = StringBuilder()
        fun add(kind: String, value: String, level: Int = 0) {
            TextDocument.chunks(value).forEach { result += MarkdownBlock(kind, it, level) }
        }
        fun flush() { if (paragraph.isNotEmpty()) { add("paragraph", paragraph.toString()); paragraph.clear() } }
        val lines = text.lines()
        var index = 0
        var tableId = 0
        while (index < lines.size) {
            val line = lines[index++]
            // Pathological files with hundreds of thousands of tiny blocks stay bounded.
            if (result.size >= 10000) throw IOException(appText("Markdown 서식이 너무 많습니다. 원문 보기로 읽어 주세요."))
            val trim = line.trimStart()
            val marker = trim.firstOrNull()
            val run = if (marker == '`' || marker == '~') trim.takeWhile { it == marker }.length else 0
            if (fence != null) {
                if (marker == fence && run >= fenceLength && trim.drop(run).isBlank()) {
                    add("code", code.toString().removeSuffix("\n")); code.clear(); fence = null
                } else code.append(line).append('\n')
                continue
            }
            if (run >= 3) { flush(); fence = marker; fenceLength = run; continue }
            val header = cells(line)
            val separator = lines.getOrNull(index)?.let(::cells)
            if (header != null && separator != null && header.size == separator.size &&
                separator.all { it.matches(Regex(":?-{3,}:?")) }) {
                flush()
                if (header.size > 32) throw IOException(appText("표의 열이 너무 많습니다. 원문 보기로 읽어 주세요."))
                val align = separator.map { when { it.startsWith(":") && it.endsWith(":") -> "center"; it.endsWith(":") -> "right"; else -> "left" } }
                fun row(values: List<String>, heading: Boolean) {
                    if (result.size >= 10000 || values.any { it.length > 3000 })
                        throw IOException(appText("표가 너무 큽니다. 원문 보기로 읽어 주세요."))
                    result += MarkdownBlock(if (heading) "table_header" else "table_row", "", cells = values.take(header.size) + List(maxOf(0, header.size - values.size)) { "" }, alignments = align, tableId = tableId)
                }
                row(header, true)
                index++
                while (index < lines.size) {
                    val values = cells(lines[index]) ?: break
                    if (lines[index].isBlank()) break
                    row(values, false)
                    index++
                }
                tableId++
                continue
            }
            when {
                trim.isBlank() -> flush()
                Regex("^#{1,6}\\s+.*").matches(trim) -> { flush(); val level = trim.takeWhile { it == '#' }.length; add("heading", trim.drop(level).trim().replace(Regex("\\s+#+$"), ""), level) }
                trim.matches(Regex("^([-*_])(?:\\s*\\1){2,}\\s*$")) -> { flush(); result += MarkdownBlock("rule", "") }
                trim.startsWith(">") -> { flush(); add("quote", trim.removePrefix(">").trimStart()) }
                Regex("^[-+*]\\s+.*").matches(trim) -> { flush(); add("list", "• " + trim.drop(2).trimStart()) }
                Regex("^\\d+[.)]\\s+.*").matches(trim) -> { flush(); add("list", trim) }
                else -> { if (paragraph.isNotEmpty()) paragraph.append('\n'); paragraph.append(line) }
            }
        }
        flush()
        if (fence != null) add("code", code.toString().removeSuffix("\n"))
        return result
    }
}
