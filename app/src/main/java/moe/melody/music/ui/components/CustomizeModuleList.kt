package moe.melody.music.ui.components

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.isActive
import moe.melody.music.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class CustomizeModuleItem(
    val key: String,
    val title: String,
    val summary: String,
    val visible: Boolean,
    val toggleEnabled: Boolean = true,
)

@Composable
internal fun CustomizeModuleList(
    items: List<CustomizeModuleItem>,
    state: DragReorderState,
    onToggle: (String, Boolean) -> Unit,
) {
    val scrollState = rememberScrollState()
    val heights = remember { mutableStateMapOf<String, Int>() }
    var viewportHeight by remember { mutableIntStateOf(0) }
    fun geometry(): List<ReorderGeom> {
        var top = -scrollState.value.toFloat()
        return items.mapIndexedNotNull { index, item ->
            val height = heights[item.key] ?: return@mapIndexedNotNull null
            ReorderGeom(index, 0f, top, 0f, height.toFloat()).also { top += height }
        }
    }
    val density = LocalDensity.current
    LaunchedEffect(state.isDragging) {
        if (!state.isDragging) return@LaunchedEffect
        val edge = with(density) { 56.dp.toPx() }
        val maximumStep = with(density) { 10.dp.toPx() }
        while (isActive) {
            withFrameNanos { }
            val y = state.pointer.y
            val step = when {
                y < edge -> -maximumStep * ((edge - y) / edge).coerceIn(0.15f, 1f)
                y > viewportHeight - edge -> maximumStep *
                    ((y - (viewportHeight - edge)) / edge).coerceIn(0.15f, 1f)
                else -> 0f
            }
            if (step != 0f) {
                scrollState.scrollBy(step)
                state.onViewportScrolled()
            }
        }
    }
    // These menus contain at most six rows. Keep the lifted row composed while
    // scrolling so dragging from one end to the other cannot recycle it away.
    Column(
        Modifier.fillMaxWidth().heightIn(max = 360.dp)
            .onSizeChanged { viewportHeight = it.height }
            .dragReorderSurface(state, true, ::geometry)
            .verticalScroll(scrollState, enabled = !state.isDragging && !state.settling),
    ) {
        items.forEachIndexed { index, item ->
            key(item.key) {
                Box(
                    Modifier.fillMaxWidth()
                        .onSizeChanged { heights[item.key] = it.height }
                        .dragReorderItem(item.key, index, state, true, ::geometry),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_module_drag_handle), "长按拖动${item.title}",
                            modifier = Modifier.size(20.dp),
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.title, fontSize = 16.sp)
                            if (item.summary.isNotBlank()) Text(item.summary, fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                        Switch(
                            checked = item.visible,
                            enabled = item.toggleEnabled && !state.isDragging && !state.settling,
                            modifier = Modifier.semantics { contentDescription = "显示${item.title}" },
                            onCheckedChange = { onToggle(item.key, it) },
                        )
                    }
                }
            }
        }
    }
}
