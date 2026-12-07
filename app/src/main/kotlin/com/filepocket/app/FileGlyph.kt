package com.filepocket.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

internal fun FileIconKind.drawable() = when (this) {
    FileIconKind.SHEET -> R.drawable.file_type_sheet
    FileIconKind.SLIDES -> R.drawable.file_type_slides
    FileIconKind.DOCUMENT -> R.drawable.file_type_doc
    FileIconKind.PDF -> R.drawable.file_type_pdf
    FileIconKind.TEXT -> R.drawable.file_type_text
    FileIconKind.MARKDOWN -> R.drawable.file_type_md
    FileIconKind.IMAGE -> R.drawable.file_type_photo
    FileIconKind.VIDEO -> R.drawable.file_type_video
    FileIconKind.AUDIO -> R.drawable.file_type_audio
    FileIconKind.ARCHIVE -> R.drawable.file_type_archive
    FileIconKind.CODE -> R.drawable.file_type_code
    FileIconKind.APK -> R.drawable.file_type_apk
    FileIconKind.OTHER -> R.drawable.file_type_unknown
}

/** Decorative beside the filename; never creates an extra focus stop. */
@Composable internal fun FileGlyph(directory: Boolean, name: String = "", mime: String = "", iconSize: Dp = 40.dp) {
    val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    val size = iconSize * scale
    val style = remember(name, mime) { FileIconStyle.of(name, mime) }
    val dark = LocalAppearance.current.dark
    val (foreground, background) = style.kind.colors(dark)
    val fg = Color(foreground)
    if (directory) {
        val palette = if (dark) BrowserFileColors.Dark else BrowserFileColors.Light
        Canvas(Modifier.size(size).clearAndSetSemantics { }) {
            val unit = this.size.width / 64f
            val p = Path().apply { moveTo(6*unit,19*unit); lineTo(25*unit,19*unit); lineTo(31*unit,25*unit); lineTo(58*unit,25*unit); lineTo(58*unit,50*unit); lineTo(6*unit,50*unit); close() }
            drawPath(p, Color(palette.folderFill))
            drawPath(p, Color(palette.folder), style = Stroke(2.3f*unit))
            drawLine(Color(palette.folder), androidx.compose.ui.geometry.Offset(6*unit,25*unit), androidx.compose.ui.geometry.Offset(58*unit,25*unit), 2.3f*unit)
        }
    } else Column(Modifier.size(size).background(Color(background), RoundedCornerShape(size * .15625f)).clearAndSetSemantics { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(style.kind.drawable()), contentDescription = null, tint = fg,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp))
        Text(style.extension, color = fg, fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp))
    }
}
