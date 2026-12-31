package moe.melody.music.ui.screens

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi

/** Owned by the search visit so opening a detail page does not discard its results. */
internal class HyperSearchResultState {
    val searchedKeyword = mutableStateOf("")
    val loading = mutableStateOf(false)
    val pendingKeyword = mutableStateOf("")
    val songs = mutableStateOf<List<Song>>(emptyList())
    val artists = mutableStateOf<List<StreamApi.SearchArtist>>(emptyList())
    val albums = mutableStateOf<List<StreamApi.SearchAlbum>>(emptyList())
    val playlists = mutableStateOf<List<StreamApi.SearchPlaylist>>(emptyList())
    val category = mutableIntStateOf(0)
    val page = mutableIntStateOf(1)
    val noMore = mutableStateOf(false)
    val loadingMore = mutableStateOf(false)
    val playlistPage = mutableIntStateOf(1)
    val playlistsNoMore = mutableStateOf(false)
    val loadingMorePlaylists = mutableStateOf(false)
    val searchedPluginId = mutableStateOf(MusicLibrary.settings.value.searchPluginId)
    var pagerState: PagerState? = null
    var listStates: List<LazyListState>? = null
    var positionedKeyword: String = ""
    var positionedPluginId: String = ""
}

internal class ArtistSearchResultState {
    val songs = mutableStateOf<List<Song>>(emptyList())
    val albums = mutableStateOf<List<StreamApi.SearchAlbum>>(emptyList())
    val loading = mutableStateOf(false)
    val searchedKeyword = mutableStateOf("")
    var pagerState: PagerState? = null
    var listStates: List<LazyListState>? = null
    var positionedKeyword: String = ""
}
