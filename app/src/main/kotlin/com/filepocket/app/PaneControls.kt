package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

/** Keep composition state; hidden children are neither measured nor placed/hit-tested. */
@Composable internal fun RowScope.RetainedPane(visible: Boolean, content: @Composable () -> Unit) {
    Layout(content = content, modifier = (if (visible) Modifier.weight(1f) else Modifier.width(0.dp).clearAndSetSemantics { }).fillMaxHeight()) { children, constraints ->
        if (!visible) layout(0, constraints.maxHeight) {}
        else {
            val child = children.single().measure(constraints)
            layout(child.width, child.height) { child.placeRelative(0, 0) }
        }
    }
}

@Composable internal fun PaneControls(layout: PaneLayout, leftBusy: Boolean, rightBusy: Boolean, collapse: (Int) -> Unit, restore: (Int) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.width(48.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        val hidden = layout.collapsed
        if (hidden != null) {
            BrowserAction(if (hidden == 0) appText("첫 번째 창 펼치기") else appText("두 번째 창 펼치기"),
                if (hidden == 0) BrowserSymbol.Expand else BrowserSymbol.Collapse) { restore(hidden) }
        } else {
            PaneCollapseAction(appText("첫 번째 창 접기"), BrowserSymbol.Collapse, enabled = !leftBusy) { collapse(0) }
            Spacer(Modifier.height(8.dp))
            PaneCollapseAction(appText("두 번째 창 접기"), BrowserSymbol.Expand, enabled = !rightBusy) { collapse(1) }
        }
    }
}

/** A transient operation lock must not flash either pane's collapse control. */
@Composable private fun PaneCollapseAction(label: String, symbol: BrowserSymbol, enabled: Boolean, onClick: () -> Unit) {
    val tint = MaterialTheme.colorScheme.onSurface
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint, disabledContentColor = tint),
        modifier = Modifier.size(48.dp).semantics { contentDescription = label }
    ) { BrowserIcon(symbol) }
}

/** Only the visible pane consumes this action; it occupies one toolbar button, not a rail. */
internal data class HiddenPaneRestore(val index: Int, val restore: () -> Unit)
internal val LocalPaneRestore = staticCompositionLocalOf<HiddenPaneRestore?> { null }

@Composable internal fun PaneRestoreAction(side: Int) {
    val hidden = LocalPaneRestore.current?.takeIf { it.index == side } ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (side == 1) VerticalDivider(Modifier.padding(horizontal = 8.dp).height(24.dp))
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(8.dp)) {
            BrowserAction(if (hidden.index == 0) appText("첫 번째 창 펼치기") else appText("두 번째 창 펼치기"),
                if (hidden.index == 0) BrowserSymbol.Expand else BrowserSymbol.Collapse) { hidden.restore() }
        }
        if (side == 0) VerticalDivider(Modifier.padding(horizontal = 8.dp).height(24.dp))
    }
}

/** Expanded navigation pairs the panes in one row; the narrow rail keeps numeric buttons. */
@Composable internal fun PaneSwitcher(compact: Boolean, active: Int, select: (Int) -> Unit) {
    val button: @Composable (Int, Modifier) -> Unit = { index, modifier ->
        Surface(onClick = { select(index) }, shape = RoundedCornerShape(8.dp),
            color = if (active == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            modifier = modifier.heightIn(min = 48.dp).semantics {
                selected = active == index
                role = Role.Tab
                contentDescription = if (index == 0) appText("첫 번째 창으로 전환") else appText("두 번째 창으로 전환")
            }) {
            Box(Modifier.padding(horizontal = if (compact) 0.dp else 8.dp), contentAlignment = Alignment.Center) {
                Text(if (compact) "${index + 1}" else appText("창 {0}", index + 1),
                    style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (compact) Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (index in 0..1) button(index, Modifier.width(48.dp))
    } else Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (index in 0..1) button(index, Modifier.weight(1f))
    }
}
