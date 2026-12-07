package com.filepocket.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Each callback is bound to the pane that owns this home, independently of sidebar focus. */
internal data class HomeDestinations(
    val storage: List<LocationShortcut>,
    val webdav: List<LocationShortcut>,
    val favorites: List<LocationShortcut>,
    val enabled: Boolean,
    val newConnection: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun HomePanel(
    destinations: HomeDestinations,
    broadAccess: Boolean,
    requestStorageAccess: () -> Unit,
    addFolder: () -> Unit,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item(key = "home-title") {
            Text(appText("홈"), Modifier.padding(vertical = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        item(key = "storage-heading") { HomeSectionHeading(appText("저장소"), destinations.enabled, addFolder) }
        items(destinations.storage, key = { "storage-" + it.id }) { HomeDestinationRow(it) }
        if (destinations.storage.isEmpty()) item(key = "storage-empty") { HomeEmpty(appText("추가한 항목이 없습니다")) }
        item(key = "storage-actions") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!broadAccess) TextButton(enabled = destinations.enabled, onClick = requestStorageAccess) { Text(appText("전체 파일 접근 허용")) }
            }
        }
        item(key = "webdav-heading") { HomeSectionHeading(appText("네트워크"), destinations.enabled, destinations.newConnection, "새 네트워크 연결") }
        items(destinations.webdav, key = { "webdav-" + it.id }) { HomeDestinationRow(it) }
        if (destinations.webdav.isEmpty()) item(key = "webdav-empty") { HomeEmpty(appText("저장한 연결이 없습니다.")) }
        item(key = "favorites-heading") { HomeSectionHeading(appText("즐겨찾기")) }
        items(destinations.favorites, key = { "favorite-" + it.id }) { HomeDestinationRow(it) }
        if (destinations.favorites.isEmpty()) item(key = "favorites-empty") { HomeEmpty(appText("폴더 메뉴에서 추가하세요")) }
    }
}

@Composable private fun HomeSectionHeading(label: String, enabled: Boolean = true, add: (() -> Unit)? = null, addLabel: String = "추가 저장소 연결") {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
            if (add != null) BrowserAction(appText(addLabel), BrowserSymbol.Plus, enabled, add)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable private fun HomeDestinationRow(shortcut: LocationShortcut) {
    Surface(onClick = shortcut.open, enabled = shortcut.enabled, color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (shortcut.enabled) 1f else .38f),
        shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BrowserIcon(shortcut.symbol)
            Spacer(Modifier.width(12.dp))
            Text(shortcut.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            BrowserIcon(BrowserSymbol.ChevronRight)
        }
    }
}

@Composable private fun HomeEmpty(label: String) {
    Text(label, Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
