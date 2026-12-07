package com.filepocket.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal enum class BrowserSymbol { Menu, SelectAll, Back, Forward, Up, Search, More, Close, Folder, Cloud, Home, Star, Settings, Collapse, Expand, Down, ChevronRight, Sort, Filter, Grid, List, Details, Plus, Refresh, Android, Image, Video, Clock }

@Composable internal fun BrowserIcon(symbol: BrowserSymbol) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val scale = size.width / 24f
        fun line(vararg points: Float) {
            val path = Path().apply {
                moveTo(points[0] * scale, points[1] * scale)
                for (i in 2 until points.size step 2) lineTo(points[i] * scale, points[i + 1] * scale)
            }
            drawPath(path, color, style = Stroke(1.8f * scale))
        }
        when (symbol) {
            BrowserSymbol.Menu -> { line(3f,6f,21f,6f); line(3f,12f,21f,12f); line(3f,18f,21f,18f) }
            BrowserSymbol.SelectAll -> { line(3f,3f,21f,3f,21f,21f,3f,21f,3f,3f); line(7f,12f,10f,15f,17f,8f) }
            BrowserSymbol.Refresh -> {
                val p = Path().apply {
                    moveTo(20f*scale,9f*scale); cubicTo(18f*scale,2f*scale,7f*scale,2f*scale,4f*scale,9f*scale)
                    cubicTo(0f*scale,18f*scale,12f*scale,25f*scale,19f*scale,17f*scale)
                }
                drawPath(p, color, style = Stroke(1.8f*scale)); line(20f,3f,20f,9f,14f,9f)
            }
            BrowserSymbol.Plus -> { line(4f,12f,20f,12f); line(12f,4f,12f,20f) }
            BrowserSymbol.Android -> { line(5f,8f,19f,8f,19f,20f,5f,20f,5f,8f); line(7f,3f,9f,6f); line(17f,3f,15f,6f); line(2f,10f,2f,17f); line(22f,10f,22f,17f); line(8f,20f,8f,23f); line(16f,20f,16f,23f) }
            BrowserSymbol.Image -> { line(3f,3f,21f,3f,21f,21f,3f,21f,3f,3f); line(3f,18f,9f,12f,13f,16f,16f,13f,21f,18f); drawCircle(color, 2f*scale, Offset(15f*scale,8f*scale)) }
            BrowserSymbol.Video -> { line(3f,5f,16f,5f,16f,19f,3f,19f,3f,5f); line(16f,10f,22f,6f,22f,18f,16f,14f) }
            BrowserSymbol.Clock -> { drawCircle(color,9f*scale,Offset(12f*scale,12f*scale),style=Stroke(1.8f*scale)); line(12f,6f,12f,12f,16f,15f) }
            BrowserSymbol.Star -> {
                val p = Path()
                for (i in 0 until 10) {
                    val a = -PI / 2 + i * PI / 5; val r = if (i % 2 == 0) 10f else 4.5f
                    val x = (12f + cos(a).toFloat() * r) * scale; val y = (12f + sin(a).toFloat() * r) * scale
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close(); drawPath(p, color, style = Stroke(1.8f * scale))
            }
            BrowserSymbol.Settings -> {
                val p = Path()
                for (i in 0 until 32) {
                    val a = i * PI / 16; val r = if (i % 4 in 1..2) 10f else 7.5f
                    val x = (12f + cos(a).toFloat() * r) * scale; val y = (12f + sin(a).toFloat() * r) * scale
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close(); drawPath(p, color, style = Stroke(1.8f * scale))
                drawCircle(color, 3f * scale, Offset(12f * scale,12f * scale),style = Stroke(1.8f * scale))
            }
            BrowserSymbol.Collapse -> { line(6f,3f,6f,21f); line(18f,6f,12f,12f,18f,18f) }
            BrowserSymbol.Expand -> { line(18f,3f,18f,21f); line(6f,6f,12f,12f,6f,18f) }
            BrowserSymbol.ChevronRight -> line(9f,5f,16f,12f,9f,19f)
            BrowserSymbol.Down -> line(5f,9f,12f,16f,19f,9f)
            BrowserSymbol.Filter -> { line(3f,4f,21f,4f,14f,12f,14f,20f,10f,18f,10f,12f,3f,4f) }
            BrowserSymbol.Grid -> { for (x in listOf(3f,14f)) for (y in listOf(3f,14f)) line(x,y,x+7f,y,x+7f,y+7f,x,y+7f,x,y) }
            BrowserSymbol.List -> { for (y in listOf(5f,12f,19f)) { line(3f,y,5f,y); line(9f,y,21f,y) } }
            BrowserSymbol.Details -> { for (y in listOf(5f,12f,19f)) { line(3f,y,11f,y); line(14f,y,16f,y); line(19f,y,22f,y) } }
            BrowserSymbol.Sort -> { line(3f,6f,21f,6f); line(3f,12f,15f,12f); line(3f,18f,9f,18f) }
            BrowserSymbol.Back -> { line(14f,5f,7f,12f,14f,19f); line(7f,12f,21f,12f) }
            BrowserSymbol.Forward -> { line(10f,5f,17f,12f,10f,19f); line(3f,12f,17f,12f) }
            BrowserSymbol.Up -> { line(5f,10f,12f,3f,19f,10f); line(12f,3f,12f,21f) }
            BrowserSymbol.Search -> { drawCircle(color,6.5f*scale,Offset(10.5f*scale,10.5f*scale),style=Stroke(1.8f*scale)); line(16f,16f,22f,22f) }
            BrowserSymbol.More -> listOf(5f,12f,19f).forEach { drawCircle(color,1.6f*scale,Offset(12f*scale,it*scale)) }
            BrowserSymbol.Close -> { line(6f,6f,18f,18f); line(18f,6f,6f,18f) }
            BrowserSymbol.Folder -> line(2f,5f,10f,5f,12f,8f,22f,8f,22f,20f,2f,20f,2f,5f)
            BrowserSymbol.Home -> { line(2f,11f,12f,3f,22f,11f); line(5f,9f,5f,21f,19f,21f,19f,9f) }
            BrowserSymbol.Cloud -> {
                val p = Path().apply { moveTo(6f*scale,19f*scale); cubicTo(-1f*scale,19f*scale,0f*scale,10f*scale,6f*scale,10f*scale); cubicTo(7f*scale,1f*scale,19f*scale,2f*scale,19f*scale,11f*scale); cubicTo(25f*scale,11f*scale,25f*scale,19f*scale,19f*scale,19f*scale); close() }
                drawPath(p,color,style=Stroke(1.8f*scale))
            }
        }
    }
}

@Composable internal fun BrowserAction(label: String, symbol: BrowserSymbol, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp).semantics { contentDescription = label }) { BrowserIcon(symbol) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun SidebarPlace(label: String, symbol: BrowserSymbol, selected: Boolean, enabled: Boolean, modifier: Modifier = Modifier, compact: Boolean = false, onClick: () -> Unit) {
    TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(), tooltip = { if (compact) PlainTooltip { Text(label) } }, state = rememberTooltipState(), modifier = modifier) {
        Surface(onClick = onClick, enabled = enabled, color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            // A temporary operation lock must not flash the entire navigation between two opacities.
            contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth().semantics {
                this.selected = selected; contentDescription = label
                if (!enabled) stateDescription = appText("작업 완료 후 이동할 수 있습니다.")
            }) {
            Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = if (compact) Arrangement.Center else Arrangement.Start) {
                BrowserIcon(symbol)
                if (!compact) {
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable internal fun SidebarSection(label: String, symbol: BrowserSymbol, expanded: Boolean, compact: Boolean,
    add: (() -> Unit)? = null, enabled: Boolean = true, addLabel: String = "추가 저장소 연결", change: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Surface(onClick = change, color = MaterialTheme.colorScheme.surface, modifier = Modifier.weight(1f).semantics {
            contentDescription = label + if (expanded) appText(" 접기") else appText(" 펼치기")
            stateDescription = if (expanded) appText("펼쳐짐") else appText("접힘")
        }) {
            Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (compact) BrowserIcon(symbol) else {
                    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BrowserIcon(if (expanded) BrowserSymbol.Down else BrowserSymbol.ChevronRight)
                }
            }
        }
        if (add != null) BrowserAction(appText(addLabel), BrowserSymbol.Plus, enabled, add)
    }
}

/** Shared breadcrumb button with symmetric text and ripple insets. */
@Composable internal fun BreadcrumbStep(label: String, current: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, color = Color.Transparent, shape = RoundedCornerShape(6.dp),
        contentColor = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
        modifier = Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).semantics { if (current) stateDescription = appText("현재 폴더") }) {
        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, modifier = Modifier.widthIn(max = 240.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge, fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

/** Decorative chevron is centered independently of the adjacent button/ripple bounds. */
@Composable internal fun BreadcrumbSeparator() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Box(Modifier.width(20.dp).height(48.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(16.dp)) {
            val scale = size.width / 16f
            val path = Path().apply { moveTo(5f * scale, 3f * scale); lineTo(11f * scale, 8f * scale); lineTo(5f * scale, 13f * scale) }
            drawPath(path, color, style = Stroke(1.5f * scale))
        }
    }
}

/** Whole path segments only: hidden ancestors remain reachable from the overflow menu. */
@Composable internal fun BreadcrumbTrail(labels: List<String>, enabled: Boolean = true, homeLabel: String? = null, onHome: () -> Unit = {}, navigate: (Int) -> Unit) {
    if (labels.isEmpty()) return
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelLarge
    fun buttonWidth(label: String) = with(density) {
        (measurer.measure(label, style.copy(fontWeight = FontWeight.SemiBold)).size.width.toDp().coerceAtMost(240.dp) + 16.dp).coerceAtLeast(48.dp)
    }
    var menuOpen by remember(labels) { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val homeWidth = homeLabel?.let { buttonWidth(it) + 20.dp } ?: 0.dp
        val widths = labels.map(::buttonWidth)
        val allWidth = widths.fold(0.dp) { sum, width -> sum + width } + 20.dp * (labels.size - 1)
        var first = 0
        if (homeWidth + allWidth > maxWidth && labels.size > 1) {
            first = labels.lastIndex
            var used = widths.last() + 68.dp // overflow button + separator
            while (first > 1 && homeWidth + used + widths[first - 1] + 20.dp <= maxWidth) {
                first--; used += widths[first] + 20.dp
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (homeLabel != null) {
                BreadcrumbStep(homeLabel, enabled = enabled, onClick = onHome)
                BreadcrumbSeparator()
            }
            if (first > 0) {
                Box {
                    Surface(onClick = { menuOpen = true }, enabled = enabled, color = Color.Transparent,
                        shape = RoundedCornerShape(6.dp), modifier = Modifier.size(48.dp).semantics { contentDescription = appText("상위 경로 목록") }) {
                        Box(contentAlignment = Alignment.Center) { Text("…", color = MaterialTheme.colorScheme.primary) }
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.widthIn(max = 360.dp).heightIn(max = 420.dp)) {
                        labels.take(first).forEachIndexed { index, label ->
                            DropdownMenuItem(text = { Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis) }, enabled = enabled,
                                onClick = { menuOpen = false; navigate(index) })
                        }
                    }
                }
                BreadcrumbSeparator()
            }
            labels.drop(first).forEachIndexed { offset, label ->
                val index = first + offset
                if (offset > 0) BreadcrumbSeparator()
                if (index == labels.lastIndex) Box(Modifier.weight(1f, fill = false)) {
                    BreadcrumbStep(label, current = true, enabled = false, onClick = {})
                } else BreadcrumbStep(label, enabled = enabled, onClick = { navigate(index) })
            }
        }
    }
}

@Composable internal fun BrowserChoice(label: String, checked: Boolean, choose: () -> Unit) {
    Surface(onClick = choose, color = Color.Transparent, shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics { selected = checked; role = Role.RadioButton }) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = checked, onClick = null)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
