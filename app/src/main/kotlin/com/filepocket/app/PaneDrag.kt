package com.filepocket.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.isActive
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

internal sealed interface PaneDragPayload {
    val count: Int
    data class Local(val model: FilesModel, val items: List<Doc>) : PaneDragPayload { override val count get() = items.size }
    data class Remote(val model: DavModel, val items: List<DavItem>, val session: Any) : PaneDragPayload { override val count get() = items.size }
}
internal sealed interface PaneDropFolder {
    val name: String
    data class Local(val model: FilesModel, val doc: Doc, val parent: android.net.Uri?) : PaneDropFolder { override val name get() = doc.name }
    data class Remote(val model: DavModel, val item: DavItem, val parent: okhttp3.HttpUrl?) : PaneDropFolder { override val name get() = item.name }
}
/** Display decoded paths without URL credentials, query strings or fragments. */
internal fun dropDavLocation(url: okhttp3.HttpUrl): String = url.host +
    (if (url.port == 443) "" else ":${url.port}") + url.pathSegments.joinToString("/", prefix = "/")

/** Capture pane identity and parent/session, so confirmation can never silently retarget a drop. */
internal data class PendingPaneDrop(
    val side: Int, val payload: PaneDragPayload, val folder: PaneDropFolder?,
    val remote: Boolean, val parent: Any, val destinationSession: Any?,
    val sourceLabel: String, val destinationLabel: String,
)

internal class PaneDropArea { var bounds by mutableStateOf(Rect.Zero) }
internal class FolderDropTarget(val folder: PaneDropFolder) {
    var bounds by mutableStateOf(Rect.Zero)
}
internal class PaneDropTarget {
    var bounds = Rect.Zero
    var accepts: (PaneDragPayload, PaneDropFolder?) -> Boolean = { _, _ -> false }
    var drop: (PaneDragPayload, PaneDropFolder?) -> Unit = { _, _ -> }
    var destination: String = ""
}
internal class PaneDragState {
    data class Drag(val source: Int, val payload: PaneDragPayload, val point: Offset, val distance: Float = 0f)
    var drag by mutableStateOf<Drag?>(null); private set
    val targets = mutableMapOf<Int, PaneDropTarget>()
    val areas = mutableStateMapOf<Int, PaneDropArea>()
    val folders = mutableStateMapOf<Pair<Int, Any>, FolderDropTarget>()
    fun folderAt(side: Int, point: Offset): PaneDropFolder? = folders.entries.firstOrNull {
        it.key.first == side && it.value.bounds.contains(point)
    }?.value?.folder
    fun begin(source: Int, payload: PaneDragPayload, point: Offset) { if (payload.count > 0) drag = Drag(source, payload, point) }
    fun move(delta: Offset) { drag = drag?.let { it.copy(point = it.point + delta, distance = it.distance + delta.getDistance()) } }
    fun end(minDistance: Float, held: () -> Unit) {
        val current = drag ?: return
        drag = null
        if (current.distance < minDistance) { held(); return }
        val side = 1 - current.source
        val folder = folderAt(side, current.point)
        targets[side]?.takeIf { it.bounds.contains(current.point) && areas[side]?.bounds?.contains(current.point) == true && it.accepts(current.payload, folder) }?.drop?.invoke(current.payload, folder)
    }
    fun cancel() { drag = null }
}
internal data class PaneDragContext(val state: PaneDragState, val side: Int)
internal val LocalPaneDrag = staticCompositionLocalOf<PaneDragContext?> { null }

/** Long press alone opens actions; movement copies to the opposite pane or a folder within it. */
@Composable internal fun Modifier.fileDragSource(key: Any, enabled: Boolean, payload: () -> PaneDragPayload?, held: () -> Unit): Modifier {
    val context = LocalPaneDrag.current ?: return this
    var origin by remember(key) { mutableStateOf(Offset.Zero) }
    val latestPayload by rememberUpdatedState(payload)
    val latestHeld by rememberUpdatedState(held)
    val haptic = LocalHapticFeedback.current
    return this.onGloballyPositioned { origin = it.positionInRoot() }
        .pointerInput(context.state, key, enabled) {
            if (enabled) detectDragGesturesAfterLongPress(
                onDragStart = { point ->
                    latestPayload()?.let {
                        context.state.begin(context.side, it, origin + point)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onDrag = { change, delta -> change.consume(); context.state.move(delta) },
                onDragCancel = { context.state.cancel() },
                onDragEnd = { context.state.end(viewConfiguration.touchSlop, latestHeld) }
            )
        }
}

@Composable internal fun PaneDropOverlay(state: PaneDragState, side: Int, enabled: Boolean, destination: String,
                                         accepts: (PaneDragPayload, PaneDropFolder?) -> Boolean, drop: (PaneDragPayload, PaneDropFolder?) -> Unit) {
    val target = remember(state, side) { PaneDropTarget() }
    // The hit area exists only while its pane is visible and two-pane drag is enabled.
    SideEffect { target.accepts = { payload, folder -> enabled && accepts(payload, folder) }; target.drop = drop; target.destination = destination }
    DisposableEffect(state, side, enabled) {
        if (enabled) state.targets[side] = target else state.targets.remove(side)
        onDispose { if (state.targets[side] === target) state.targets.remove(side) }
    }
    val drag = state.drag
    val hovering = enabled && drag != null && drag.source != side && target.bounds.contains(drag.point)
    Box(Modifier.fillMaxSize().onGloballyPositioned { target.bounds = it.boundsInRoot() }) {
        if (enabled && drag?.source == side) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.TopCenter).padding(24.dp)) {
                Text(appText("반대편 폴더로 끌어 {0}개 복사", drag.payload.count), Modifier.padding(16.dp))
            }
        }
        if (hovering) {
            val current = drag ?: return@Box
            val folder = state.folderAt(side, current.point)
            val valid = state.areas[side]?.bounds?.contains(current.point) == true && accepts(current.payload, folder)
            val tint = if (valid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            Box(Modifier.fillMaxSize().background(tint.copy(alpha = .08f)).border(2.dp, tint), contentAlignment = Alignment.TopCenter) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(24.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (valid) appText("여기에 놓아 {0}개 복사", current.payload.count) else appText("여기에는 복사할 수 없습니다."), color = tint)
                        Text(if (folder == null) destination else appText("대상 폴더: {0}", folder.name), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

/** A folder row/card outranks the pane background, even when that folder rejects the drop. */
@Composable internal fun Modifier.fileDropFolder(key: Any, folder: PaneDropFolder?): Modifier {
    val context = LocalPaneDrag.current ?: return this
    if (folder == null) return this
    val target = remember(folder) { FolderDropTarget(folder) }
    val id = context.side to key
    DisposableEffect(context.state, id, target) {
        context.state.folders[id] = target
        onDispose { if (context.state.folders[id] === target) context.state.folders.remove(id) }
    }
    val validTint = MaterialTheme.colorScheme.primary
    val invalidTint = MaterialTheme.colorScheme.error
    return this.onGloballyPositioned { target.bounds = it.boundsInRoot() }.drawWithContent {
        drawContent()
        val drag = context.state.drag
        if (drag != null && drag.source != context.side && target.bounds.contains(drag.point)) {
            val accepted = context.state.targets[context.side]?.accepts?.invoke(drag.payload, folder) == true
            val tint = if (accepted) validTint else invalidTint
            drawRect(tint.copy(alpha = .15f))
            drawRect(tint, style = Stroke(2.dp.toPx()))
        }
    }
}

/** Scroll the destination list near its top/bottom edge while a cross-pane drag is held. */
@Composable internal fun Modifier.dragAutoScroll(scrollBy: suspend (Float) -> Unit): Modifier {
    val context = LocalPaneDrag.current ?: return this
    val area = remember { PaneDropArea() }
    DisposableEffect(context.state, context.side, area) {
        context.state.areas[context.side] = area
        onDispose { if (context.state.areas[context.side] === area) context.state.areas.remove(context.side) }
    }
    val scroll by rememberUpdatedState(scrollBy)
    val edge = with(LocalDensity.current) { 56.dp.toPx() }
    val speed = with(LocalDensity.current) { 400.dp.toPx() }
    val dragging = context.state.drag != null
    LaunchedEffect(context.state, context.side, dragging) {
        if (!dragging) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val elapsed = ((now - previous) / 1_000_000_000f).coerceAtMost(.05f)
            previous = now
            val drag = context.state.drag ?: break
            val viewport = area.bounds
            if (drag.source == context.side || !viewport.contains(drag.point)) continue
            val y = drag.point.y
            val fraction = when {
                y < viewport.top + edge -> -((viewport.top + edge - y) / edge)
                y > viewport.bottom - edge -> (y - viewport.bottom + edge) / edge
                else -> 0f
            }
            if (fraction != 0f) scroll(fraction.coerceIn(-1f, 1f) * speed * elapsed)
        }
    }
    return this.onGloballyPositioned { area.bounds = it.boundsInRoot() }
}
