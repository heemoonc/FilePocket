package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal data class LocationShortcut(
    val id: String, val label: String, val symbol: BrowserSymbol,
    val selected: Boolean = false, val enabled: Boolean = true, val open: () -> Unit,
)

/** Compact navigation opens named destinations; it never toggles expanded-sidebar sections. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun CompactLocations(label: String, symbol: BrowserSymbol, shortcuts: List<LocationShortcut>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TooltipBox(positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(label) } }, state = rememberTooltipState()) {
            Surface(onClick = { expanded = true },
                color = if (shortcuts.any { it.selected }) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(48.dp).semantics {
                    contentDescription = appText("{0} 목록 열기", label)
                    stateDescription = if (expanded) appText("펼쳐짐") else appText("접힘")
                }) {
                Box(contentAlignment = androidx.compose.ui.Alignment.Center) { BrowserIcon(symbol) }
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.widthIn(min = 240.dp, max = 360.dp).heightIn(max = 420.dp)) {
            DropdownMenuItem(text = { Text(label, style = MaterialTheme.typography.labelLarge) }, enabled = false, onClick = {})
            if (shortcuts.isEmpty()) DropdownMenuItem(text = { Text(appText("추가한 항목이 없습니다")) }, enabled = false, onClick = {})
            shortcuts.forEach { shortcut ->
                key(shortcut.id) {
                    DropdownMenuItem(text = { Text(shortcut.label) }, leadingIcon = { BrowserIcon(shortcut.symbol) },
                        enabled = shortcut.enabled, modifier = Modifier.semantics { selected = shortcut.selected },
                        onClick = { expanded = false; shortcut.open() })
                }
            }
        }
    }
}
