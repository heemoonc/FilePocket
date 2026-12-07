package com.filepocket.app

import android.text.format.Formatter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable internal fun LocalFileCard(model: FilesModel, d: Doc, mode: FileViewMode, activate: () -> Unit, context: (String) -> Unit) {
    val compactPhone = LocalPhoneNavigation.current != null
    val checked = model.selected.containsKey(d.uri.toString())
    var menuOpen by remember(d.uri) { mutableStateOf(false) }
    val open = { if (d.dir) model.enter(d) else model.open(d) }
    val selection: @Composable () -> Unit = {
        Checkbox(checked = checked, enabled = model.busy == null, onCheckedChange = { activate(); model.toggle(d) }, modifier = Modifier.semantics { contentDescription = appText("{0} 선택", d.name) })
    }
    val menu: @Composable () -> Unit = {
        Box {
            if (mode == FileViewMode.GRID) ThumbnailMenuButton(appText("{0} 메뉴", d.name), model.busy == null) { activate(); menuOpen = true }
            else BrowserAction(appText("{0} 메뉴", d.name), BrowserSymbol.More, enabled = model.busy == null) { activate(); menuOpen = true }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text(appText("열기")) }, onClick = { menuOpen = false; open() })
                if (!d.dir && TextDocument.supports(d.name)) DropdownMenuItem(text = { Text(appText("다른 앱으로 열기")) }, onClick = { menuOpen = false; model.openExternal(d) })
                if (model.collection != null) DropdownMenuItem(text = { Text(appText("파일이 있는 폴더 열기")) }, onClick = { menuOpen = false; model.openContainingFolder(d) })
                DropdownMenuItem(text = { Text(appText("복사")) }, enabled = d.canTransfer, onClick = { menuOpen = false; model.captureItem(d, false) })
                DropdownMenuItem(text = { Text(appText("이동")) }, enabled = d.canTransfer && d.canDelete, onClick = { menuOpen = false; model.captureItem(d, true) })
                DropdownMenuItem(text = { Text(appText("이름 변경")) }, enabled = d.canRename, onClick = { menuOpen = false; context("항목 이름 변경") })
                DropdownMenuItem(text = { Text(appText("삭제")) }, enabled = d.canDelete, onClick = { menuOpen = false; context("항목 삭제") })
                DropdownMenuItem(text = { Text(appText("상세 정보")) }, onClick = { menuOpen = false; context("항목 상세 정보") })
            }
        }
    }
    val metadata = (if (d.dir) appText("폴더") else Formatter.formatShortFileSize(model.getApplication(), d.size)) +
        if (d.modified > 0) " · " + SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(d.modified) else ""
    // Keep gestures on the actual row rather than outside a non-clickable Material
    // Surface, whose touch-blocking layer intercepted the modifier's gesture handler.
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp))
        .background(if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
        .semantics { selected = checked; onLongClick(label = appText("{0} 메뉴", d.name)) { activate(); menuOpen = true; true } }
        .fileDropFolder(d.uri, if (d.dir) PaneDropFolder.Local(model, d, model.path.lastOrNull()?.uri) else null)
        .fileDragSource(d.uri, model.busy == null,
            payload = {
                activate()
                val docs = if (d.uri.toString() in model.selected) model.selected.values.toList() else listOf(d)
                PaneDragPayload.Local(model, docs)
            }, held = { activate(); menuOpen = true })
        .clickable(enabled = model.busy == null,
            role = Role.Button, onClickLabel = if (d.dir) appText("폴더 열기") else appText("파일 열기"),
            onClick = { activate(); if (model.selected.isNotEmpty()) model.toggle(d) else open() })) {
        if (mode == FileViewMode.GRID) Column(Modifier.fillMaxWidth().padding(if (compactPhone) 0.dp else 4.dp)) {
            Box(if (compactPhone) Modifier.fillMaxWidth().aspectRatio(1f) else Modifier.fillMaxWidth().height(112.dp)) {
                FileThumbnail(model, d, Modifier.fillMaxSize(), crop = compactPhone)
                ThumbnailCheckbox(checked, model.busy == null, appText("{0} 선택", d.name),
                    Modifier.align(Alignment.TopStart)) { activate(); model.toggle(d) }
                Box(Modifier.align(Alignment.TopEnd)) { menu() }
            }
            Text(d.name, if (compactPhone) Modifier.padding(horizontal = 2.dp, vertical = 2.dp) else Modifier.padding(horizontal = 8.dp).heightIn(min = 44.dp),
                style = if (compactPhone) MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp) else MaterialTheme.typography.bodyLarge,
                maxLines = if (compactPhone) 1 else 2, overflow = TextOverflow.Ellipsis)
            val gridMetadata = if (compactPhone) { if (d.dir) appText("폴더") else Formatter.formatShortFileSize(model.getApplication(), d.size) } else metadata
            Text(if (!d.readable) appText("접근 제한") else gridMetadata, Modifier.padding(horizontal = if (compactPhone) 2.dp else 8.dp, vertical = if (compactPhone) 0.dp else 4.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (mode == FileViewMode.DETAILS) FileDetailsRow(d, model, selection, menu)
        else Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            selection()
            Spacer(Modifier.width(8.dp)); SmallFilePreview(model, d); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(metadata, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!d.readable) Text(appText("접근 제한"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp)); menu()
        }
    }
}
