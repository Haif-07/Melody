package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.SavedAlbum
import moe.melody.music.ui.components.EmptyState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.symbol.toImageVector

@Composable
fun AlbumShelfScreen(onBack: () -> Unit, onOpenAlbum: (SavedAlbum) -> Unit, backdrop: LayerBackdrop) {
    val savedAlbums by MusicLibrary.savedAlbums.collectAsState()
    val albums = remember(savedAlbums) { savedAlbums.asReversed() }
    val bottomInset = WindowInsets.systemBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding() + 8.dp
    DetailPage(title = "专辑架", subtitle = "${albums.size} 张收藏专辑", onBack = onBack,
        backdrop = backdrop, compactTitle = true, header = {}, body = { topInset, _ ->
            BoxWithConstraints(Modifier.fillMaxSize().padding(top = topInset, bottom = bottomInset),
                contentAlignment = Alignment.Center) {
                if (albums.isEmpty()) EmptyState(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                    text = "收藏专辑后，就能在这里横屏浏览", modifier = Modifier.fillMaxSize())
                else LibraryAlbumShelf(albums = albums, onOpen = onOpenAlbum, contentStartInset = 0.dp,
                    contentEndInset = 0.dp,
                    coverWidthFraction = 0.30f,
                    maxCoverSize = ((maxHeight - 88.dp) / (1.225f * 0.94f)).coerceIn(64.dp, 320.dp))
            }
        })
}
