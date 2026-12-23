package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import moe.melody.music.music.LibraryModule
import moe.melody.music.ui.components.CustomizeModuleItem
import moe.melody.music.ui.components.CustomizeModuleList
import moe.melody.music.ui.components.CustomizeSheet
import moe.melody.music.ui.components.rememberDragReorderState

@Composable
internal fun LibraryCustomizeDialog(
    show: Boolean,
    order: List<LibraryModule>,
    modules: List<LibraryModule>,
    onDismiss: () -> Unit,
    onSave: (List<LibraryModule>, Set<LibraryModule>) -> Unit,
) {
    var draftOrder by remember(show, order) { mutableStateOf(LibraryModule.ordered(order)) }
    var draftHidden by remember(show, modules) {
        mutableStateOf(LibraryModule.entries.filterNot { it in modules || it == LibraryModule.ALBUM_SHELF }.toSet())
    }
    val dragState = rememberDragReorderState(verticalOnly = true) { from, to ->
        if (from in draftOrder.indices && to in draftOrder.indices) {
            draftOrder = draftOrder.toMutableList().apply { add(to, removeAt(from)) }
        }
    }
    CustomizeSheet(
        visible = show,
        title = "自定义曲库",
        confirmEnabled = !dragState.isDragging && !dragState.settling,
        onDismiss = onDismiss,
        onConfirm = { onSave(draftOrder, draftHidden) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            CustomizeModuleList(
                items = draftOrder.map {
                    CustomizeModuleItem(it.key, it.title, it.customizeSummary, it !in draftHidden,
                        toggleEnabled = it != LibraryModule.ALBUM_SHELF)
                },
                state = dragState,
                onToggle = { key, checked ->
                    draftOrder.firstOrNull { it.key == key && it != LibraryModule.ALBUM_SHELF }?.let { module ->
                        draftHidden = if (checked) draftHidden - module else draftHidden + module
                    }
                },
            )
        }
    }
}

private val LibraryModule.customizeSummary: String
    get() = when (this) {
        LibraryModule.ALBUM_SHELF -> "浏览收藏的专辑"
        LibraryModule.RECENT -> "显示最近 3 条播放记录"
        LibraryModule.PLAYLISTS -> "最爱歌曲和你的所有歌单"
        LibraryModule.FOLLOWED_ARTISTS -> "快速查看你关注的艺人"
        LibraryModule.LOCAL_SONGS -> "预览设备中的歌曲"
        LibraryModule.CLOUD_SONGS -> "预览云端音乐"
    }
