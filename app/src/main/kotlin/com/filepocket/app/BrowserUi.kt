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
