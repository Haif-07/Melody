package moe.melody.music.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import moe.melody.music.music.CoverSize
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.music.trackKey
import moe.melody.music.ui.components.EmptyState
import moe.melody.music.ui.components.LocalSystemBarsHidden
import moe.melody.music.ui.components.TrackRowTrailingAction
import moe.melody.music.ui.components.TrackTrailingSlot
import moe.melody.music.ui.components.trackRowPressFeedback
import moe.melody.music.ui.theme.miuixLocalColors
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val AlbumShelfVisibleTrackCount = 5
private val AlbumShelfTrackHorizontalPadding = 12.dp

@Composable
fun AlbumShelfScreen(
    expandedKey: String?,
    onExpandedChange: (String?) -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    initialAlbumKey: String? = null,
    onMore: (Song) -> Unit = {},
) {
    val savedAlbums by MusicLibrary.savedAlbums.collectAsState()
    val sourceAlbums = remember(savedAlbums) { savedAlbums.asReversed() }
    var entryAlbumKey by rememberSaveable(initialAlbumKey) {
        mutableStateOf(initialAlbumKey ?: sourceAlbums.randomOrNull()?.key)
    }
    LaunchedEffect(sourceAlbums) {
        if (sourceAlbums.isNotEmpty() && sourceAlbums.none { it.key == entryAlbumKey }) {
            entryAlbumKey = sourceAlbums.random().key
        }
    }
    val albums = remember(sourceAlbums, entryAlbumKey) { centeredShelfAlbums(sourceAlbums, entryAlbumKey) }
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
    val artwork = rememberAlbumArtwork(cover)
    val background = rememberAlbumShelfBackground(artwork?.bitmap)
    val surface = lerp(background.bottom, Color.Black, 0.40f)
    val colors = remember(artwork?.palette, surface) {
        albumControlColors(artwork?.palette, dark = surface.luminance() < 0.25f)
            .copy(background = surface, surface = surface)
    }
    CompositionLocalProvider(miuixLocalColors provides colors, LocalSystemBarsHidden provides true) {
        BoxWithConstraints(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            AlbumShelfBackground(background, Modifier.fillMaxSize())
            if (albums.isEmpty()) {
                EmptyState(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                    text = "收藏专辑后，就能在这里横屏浏览", modifier = Modifier.fillMaxSize())
            } else {
                val coverSize = classipodLandscapeCoverSize(maxWidth, maxHeight)
                val firstTrackTop = albumShelfCoverTop(coverSize, maxHeight)
                val coverStart = maxWidth * (0.5f + ClassipodExpandedOffsetFraction) - coverSize / 2f
                val tracksEndPadding = (coverStart - AlbumShelfTrackHorizontalPadding).coerceAtLeast(24.dp)
                if (entryAlbumKey != null) ClassipodCoverFlow(
                    albums = albums,
                    onOpen = { album -> onExpandedChange(album.key.takeUnless { it == expandedKey }) },
                    expandedAlbumKey = expandedKey,
                    modifier = Modifier.fillMaxSize(),
                    onFocusedAlbumChange = { focusedAlbumKey = it.key },
                    initialAlbumKey = entryAlbumKey,
                )
                AnimatedVisibility(
                    visible = expandedAlbum != null,
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.53f)
                        .fillMaxHeight()
                        .padding(end = tracksEndPadding),
                    enter = fadeIn(tween(260)) + slideInHorizontally(tween(360)) { it / 8 },
                    exit = fadeOut(tween(180)) + slideOutHorizontally(tween(260)) { it / 8 },
                ) {
                    val album = expandedAlbum ?: retainedAlbum
                    if (album != null) key(album.key) {
                        AlbumShelfTracks(album, onPlay, onMore, firstTrackTop)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumShelfTracks(
    album: SavedAlbum,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    firstTrackTop: Dp,
) {
    var songs by remember { mutableStateOf(album.songs) }
    var loading by remember { mutableStateOf(songs.isEmpty()) }
    var failure by remember { mutableStateOf<StreamApi.AlbumFailure?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(album.key, reload) {
        if (songs.isNotEmpty()) return@LaunchedEffect
        loading = true
        failure = null
        try {
            val result = StreamApi.albumInfo(album.albumId, album.pluginId, album.albumMid, album.name, album.artist)
            currentCoroutineContext().ensureActive()
            if (result is StreamApi.AlbumResult.Unavailable) failure = result.reason
            else if (result is StreamApi.AlbumResult.Success) {
                val info = result.info
                songs = info.songs
                if (songs.isNotEmpty()) MusicLibrary.updateSavedAlbum(album.copy(
                    name = info.name.ifBlank { album.name }, artist = info.artist.ifBlank { album.artist },
                    cover = info.cover.ifBlank { album.cover }, albumId = info.id,
                    albumMid = info.mid, pluginId = info.pluginId, songs = songs,
                    publishDate = info.publishDate.ifBlank { album.publishDate },
                    description = info.description.ifBlank { album.description },
                ))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failure = StreamApi.AlbumFailure.LOAD_FAILED
        } finally {
            loading = false
        }
    }
    if (loading || songs.isEmpty()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Text(if (loading) "正在加载歌曲" else failure?.message ?: "暂无歌曲",
                color = MiuixTheme.colorScheme.onSurfaceSecondary)
            if (failure?.retryable == true) TextButton("重试", onClick = { reload++ })
        }
    } else {
        // Observe track/status changes without recomposing the list for playback position ticks.
        val playback by remember {
            PlaybackController.state.map { it.song to it.isPlaying }.distinctUntilChanged()
        }.collectAsState(initial = remember {
            PlaybackController.state.value.let { it.song to it.isPlaying }
        })
        val currentIndex = remember(songs, playback.first) {
            albumShelfTrackIndex(songs, playback.first)
        }
        val density = LocalDensity.current
        val listState = rememberLazyListState()
        val flingBehavior = rememberSnapFlingBehavior(listState, snapPosition = SnapPosition.Start)
        val numberStyle = MiuixTheme.textStyles.body1.copy(
            fontSize = 14.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
        val textMeasurer = rememberTextMeasurer()
        val numberDigits = songs.size.toString().length
        val numberWidthPx = remember(numberDigits, numberStyle, textMeasurer, density) {
            textMeasurer.measure("0".repeat(numberDigits), numberStyle, maxLines = 1).size.width
        }
        val leadingWidth = (with(density) { numberWidthPx.toDp() } + 8.dp).coerceAtLeast(32.dp)
        var textHeightPx by remember(density) { mutableIntStateOf(with(density) { 21.sp.roundToPx() }) }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val firstTrackTopPx = with(density) { firstTrackTop.roundToPx() }
            // Keep the approved first text position and mirror its screen margin below row five.
            val rowHeightPx = ((constraints.maxHeight - 2 * firstTrackTopPx - textHeightPx) /
                (AlbumShelfVisibleTrackCount - 1f)).roundToInt().coerceIn(
                1, (constraints.maxHeight / AlbumShelfVisibleTrackCount).coerceAtLeast(1),
            )
            val rowHeight = with(density) { rowHeightPx.toDp() }
            LazyColumn(
                Modifier.fillMaxWidth()
                    .height(with(density) { (rowHeightPx * AlbumShelfVisibleTrackCount).toDp() }),
                state = listState,
                flingBehavior = flingBehavior,
            ) {
                itemsIndexed(
                    items = songs,
                    key = { index, song -> "${song.source}:${song.id}:$index" },
                    contentType = { _, _ -> "albumTrack" },
                ) { index, song ->
                    AlbumShelfTrackRow(
                        song = song, number = index + 1,
                        current = currentIndex == index, playing = playback.second,
                        numberStyle = numberStyle,
                        leadingWidth = leadingWidth,
                        onPlay = {
                            val latest = PlaybackController.state.value
                            if (albumShelfTrackIndex(songs, latest.song) == index) {
                                if (latest.isPlaying) PlaybackController.pause() else PlaybackController.play()
                            } else {
                                onPlay(songs, index)
                            }
                        },
                        onMore = { onMore(song) },
                        onTextHeightChanged = { height ->
                            if (index == 0 && height > 0) textHeightPx = height
                        },
                        modifier = Modifier.height(rowHeight),
                    )
                }
            }
        }
    }
}

private fun albumShelfTrackIndex(songs: List<Song>, current: Song?): Int {
    if (current == null) return -1
    return songs.indexOfFirst { it.trackKey == current.trackKey }.takeIf { it >= 0 }
        ?: songs.indexOfFirst {
            it.name.isNotBlank() && it.artists.isNotEmpty() &&
                it.name.trim() == current.name.trim() && it.artists == current.artists &&
                (it.album.isBlank() || current.album.isBlank() || it.album == current.album)
        }
}

@Composable
private fun AlbumShelfTrackRow(
    song: Song,
    number: Int,
    current: Boolean,
    playing: Boolean,
    numberStyle: TextStyle,
    leadingWidth: Dp,
    onPlay: () -> Unit,
    onMore: () -> Unit,
    onTextHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.fillMaxWidth().semantics { selected = current }
            .trackRowPressFeedback(interactionSource = interaction, onClick = onPlay, indication = null)
            .padding(horizontal = AlbumShelfTrackHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(leadingWidth, TrackTrailingSlot), contentAlignment = Alignment.Center) {
            if (current) AlbumShelfPlayingIcon(playing, color = scheme.onSurfaceSecondary)
            else Text(number.toString(), color = scheme.onSurfaceSecondary,
                style = numberStyle,
                textAlign = TextAlign.Center, maxLines = 1)
        }
        Text(song.name, Modifier.weight(1f), color = scheme.onSurface,
            fontSize = 15.sp, lineHeight = 21.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            onTextLayout = { onTextHeightChanged(it.size.height) })
        TrackRowTrailingAction(onClick = onMore) {
            Icon(MiuixIcons.Symbol.More.toImageVector(), contentDescription = "更多歌曲操作",
                modifier = Modifier.size(24.dp),
                tint = scheme.onSurfaceSecondary)
        }
    }
}
