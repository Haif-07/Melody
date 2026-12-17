package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moe.melody.music.music.LibraryModule
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import moe.melody.music.ui.effects.miuix.rememberPopupBackdrop
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LibraryCustomizeDialog(
    show: Boolean,
    modules: List<LibraryModule>,
    onDismiss: () -> Unit,
    onSave: (List<LibraryModule>) -> Unit,
) {
    var selected by remember(show, modules) { mutableStateOf(modules.toSet()) }
    GlassDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = "自定义曲库",
        summary = "选择要在曲库显示的模块",
        backdrop = rememberPopupBackdrop().takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
            LibraryModule.entries.forEach { module ->
                SwitchPreference(
                    title = module.title,
                    summary = when (module) {
                        LibraryModule.ALBUM_SHELF -> "在曲库顶部浏览收藏的专辑"
                        LibraryModule.RECENT -> "显示最近 3 条播放记录"
                        LibraryModule.PLAYLISTS -> "最爱歌曲和你的所有歌单"
                        LibraryModule.FOLLOWED_ARTISTS -> "快速查看你关注的艺人"
                        LibraryModule.LOCAL_SONGS -> "预览设备中的歌曲"
                        LibraryModule.CLOUD_SONGS -> "预览云端音乐"
                    },
                    checked = module in selected,
                    onCheckedChange = { checked ->
                        selected = if (checked) selected + module else selected - module
                    },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f), role = GlassDialogButtonRole.Normal) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            TextButton(
                text = "保存",
                onClick = { onSave(LibraryModule.entries.filter { it in selected }) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
