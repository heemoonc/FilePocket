package com.filepocket.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.composed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import android.webkit.MimeTypeMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

// Observe the down event without consuming it: row clicks, scrolling, text fields
// and checkboxes still receive their normal gesture, including on an inactive pane.
internal fun Modifier.activateOnTouch(activate: () -> Unit) = composed {
    val current by rememberUpdatedState(activate)
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            current()
        }
    }
}

@Composable internal fun CompactSearch(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    BasicTextField(value = value, onValueChange = onValueChange, singleLine = true, cursorBrush = SolidColor(colors.primary),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        modifier = modifier.heightIn(min = 48.dp).onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = appText("이 폴더에서 검색") }
            .border(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outline, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
        decorationBox = { input -> Box(contentAlignment = Alignment.CenterStart) { if (value.isEmpty()) Text(appText("이 폴더에서 검색"), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium); input() } })
}

@Composable internal fun FileGlyph(directory: Boolean, name: String = "", mime: String = "") {
    val kind = FileRules.category(mime.ifEmpty { MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase(java.util.Locale.ROOT)).orEmpty() }, name)
    val palette = if (LocalAppearance.current.dark) BrowserFileColors.Dark else BrowserFileColors.Light
    val color = if (directory) Color(palette.folder) else when (kind) {
        "사진" -> Color(palette.image)
        "동영상" -> Color(palette.video)
        "음악" -> Color(palette.audio)
        "문서" -> Color(palette.document)
        "APK" -> Color(palette.apk)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Canvas(Modifier.size(24.dp)) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val p = Path()
        if (directory) {
            p.moveTo(2*sx,5*sy); p.lineTo(10*sx,5*sy); p.lineTo(12*sx,8*sy)
            p.lineTo(22*sx,8*sy); p.lineTo(22*sx,20*sy); p.lineTo(2*sx,20*sy); p.close()
            drawPath(p, color.copy(alpha=.10f))
            drawPath(p, color, style=Stroke(1.4f*sx))
            drawLine(color, Offset(3*sx,9*sy), Offset(21*sx,9*sy), 1.4f*sx)
        } else {
            p.moveTo(5*sx,2*sy); p.lineTo(14*sx,2*sy); p.lineTo(20*sx,8*sy)
            p.lineTo(20*sx,22*sy); p.lineTo(5*sx,22*sy); p.close()
            drawPath(p, color.copy(alpha=.12f)); drawPath(p,color,style=Stroke(1.4f*sx))
            drawLine(color,Offset(14*sx,2*sy),Offset(14*sx,8*sy),sx)
            drawLine(color,Offset(14*sx,8*sy),Offset(20*sx,8*sy),sx)
            if (kind == "사진" || kind == "동영상") {
                val mark = Path().apply { moveTo(8*sx,17*sy); lineTo(11*sx,12*sy); lineTo(16*sx,17*sy); close() }
                drawPath(mark,color)
            } else if (kind == "음악") {
                drawCircle(color,2*sx,Offset(10*sx,17*sy))
                drawLine(color,Offset(12*sx,17*sy),Offset(12*sx,10*sy),1.5f*sx)
            } else {
                drawLine(color,Offset(8*sx,13*sy),Offset(16*sx,13*sy),sx)
                drawLine(color,Offset(8*sx,17*sy),Offset(14*sx,17*sy),sx)
            }
        }
    }
}
