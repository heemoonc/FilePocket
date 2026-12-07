package com.filepocket.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Photograph overlays need a light fill and a dark keyline in both app themes.
private val ThumbnailKeyline = Color(BrowserPalette.Light.secondaryText)

@Composable internal fun ThumbnailCheckbox(
    checked: Boolean, enabled: Boolean, label: String,
    modifier: Modifier = Modifier, onToggle: () -> Unit,
) {
    val fill = if (checked) MaterialTheme.colorScheme.primary else Color.White
    val mark = MaterialTheme.colorScheme.onPrimary
    val opacity = if (enabled) 1f else 0.38f
    Box(modifier.size(48.dp).semantics { contentDescription = label }
        .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        contentAlignment = Alignment.TopStart) {
        Canvas(Modifier.padding(start = 4.dp, top = 4.dp).size(16.dp)) {
            val inset = 0.75.dp.toPx()
            val origin = Offset(inset, inset)
            val boxSize = Size(size.width - inset * 2, size.height - inset * 2)
            val radius = CornerRadius(3.dp.toPx())
            drawRoundRect(fill, origin, boxSize, radius, alpha = opacity)
            drawRoundRect(ThumbnailKeyline, origin, boxSize, radius, alpha = opacity, style = Stroke(1.25.dp.toPx()))
            if (checked) {
                val check = Path().apply {
                    moveTo(size.width * 0.24f, size.height * 0.51f)
                    lineTo(size.width * 0.43f, size.height * 0.70f)
                    lineTo(size.width * 0.78f, size.height * 0.30f)
                }
                drawPath(check, mark, alpha = opacity, style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable internal fun ThumbnailMenuButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled,
        modifier = Modifier.size(48.dp).semantics { contentDescription = label }) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopEnd) {
            Canvas(Modifier.padding(top = 4.dp, end = 4.dp).width(4.dp).height(14.dp)) {
                val opacity = if (enabled) 1f else 0.38f
                for (fraction in listOf(0.2f, 0.5f, 0.8f)) {
                    val center = Offset(size.width / 2, size.height * fraction)
                    drawCircle(ThumbnailKeyline, 2.dp.toPx(), center, alpha = opacity)
                    drawCircle(Color.White, 1.2.dp.toPx(), center, alpha = opacity)
                }
            }
        }
    }
}
