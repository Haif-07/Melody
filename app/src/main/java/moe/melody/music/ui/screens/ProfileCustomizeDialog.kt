package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moe.melody.music.music.ProfileModule
import moe.melody.music.ui.components.CustomizeModuleItem
import moe.melody.music.ui.components.CustomizeModuleList
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.components.rememberDragReorderState
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import moe.melody.music.ui.effects.miuix.rememberPopupBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileCustomizeDialog(
    show: Boolean,
    order: List<ProfileModule>,
    hidden: Set<ProfileModule>,
    onDismiss: () -> Unit,
    onSave: (List<ProfileModule>, Set<ProfileModule>) -> Unit,
) {
    var draftOrder by remember(show, order) { mutableStateOf(ProfileModule.ordered(order)) }
    var draftHidden by remember(show, hidden) { mutableStateOf(hidden) }
    val dragState = rememberDragReorderState(verticalOnly = true) { from, to ->
        if (from in draftOrder.indices && to in draftOrder.indices) {
            draftOrder = draftOrder.toMutableList().apply { add(to, removeAt(from)) }
        }
    }
    GlassDialog(
        show = show, onDismissRequest = onDismiss, title = "自定义个人页",
        summary = "长按拖动调整顺序，用开关选择显示的模块",
        backdrop = rememberPopupBackdrop().takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        CustomizeModuleList(
            items = draftOrder.map { CustomizeModuleItem(it.key, it.title, it.summary, it !in draftHidden) },
            state = dragState,
            onToggle = { key, checked ->
                draftOrder.firstOrNull { it.key == key }?.let { module ->
                    draftHidden = if (checked) draftHidden - module else draftHidden + module
                }
            },
        )
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f), role = GlassDialogButtonRole.Normal) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            TextButton("保存", onClick = { onSave(draftOrder, draftHidden) }, modifier = Modifier.weight(1f),
                enabled = !dragState.isDragging && !dragState.settling,
                colors = ButtonDefaults.textButtonColorsPrimary())
        }
    }
}
