package com.filepocket.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal data class PhoneNavigation(val expanded: Boolean, val open: () -> Unit)
internal val LocalPhoneNavigation = staticCompositionLocalOf<PhoneNavigation?> { null }

internal object PhoneGalleryPolicy {
    fun compact(windowWidthDp: Float) = windowWidthDp < 600f
    // No card padding: two independent 48dp touch targets must fit each cell.
    const val GAP_DP = 6
    fun columns(contentWidthDp: Float): Int =
        ((contentWidthDp + GAP_DP) / (96 + GAP_DP)).toInt().coerceIn(1, 3)

    fun toolbar(contentWidthDp: Float, inFolder: Boolean): NavigationToolbar {
        val candidates = listOfNotNull(NavigationCommand.SEARCH.takeIf { inFolder }, NavigationCommand.REFRESH)
        // Reserve menu 48dp, title 48dp and overflow 48dp before optional actions.
        val slots = ((contentWidthDp - 144f) / 48f).toInt().coerceAtLeast(0)
        val visible = candidates.take(slots)
        return NavigationToolbar(visible, NavigationCommand.entries.filter { (inFolder || it != NavigationCommand.SEARCH) && it !in visible })
    }
}

@Composable internal fun PhoneDrawerFrame(compact: Boolean, open: Boolean, changeOpen: (Boolean) -> Unit,
    drawer: @Composable () -> Unit, content: @Composable () -> Unit) {
    val state = rememberDrawerState(DrawerValue.Closed)
    LaunchedEffect(open, compact) { if (compact && open) state.open() else state.close() }
    LaunchedEffect(state.currentValue) { if (state.currentValue == DrawerValue.Closed && !state.isAnimationRunning) changeOpen(false) }
    BackHandler(compact && state.isOpen) { changeOpen(false) }
    ModalNavigationDrawer(drawerState = state, gesturesEnabled = compact,
        drawerContent = { if (compact) ModalDrawerSheet(Modifier.width(224.dp), windowInsets = WindowInsets(0, 0, 0, 0)) { drawer() } },
        content = content)
}
