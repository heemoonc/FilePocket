package com.filepocket.app

import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun TextViewer(state: TextViewerState, external: (() -> Unit)? = null) {
    val filename = state.name ?: return
    val viewport = LocalReaderViewport.current
    val tableScrolls = remember(state.blocks) { state.blocks.filter { it.kind == "table_header" }.associate { it.tableId to ScrollState(0) } }
    var encodingMenu by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = state::close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Some OEM dialogs report full display height despite starting below the
        // status bar. Bound the entire window from the activity's measured safe area.
        Box(Modifier.widthIn(max = minOf(1100.dp, viewport.width)).fillMaxWidth()
            .height(viewport.height * .96f).padding(12.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.fillMaxSize(), shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(filename, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                    BrowserAction(appText("뷰어 닫기"), BrowserSymbol.Close) { state.close() }
                }
                HorizontalDivider()
                FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.Center) {
                    if (TextDocument.markdown(filename)) {
                        FilterChip(selected = !state.preview, onClick = { state.preview = false }, label = { Text(appText("텍스트")) }, modifier = Modifier.heightIn(min = 48.dp))
                        FilterChip(selected = state.preview, enabled = state.previewNotice == null, onClick = { state.preview = true }, label = { Text("Markdown") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    TextButton(enabled = state.fontSize > 12, onClick = { state.fontSize -= 2 }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = appText("글자 크기 줄이기") }) { Text(appText("글자 −")) }
                    TextButton(enabled = state.fontSize < 28, onClick = { state.fontSize += 2 }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = appText("글자 크기 늘리기") }) { Text(appText("글자 +")) }
                    Box {
                        TextButton(enabled = !state.loading, onClick = { encodingMenu = true }, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = appText("문서 인코딩 선택") }) { Text(appText(state.detectedEncoding.ifEmpty { state.encoding })) }
                        DropdownMenu(encodingMenu, { encodingMenu = false }) {
                            listOf("자동", "UTF-8", "EUC-KR", "UTF-16LE", "UTF-16BE").forEach { value ->
                                DropdownMenuItem(text = { Text(appText(value) + if (value == state.encoding) " ✓" else "") }, onClick = { encodingMenu = false; state.changeEncoding(value) })
                            }
                        }
                    }
                    if (external != null) TextButton(onClick = { state.close(); external() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(appText("다른 앱으로 열기")) }
                }
                HorizontalDivider()
                state.previewNotice?.let { Text(it, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall) }
                when {
                    state.loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { CircularProgressIndicator(); Text(appText("문서를 읽는 중…"), Modifier.padding(16.dp)) } }
                    state.error != null -> Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(state.error!!, color = MaterialTheme.colorScheme.error) }
                    state.text.isNullOrEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(appText("빈 문서입니다."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    else -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        SelectionContainer(Modifier.widthIn(max = 840.dp).fillMaxWidth()) {
                            LazyColumn(state = state.scroll, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                if (state.preview && TextDocument.markdown(filename)) items(state.blocks) { block ->
                                    if (block.tableId >= 0) MarkdownTableRow(block, state.fontSize, tableScrolls.getValue(block.tableId))
                                    else Box(Modifier.padding(bottom = 12.dp)) { MarkdownParagraph(block, state.fontSize) }
                                }
                                else items(state.sourceChunks) { chunk -> Text(chunk, fontSize = state.fontSize.sp, lineHeight = (state.fontSize * 1.55f).sp, fontFamily = FontFamily.Monospace) }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** Rows stay lazy; all rows of a table share horizontal position. */
@Composable private fun MarkdownTableRow(block: MarkdownBlock, size: Int, scroll: ScrollState) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columnWidth = maxOf(128.dp, maxWidth / block.cells.size)
        Row(Modifier.horizontalScroll(scroll).height(IntrinsicSize.Min).background(
            if (block.kind == "table_header") MaterialTheme.colorScheme.surfaceContainerHighest
            else MaterialTheme.colorScheme.surface)) {
            block.cells.forEachIndexed { index, cell ->
                Text(markdownInline(cell), Modifier.width(columnWidth).fillMaxHeight()
                    .border(.5.dp, MaterialTheme.colorScheme.outlineVariant).padding(10.dp),
                    fontSize = size.sp, lineHeight = (size * 1.5f).sp,
                    fontWeight = if (block.kind == "table_header") FontWeight.Bold else FontWeight.Normal,
                    textAlign = when (block.alignments[index]) { "center" -> TextAlign.Center; "right" -> TextAlign.End; else -> TextAlign.Start })
            }
        }
    }
}

@Composable private fun MarkdownParagraph(block: MarkdownBlock, size: Int) {
    if (block.kind == "rule") { HorizontalDivider(Modifier.padding(vertical = 8.dp)); return }
    val headingSize = if (block.kind == "heading") (size + (7 - block.level) * 2).sp else size.sp
    val modifier = when (block.kind) {
        "code" -> Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.small).padding(12.dp)
        "quote" -> Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.small).padding(12.dp)
        else -> Modifier.fillMaxWidth()
    }
    Text(if (block.kind == "code") AnnotatedString(block.text) else markdownInline(block.text), modifier,
        fontSize = headingSize, lineHeight = (headingSize.value * 1.5f).sp,
        fontFamily = if (block.kind == "code") FontFamily.Monospace else FontFamily.Default,
        fontWeight = if (block.kind == "heading") FontWeight.Bold else FontWeight.Normal,
        color = if (block.kind == "quote") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
}

/** Text-only inline styling: never evaluates HTML or loads remote images/links. */
private fun markdownInline(text: String): AnnotatedString = buildAnnotatedString {
    val pattern = Regex("`([^`\\n]+)`|\\*\\*([^*\\n]+)\\*\\*|__([^_\\n]+)__|\\*([^*\\n]+)\\*|!\\[([^]\\n]*)]\\(([^)\\n]+)\\)|\\[([^]\\n]+)]\\(([^)\\n]+)\\)")
    var offset = 0
    pattern.findAll(text).forEach { match ->
        append(text.substring(offset, match.range.first))
        val groups = match.groupValues
        when {
            groups[1].isNotEmpty() -> { pushStyle(SpanStyle(fontFamily = FontFamily.Monospace)); append(groups[1]); pop() }
            groups[2].isNotEmpty() || groups[3].isNotEmpty() -> { pushStyle(SpanStyle(fontWeight = FontWeight.Bold)); append(groups[2].ifEmpty { groups[3] }); pop() }
            groups[4].isNotEmpty() -> { pushStyle(SpanStyle(fontStyle = FontStyle.Italic)); append(groups[4]); pop() }
            match.value.startsWith("!") -> append(appText("[이미지: {0}] ({1})", groups[5].ifEmpty { appText("설명 없음") }, groups[6]))
            else -> append("${groups[7]} (${groups[8]})")
        }
        offset = match.range.last + 1
    }
    append(text.substring(offset))
}
