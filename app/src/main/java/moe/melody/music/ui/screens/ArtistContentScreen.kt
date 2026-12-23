package moe.melody.music.ui.screens
import moe.melody.music.ui.components.MusicContainerDestination

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import moe.melody.music.music.LibraryCollections
import moe.melody.music.music.Song
import moe.melody.music.music.trackKey
import moe.melody.music.music.StreamApi
import moe.melody.music.music.runCatchingCancellable
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.components.SongPairRow
import moe.melody.music.ui.components.TrackRow
import moe.melody.music.ui.utils.artistAlbumColumns
import moe.melody.music.ui.utils.songColumns
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.LayerBackdrop

@Composable
internal fun ArtistContentScreen(
    artistName: String,
    artistId: String,
    pluginId: String,
    showAlbums: Boolean,
    initialSongs: List<Song>,
    initialAlbums: List<StreamApi.ArtistAlbum>,
    initialHasMore: Boolean,
    librarySongs: List<Song>? = null,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenAlbum: (StreamApi.ArtistAlbum) -> Unit,
) {
    val fileAlbums = remember(librarySongs) { librarySongs?.let(LibraryCollections::albums).orEmpty() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val columns = songColumns()
    val albumColumns = artistAlbumColumns()
    var songs by remember { mutableStateOf(initialSongs) }
    var albums by remember { mutableStateOf(initialAlbums) }
    var resolvedId by remember { mutableStateOf(artistId) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(initialHasMore) }
    var loading by remember { mutableStateOf(librarySongs == null && (if (showAlbums) initialAlbums.isEmpty() else initialSongs.isEmpty())) }
    var loadingMore by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        if (!loading) return@LaunchedEffect
        failed = false
        val result = runCatchingCancellable {
            val info = if (resolvedId.isBlank() || !showAlbums) {
                StreamApi.artistInfo(resolvedId, artistName, pluginId)
            } else null
            currentCoroutineContext().ensureActive()
            resolvedId = info?.id?.ifBlank { resolvedId } ?: resolvedId
            if (showAlbums) {
                val (items, more) = StreamApi.artistAlbums(resolvedId, 1, pluginId, artistName)
                currentCoroutineContext().ensureActive()
                albums = items.distinctBy { "${it.id}\u0000${it.mid}\u0000${it.name}" }
                hasMore = more && albums.isNotEmpty()
            } else if (info != null) {
                songs = info.hotSongs.distinctBy { it.trackKey }
                hasMore = info.hasMoreSongs && songs.isNotEmpty()
            } else {
                val (items, more) = StreamApi.artistSongs(resolvedId, 1, pluginId, artistName)
                currentCoroutineContext().ensureActive()
                songs = items.distinctBy { it.trackKey }
                hasMore = more && songs.isNotEmpty()
            }
        }
        currentCoroutineContext().ensureActive()
        failed = result.isFailure
        loading = false
    }

    fun loadMore() {
        if (librarySongs != null || loading || loadingMore || !hasMore) return
        loadingMore = true
        failed = false
        scope.launch {
            val nextPage = page + 1
            val result = runCatchingCancellable {
                if (showAlbums) {
                    val (items, more) = StreamApi.artistAlbums(resolvedId, nextPage, pluginId, artistName)
                    currentCoroutineContext().ensureActive()
                    val known = albums.map { "${it.id}\u0000${it.mid}\u0000${it.name}" }.toSet()
                    val fresh = items.distinctBy { "${it.id}\u0000${it.mid}\u0000${it.name}" }
                        .filterNot { "${it.id}\u0000${it.mid}\u0000${it.name}" in known }
                    albums = albums + fresh
                    hasMore = more && fresh.isNotEmpty()
                } else {
                    val (items, more) = StreamApi.artistSongs(resolvedId, nextPage, pluginId, artistName)
                    currentCoroutineContext().ensureActive()
                    val known = songs.mapTo(HashSet()) { it.trackKey }
                    val fresh = items.filter { known.add(it.trackKey) }
                    songs = songs + fresh
                    hasMore = more && fresh.isNotEmpty()
                }
                page = nextPage
            }
            currentCoroutineContext().ensureActive()
            failed = result.isFailure
            loadingMore = false
        }
    }

    LaunchedEffect(listState, loading, loadingMore, hasMore, failed, songs.size, albums.size) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            !loading && !loadingMore && !failed && hasMore && last >= 0 && last >= info.totalItemsCount - 3
        }.collect { if (it) loadMore() }
    }

    val albumRows = remember(albums, albumColumns) { albums.chunked(albumColumns) }
    val songRows = remember(songs, columns) { songs.chunked(columns) }
    val fileAlbumsByKey = remember(fileAlbums) { fileAlbums.associateBy { it.key } }

    DetailPage(title = if (showAlbums) "专辑" else if (librarySongs != null) "歌曲" else "热门歌曲", onBack = onBack, backdrop = backdrop,
        listState = listState, header = {}) {
        if (showAlbums) {
            itemsIndexed(albumRows, key = { _, row -> "${row.first().id}\u0000${row.first().mid}\u0000${row.first().name}" },
                contentType = { _, _ -> "album-row" }) { _, row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = ArtistContentInset, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { album ->
                        AlbumGridCell(album, onClick = { onOpenAlbum(album) }, modifier = Modifier.weight(1f),
                            destination = fileAlbumsByKey[album.id]?.destination(album.cover)
                                ?: MusicContainerDestination.Album(album.name, artistName, album.id, pluginId, album.mid, cover = album.cover))
                    }
                    repeat(albumColumns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            itemsIndexed(songRows, key = { _, row -> row.first().trackKey },
                contentType = { _, _ -> "song-row" }) { rowIndex, row ->
                SongPairRow(pair = row, startIndex = rowIndex * columns, columns = columns,
                ) { index, song ->
                    TrackRow(song = song, onClick = { onPlay(songs, index) }, onMore = { onMore(song) },
                        highlightCurrentSong = true, forceSourceTag = true, coverCorner = 8.dp,
                        contentPadding = musicDetailTrackPadding(columns))
                }
            }
        }
        if (loading || loadingMore) item {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                RefreshIndicator(text = "正在加载")
            }
        } else if (failed) item {
            TextButton("加载失败，点击重试", modifier = Modifier.fillMaxWidth().padding(16.dp), onClick = {
                if ((if (showAlbums) albums.isEmpty() else songs.isEmpty())) { loading = true; reload++ }
                else loadMore()
            })
        } else if ((if (showAlbums) albums.isEmpty() else songs.isEmpty())) item {
            EmptyHint(if (showAlbums) "暂无专辑" else "暂无歌曲")
        } else if (hasMore) item {
            TextButton("加载更多", modifier = Modifier.fillMaxWidth().padding(16.dp), onClick = { loadMore() })
        }
    }
}
