package moe.melody.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.CoverSize
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.Song
import moe.melody.music.music.trackKey
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.EmptyState
import moe.melody.music.ui.components.LocalSystemBarsHidden
import moe.melody.music.ui.components.trackRowPressFeedback
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AlbumShelfScreen(
    expandedKey: String?,
    onExpandedChange: (String?) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    initialAlbumKey: String? = null,
) {
    val savedAlbums by MusicLibrary.savedAlbums.collectAsState()
    val albums = remember(savedAlbums) { savedAlbums.asReversed() }
    var entryAlbumKey by rememberSaveable(initialAlbumKey) {
        mutableStateOf(initialAlbumKey ?: albums.randomOrNull()?.key)
    }
    LaunchedEffect(albums) {
        if (albums.isNotEmpty() && albums.none { it.key == entryAlbumKey }) {
            entryAlbumKey = albums.random().key
        }
    }
    val expandedAlbum = albums.firstOrNull { it.key == expandedKey }
    var retainedAlbum by remember { mutableStateOf(expandedAlbum) }
    var focusedAlbumKey by remember { mutableStateOf<String?>(null) }
    val focusedAlbum = expandedAlbum ?: albums.firstOrNull { it.key == focusedAlbumKey }
        ?: albums.firstOrNull { it.key == entryAlbumKey }
    val cover = remember(focusedAlbum) {
        focusedAlbum?.cover?.ifBlank {
            val song = focusedAlbum.songs.firstOrNull { it.cover.isNotBlank() || it.picId.isNotBlank() }
                ?: focusedAlbum.songs.firstOrNull()
            song?.let { StreamApi.coverUrl(it, CoverSize.MEDIUM.request) }.orEmpty()
        }?.let { StreamApi.sizedCover(it, CoverSize.MEDIUM.request) }?.ifBlank { null }
    }
    LaunchedEffect(expandedAlbum) {
        if (expandedAlbum != null) retainedAlbum = expandedAlbum
        else if (expandedKey != null) onExpandedChange(null)
    }
    MusicDetailTheme(cover, useCardBackground = true) { colors, _ ->
    CompositionLocalProvider(LocalSystemBarsHidden provides true) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (albums.isEmpty()) {
                EmptyState(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                    text = "收藏专辑后，就能在这里横屏浏览", modifier = Modifier.fillMaxSize())
            } else {
                if (entryAlbumKey != null) LibraryAlbumShelf(
                    albums = albums,
                    onOpen = { album -> onExpandedChange(album.key.takeUnless { it == expandedKey }) },
                    contentStartInset = 0.dp,
                    contentEndInset = 0.dp,
                    coverWidthFraction = 0.42f,
                    maxCoverSize = (maxHeight * 0.53f).coerceAtLeast(64.dp),
                    immersive = true,
                    expandedAlbumKey = expandedKey,
                    modifier = Modifier.offset(y = 12.dp),
                    onFocusedAlbumChange = { focusedAlbumKey = it.key },
                    initialAlbumKey = entryAlbumKey,
                )
                AnimatedVisibility(
                    visible = expandedAlbum != null,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.53f)
                        .fillMaxHeight().padding(top = 16.dp, end = 24.dp, bottom = 16.dp),
                    enter = fadeIn(tween(260)) + slideInHorizontally(tween(360)) { it / 8 },
                    exit = fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 8 },
                ) {
                    val album = expandedAlbum ?: retainedAlbum
                    if (album != null) key(album.key) {
                        AlbumShelfTracks(album, onPlay)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun AlbumShelfTracks(album: SavedAlbum, onPlay: (List<Song>, Int) -> Unit) {
    var songs by remember { mutableStateOf(album.songs) }
    var loading by remember { mutableStateOf(songs.isEmpty()) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(album.key, reload) {
        if (songs.isNotEmpty()) return@LaunchedEffect
        loading = true
        failed = false
        try {
            val info = withTimeoutOrNull(20_000L) {
                StreamApi.albumInfo(album.albumId, album.pluginId, album.albumMid, album.name, album.artist)
            }
            currentCoroutineContext().ensureActive()
            if (info == null) failed = true
            else {
                songs = info.songs
                if (songs.isNotEmpty()) MusicLibrary.updateSavedAlbum(album.copy(
                    name = info.name.ifBlank { album.name }, artist = info.artist.ifBlank { album.artist },
                    cover = info.cover.ifBlank { album.cover }, albumId = info.id.ifBlank { album.albumId },
                    albumMid = info.mid.ifBlank { album.albumMid }, songs = songs,
                    publishDate = info.publishDate.ifBlank { album.publishDate },
                    description = info.description.ifBlank { album.description },
                ))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    if (loading || songs.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text(if (loading) "正在加载歌曲" else if (failed) "歌曲加载失败" else "暂无歌曲",
                color = MiuixTheme.colorScheme.onSurfaceSecondary)
            if (failed) TextButton("重试", onClick = { reload++ })
        }
    } else {
        val playingKey by remember {
            PlaybackController.state.map { it.song?.trackKey }.distinctUntilChanged()
        }.collectAsState(initial = remember { PlaybackController.state.value.song?.trackKey })
        val density = LocalDensity.current
        BoxWithConstraints(Modifier.fillMaxSize().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center) {
            // Round in pixels before sizing the list so no fraction of row six is visible.
            val rowHeightPx = (constraints.maxHeight / 5).coerceAtLeast(1)
            val rowHeight = with(density) { rowHeightPx.toDp() }
            LazyColumn(Modifier.fillMaxWidth().height(with(density) { (rowHeightPx * 5).toDp() })) {
                itemsIndexed(
                    items = songs,
                    key = { index, song -> "${song.source}:${song.id}:$index" },
                    contentType = { _, _ -> "albumTrack" },
                ) { index, song ->
                    AlbumShelfTrackRow(
                        song = song, number = index + 1,
                        current = playingKey == song.trackKey,
                        onPlay = { onPlay(songs, index) },
                        modifier = Modifier.height(rowHeight),
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumShelfTrackRow(song: Song, number: Int, current: Boolean,
                               onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MiuixTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier.fillMaxWidth().drawWithContent {
            if (pressed) drawRect(scheme.onSurface.copy(alpha = 0.06f))
            drawContent()
        }.trackRowPressFeedback(interactionSource = interaction, onClick = onPlay, indication = null)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(number.toString().padStart(2, '0'), Modifier.width(26.dp),
            color = if (current) scheme.primary else scheme.onSurfaceSecondary,
            fontSize = 12.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End, maxLines = 1)
        Text(song.name, Modifier.weight(1f), color = if (current) scheme.primary else scheme.onSurface,
            fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
