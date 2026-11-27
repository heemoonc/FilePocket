package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

internal data class Appearance(val mode: ThemeMode, val dark: Boolean, val change: (ThemeMode) -> Unit)
internal val LocalAppearance = staticCompositionLocalOf { Appearance(ThemeMode.System, false) {} }

@Composable internal fun AppearancePicker(modifier: Modifier = Modifier) {
    val appearance = LocalAppearance.current
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(appText("화면 테마"), style = MaterialTheme.typography.labelLarge)
            val actual = if (appearance.dark) appText("다크") else appText("라이트")
            Text(if (appearance.mode == ThemeMode.System) appText("시스템 설정 · {0}", actual) else appearance.mode.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (open) AlertDialog(onDismissRequest = { open = false }, title = { Text(appText("화면 테마")) }, text = {
        Column {
            ThemeMode.entries.forEach { mode ->
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(selected = appearance.mode == mode, role = Role.RadioButton, onClick = { appearance.change(mode); open = false }), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = appearance.mode == mode, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(mode.label)
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { open = false }) { Text(appText("닫기")) } })
}
