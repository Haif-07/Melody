package moe.melody.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val AlbumShelfCoverCorner = 12.dp

@Composable
internal fun LibraryAlbumShelf(
    albums: List<SavedAlbum>,
    onOpen: (SavedAlbum) -> Unit,
    contentStartInset: Dp,
    contentEndInset: Dp,
    active: Boolean = true,
    modifier: Modifier = Modifier,
    onFocusedAlbumChange: (SavedAlbum) -> Unit = {},
    initialAlbumKey: String? = null,
) {
    if (albums.isEmpty()) return
    var focusedKey by remember(initialAlbumKey) { mutableStateOf(initialAlbumKey) }
    val selected = albums.firstOrNull { it.key == focusedKey } ?: albums[albums.size / 2]
    BoxWithConstraints(modifier.fillMaxWidth().padding(start = contentStartInset, end = contentEndInset)) {
        val widthFraction = when {
            maxWidth >= 840.dp -> 0.18f
            maxWidth >= 600.dp -> 0.23f
            else -> 0.425f
        }
        val coverSize = minOf(240.dp, maxWidth * widthFraction) * 0.94f
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            ClassipodCoverFlow(
                albums = albums,
                onOpen = onOpen,
                expandedAlbumKey = null,
                onFocusedAlbumChange = {
                    focusedKey = it.key
                    onFocusedAlbumChange(it)
                },
                initialAlbumKey = initialAlbumKey,
                modifier = Modifier.fillMaxWidth().height(coverSize * (1f + ClassipodReflectionRatio)),
                active = active,
                coverCorner = AlbumShelfCoverCorner,
                coverSizeOverride = coverSize,
                immersive = false,
            )
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().padding(horizontal = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(selected.artist, color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    fontSize = 13.sp, lineHeight = 18.sp, minLines = 1,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(selected.name, color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, minLines = 1,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun LibraryRecentCard(song: Song, onClick: () -> Unit, onMore: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interaction)
    val shape = rememberSquircleShape(20.dp)
    val cover = remember(song) { StreamApi.coverUrl(song, CoverSize.MEDIUM.request).ifBlank { null } }
    Card(
        cornerRadius = 20.dp, insideMargin = PaddingValues(8.dp), colors = cardGlassColors(),
        modifier = Modifier.fillMaxWidth().chipBounce(bounce).cardGlass(shape).clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Column {
            NetCover(cover, modifier = Modifier.fillMaxWidth().height(140.dp), corner = 12.dp,
                contentDescription = song.name, maxSize = CoverSize.MEDIUM.decode)
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(song.name, modifier = Modifier.weight(1f), color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(MiuixIcons.Symbol.More.toImageVector(), contentDescription = "更多歌曲操作",
                    modifier = Modifier.size(28.dp).clip(rememberSquircleShape(8.dp)).clickable(onClick = onMore).padding(4.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions)
            }
            Text(song.artistText, modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 6.dp),
                color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
