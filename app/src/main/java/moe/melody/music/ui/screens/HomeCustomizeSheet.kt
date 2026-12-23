package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import moe.melody.music.music.HomeModule
import moe.melody.music.ui.components.CustomizeModuleItem
import moe.melody.music.ui.components.CustomizeModuleList
import moe.melody.music.ui.components.CustomizeSheet
import moe.melody.music.ui.components.rememberDragReorderState

@Composable
internal fun HomeCustomizeSheet(
    show: Boolean,
    order: List<HomeModule>,
    hidden: Set<HomeModule>,
    onDismiss: () -> Unit,
    onSave: (List<HomeModule>, Set<HomeModule>) -> Unit,
) {
    var draftOrder by remember(show, order) { mutableStateOf(HomeModule.ordered(order)) }
    var draftHidden by remember(show, hidden) { mutableStateOf(hidden - HomeModule.RECOMMENDATIONS) }
    val dragState = rememberDragReorderState(verticalOnly = true) { from, to ->
        if (from in draftOrder.indices && to in draftOrder.indices) {
            draftOrder = draftOrder.toMutableList().apply { add(to, removeAt(from)) }
        }
    }
    CustomizeSheet(
        visible = show,
        title = "自定义首页",
        confirmEnabled = !dragState.isDragging && !dragState.settling,
        onDismiss = onDismiss,
        onConfirm = { onSave(draftOrder, draftHidden) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            CustomizeModuleList(
                items = draftOrder.map {
                    CustomizeModuleItem(it.key, it.title, "", it !in draftHidden,
                        toggleEnabled = it != HomeModule.RECOMMENDATIONS)
                },
                state = dragState,
                onToggle = { key, checked ->
                    draftOrder.firstOrNull { it.key == key && it != HomeModule.RECOMMENDATIONS }?.let {
                        draftHidden = if (checked) draftHidden - it else draftHidden + it
                    }
                },
            )
        }
    }
}
