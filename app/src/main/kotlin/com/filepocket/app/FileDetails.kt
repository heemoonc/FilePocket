package com.filepocket.app

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Locale

/** The header and rows share column widths, including the system font scale. */
@Composable internal fun FileDetailsHeader() {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 520.dp * scale) {
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(68.dp + 40.dp * scale.coerceAtMost(1.5f))) // selection + file glyph + identical row gaps
                Text(appText("이름"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                Text(appText("크기"), Modifier.width(88.dp * scale).padding(start = 12.dp), textAlign = TextAlign.End, style = MaterialTheme.typography.labelMedium)
                Text(appText("수정일"), Modifier.width(140.dp * scale).padding(start = 12.dp), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.width(56.dp)) // item menu and gap
            }
            HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun FileDetailsRow(d: Doc, model: FilesModel, selection: @Composable () -> Unit, menu: @Composable () -> Unit) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val size = if (d.dir) appText("폴더") else Formatter.formatShortFileSize(model.getApplication(), d.size)
    val modified = if (d.modified > 0) SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(d.modified) else appText("정보 없음")
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 520.dp * scale
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            selection()
            Spacer(Modifier.width(8.dp)); SmallFilePreview(model, d); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!wide) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(size, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(appText("수정일") + ": " + modified, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!d.readable) Text(appText("접근 제한"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (wide) {
                Text(size, Modifier.width(88.dp * scale).padding(start = 12.dp), textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(modified, Modifier.width(140.dp * scale).padding(start = 12.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp)); menu()
        }
    }
}
