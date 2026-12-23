package moe.melody.music.ui.screens
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import moe.melody.music.music.StreamApi.SearchAlbum
import moe.melody.music.music.StreamApi.SearchArtist
import moe.melody.music.music.StreamApi.SearchPlaylist
import moe.melody.music.music.SearchHistoryStore
import moe.melody.music.music.Song
import moe.melody.music.music.trackKey
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.LocalIsWideScreen
import moe.melody.music.music.WallpaperBackground
import moe.melody.music.music.WallpaperManager
import moe.melody.music.music.StreamApi
import moe.melody.music.music.runCatchingCancellable
import moe.melody.music.ui.components.ConfirmDialog
import moe.melody.music.ui.effects.contentCrossfade
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.effects.miuix.rememberPopupBackdrop
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import moe.melody.music.ui.basic.SearchImeBridge
import moe.melody.music.ui.search.SearchBarBlockHeight
import moe.melody.music.ui.search.SearchTabRowGap
import moe.melody.music.ui.utils.globalTabRowWidth
import moe.melody.music.ui.utils.isTabRowWidthLimited
import moe.melody.music.ui.utils.searchTopInsets
import moe.melody.music.ui.utils.songColumns
import moe.melody.music.music.LocalRailContentInset
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.atomic.AtomicInteger

@Composable
fun ColumnScope.HyperSearchScreen(
    query: String,
    onQueryText: (String) -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String, String, String) -> Unit,
    onOpenPlaylist: (SearchPlaylist) -> Unit,
    active: Boolean,
    onScrollStrengthChange: (Float) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current

    var searchedKeyword by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var pendingKeyword by remember { mutableStateOf("") }
    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var artists by remember { mutableStateOf<List<SearchArtist>>(emptyList()) }
    var albums by remember { mutableStateOf<List<SearchAlbum>>(emptyList()) }
    var playlists by remember { mutableStateOf<List<SearchPlaylist>>(emptyList()) }
    var addingPlaylistIds by remember { mutableStateOf(setOf<String>()) }
    var category by remember { mutableIntStateOf(0) }
    var page by remember { mutableIntStateOf(1) }
    var noMore by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var playlistPage by remember { mutableIntStateOf(1) }
    var playlistsNoMore by remember { mutableStateOf(false) }
    var loadingMorePlaylists by remember { mutableStateOf(false) }
    val searchSeq = remember { AtomicInteger(0) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var songsPageJob by remember { mutableStateOf<Job?>(null) }
    var playlistsPageJob by remember { mutableStateOf<Job?>(null) }
    val songListState = rememberLazyListState()
    val artistListState = rememberLazyListState()
    val albumListState = rememberLazyListState()
    val playlistListState = rememberLazyListState()
    val listStates = remember(songListState, artistListState, albumListState, playlistListState) {
        listOf(songListState, artistListState, albumListState, playlistListState)
    }

    val pagerState = rememberPagerState(pageCount = { 4 })
    val searched = searchedKeyword.isNotBlank()
    val searchHistory by SearchHistoryStore.items.collectAsState()
    val searchPluginId = MusicLibrary.settings.collectAsState().value.searchPluginId
    var searchedPluginId by remember { mutableStateOf(searchPluginId) }
    val enabledPlugins by moe.melody.music.music.MusicFreePluginStore.plugins.collectAsState()
    val sourceMissing = remember(searchPluginId, enabledPlugins) {
        enabledPlugins.none { it.enabled && it.id == searchPluginId }
    }
    val wallpaperState by WallpaperManager.state.collectAsState()

    val density = LocalDensity.current
    val wideScreen = LocalIsWideScreen.current

    val searchSongColumns = songColumns()

    val railTopShift = if (wideScreen) {
        val railProgress = (
            LocalRailContentInset.current() /
                (GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth)
            ).coerceIn(0f, 1f)
        (GlassNavigationRailDefaults.CollapsedTop + GlassNavigationRailDefaults.CollapsedHeight + 4.dp) *
            (1f - railProgress)
    } else {
        0.dp
    }

    val searchTopInset = with(density) { searchTopInsets().getTop(density).toDp() }

    val searchBarBottom = searchTopInset + SearchBarBlockHeight + railTopShift

    val searchCutout = WindowInsets.displayCutout.asPaddingValues()
    val searchCutoutStart = searchCutout.calculateStartPadding(LayoutDirection.Ltr)
    val searchCutoutEnd = searchCutout.calculateEndPadding(LayoutDirection.Ltr)
    val contentStartPadding = LocalRailContentInset.current() + searchCutoutStart
    val contentEndPadding = searchCutoutEnd

    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var clearingHistory by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { SearchHistoryStore.init(context) }

    fun cancelSearchRequests() {
        // Invalidate callbacks before cancellation: a source plugin can swallow cancellation.
        searchSeq.incrementAndGet()
        searchJob?.cancel()
        songsPageJob?.cancel()
        playlistsPageJob?.cancel()
        pendingKeyword = ""
        loading = false
        loadingMore = false
        loadingMorePlaylists = false
    }

    fun clearSearchResults() {
        songs = emptyList()
        artists = emptyList()
        albums = emptyList()
        playlists = emptyList()
        searchedKeyword = ""
        category = 0
        page = 1
        noMore = false
        playlistPage = 1
        playlistsNoMore = false
    }

    suspend fun runThreeWaySearch(keyword: String) {
        val kw = keyword.trim()
        if (kw.isBlank()) return
        val my = searchSeq.incrementAndGet()
        pendingKeyword = kw
        searchedPluginId = searchPluginId
        loading = true
        try {
            // All requests belong to this search, so cancelling it cancels every child.
            coroutineScope {
                val sJob = async {
                    runCatchingCancellable {
                        StreamApi.searchSongs(kw, 30, 1) { partial ->
                            if (my == searchSeq.get()) songs = partial.distinctBy { it.trackKey }
                        }
                    }.getOrElse { emptyList() }
                }
                val aJob = async { runCatchingCancellable { StreamApi.searchArtists(kw, 30) }.getOrElse { emptyList() } }
                val alJob = async { runCatchingCancellable { StreamApi.searchAlbums(kw, 30) }.getOrElse { emptyList() } }
                val pJob = async { runCatchingCancellable { StreamApi.searchPlaylists(kw, 30) }.getOrElse { emptyList() } }
                val sList = sJob.await().distinctBy { it.trackKey }
                if (my != searchSeq.get()) return@coroutineScope
                songs = sList
                page = 1
                noMore = sList.isEmpty()
                if (kw != searchedKeyword) category = 0
                searchedKeyword = kw
                SearchHistoryStore.add(kw)

                val aList = aJob.await()
                if (my != searchSeq.get()) return@coroutineScope
                artists = aList
                val alList = alJob.await()
                if (my != searchSeq.get()) return@coroutineScope
                albums = alList
                val pList = pJob.await()
                if (my != searchSeq.get()) return@coroutineScope
                playlists = pList.distinctBy { it.id }
                playlistPage = 1
                playlistsNoMore = pList.isEmpty()
            }
        } finally {
            if (my == searchSeq.get()) {
                loading = false
                pendingKeyword = ""
            }
        }
    }

    fun loadMoreSongs() {
        if (!active || loadingMore || loading || noMore) return
        val kw = searchedKeyword
        if (kw.isBlank()) return
        val request = searchSeq.get()
        val nextPage = page + 1
        loadingMore = true
        songsPageJob = scope.launch {
            try {
                val next = runCatchingCancellable { StreamApi.searchSongs(kw, 30, nextPage) }
                    .getOrNull() ?: return@launch
                if (request != searchSeq.get() || kw != searchedKeyword) return@launch
                val known = songs.mapTo(HashSet()) { it.trackKey }
                val fresh = next.filter { known.add(it.trackKey) }
                if (fresh.isEmpty()) noMore = true
                else {
                    songs = songs + fresh
                    page = nextPage
                }
            } finally {
                if (request == searchSeq.get()) loadingMore = false
            }
        }
    }

    fun loadMorePlaylists() {
        if (!active || loadingMorePlaylists || loading || playlistsNoMore) return
        val kw = searchedKeyword
        if (kw.isBlank()) return
        val request = searchSeq.get()
        val nextPage = playlistPage + 1
        val offset = playlistPage * 30
        loadingMorePlaylists = true
        playlistsPageJob = scope.launch {
            try {
                val next = runCatchingCancellable { StreamApi.searchPlaylists(kw, 30, offset) }
                    .getOrNull() ?: return@launch
                if (request != searchSeq.get() || kw != searchedKeyword) return@launch
                val known = playlists.mapTo(HashSet()) { it.id }
                val fresh = next.filter { known.add(it.id) }
                if (fresh.isEmpty()) playlistsNoMore = true
                else {
                    playlists = playlists + fresh
                    playlistPage = nextPage
                }
            } finally {
                if (request == searchSeq.get()) loadingMorePlaylists = false
            }
        }
    }

    LaunchedEffect(query, searchPluginId, active) {
        val kw = query.trim()
        if (!active) {
            cancelSearchRequests()
            delay(520)
            clearSearchResults()
            addingPlaylistIds = emptySet()
            return@LaunchedEffect
        }
        if (kw.isBlank()) {
            cancelSearchRequests()
            clearSearchResults()
            return@LaunchedEffect
        }
        if (kw == pendingKeyword && searchPluginId == searchedPluginId) return@LaunchedEffect
        if (kw == searchedKeyword && searchPluginId == searchedPluginId) {
            cancelSearchRequests()
            return@LaunchedEffect
        }
        val sourceChanged = searchPluginId != searchedPluginId
        cancelSearchRequests()
        clearSearchResults()
        loading = true
        val request = searchSeq.get()
        if (!sourceChanged) delay(400)
        if (request != searchSeq.get()) return@LaunchedEffect
        searchJob = scope.launch { runThreeWaySearch(kw) }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { category = it }
    }

    LaunchedEffect(songListState, songs.size, searchSongColumns, active, loading) {
        if (!active || loading) return@LaunchedEffect
        snapshotFlow { songListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->

                val rows = (songs.size + searchSongColumns - 1) / searchSongColumns
                if (rows > 0 && last >= rows - 4) loadMoreSongs()
            }
    }

    LaunchedEffect(playlistListState, playlists.size, active, loading) {
        if (!active || loading) return@LaunchedEffect
        snapshotFlow { playlistListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { last ->
                val rows = playlists.size
                if (rows > 0 && last >= rows - 4) loadMorePlaylists()
            }
    }

    DisposableEffect(Unit) { onDispose { cancelSearchRequests() } }
    LaunchedEffect(active) {
        if (!active) onScrollStrengthChange(0f)
    }

    val addPlaylistToLibrary: (SearchPlaylist) -> Unit = { p ->
        if (p.id !in addingPlaylistIds) {
            addingPlaylistIds = addingPlaylistIds + p.id
            scope.launch {
                val ok = addOnlinePlaylistToLibrary(p.id, p.name, p.cover)
                addingPlaylistIds = addingPlaylistIds - p.id
                Toast.makeText(
                    context,
                    if (ok) "已添加该歌单" else "添加失败，请重试",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val stage = when {
        loading -> SearchStage.Loading
        searched -> SearchStage.Results
        else -> SearchStage.History
    }
    AnimatedContent(
        targetState = stage,
        modifier = modifier.fillMaxWidth().weight(1f),
        transitionSpec = {
            val unified = targetState != SearchStage.History
            val transform = if (unified) {
                contentCrossfade()
            } else {
                fadeIn(animationSpec = tween(240)) togetherWith fadeOut(animationSpec = tween(160))
            }
            transform.using(SizeTransform(clip = false))
        },
        label = "searchStage",
    ) { current ->
        when (current) {
        SearchStage.History -> {
            LaunchedEffect(Unit) { onScrollStrengthChange(0f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(start = contentStartPadding, end = contentEndPadding),
            ) {
                SearchHistorySection(
                    history = searchHistory,
                    topPadding = searchBarBottom + 12.dp,
                    clearing = clearingHistory,
                    onClearFinished = {
                        SearchHistoryStore.clear()
                        clearingHistory = false
                    },
                    onPick = { keyword ->
                        onQueryText(keyword)
                        val kw = keyword.trim()
                        if (kw.isNotBlank() && kw != searchedKeyword) {
                            cancelSearchRequests()
                            clearSearchResults()
                            pendingKeyword = kw
                            searchedPluginId = searchPluginId
                            loading = true
                            searchJob = scope.launch { runThreeWaySearch(kw) }
                        }
                    },
                    onClear = {
                        keyboard?.hide()
                        SearchImeBridge.hide?.invoke()
                        scope.launch {
                            delay(60)
                            showClearHistoryDialog = true
                        }
                    },
                )
            }
        }
        SearchStage.Loading -> Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(start = contentStartPadding, end = contentEndPadding),
        ) {
            LaunchedEffect(Unit) { onScrollStrengthChange(0f) }
            SearchLoadingView()
        }
        SearchStage.Results -> {
            val tabTop = searchBarBottom + SearchTabRowGap
            val listTop = tabTop + GlassTabRowDefaults.Height + SearchTabRowGap

            val rampPx = with(density) { 48.dp.toPx() }
            val scrolled by remember(pagerState, listStates) {
                derivedStateOf {
                    val state = listStates.getOrNull(pagerState.currentPage)
                    when {
                        state == null -> 0f
                        state.firstVisibleItemIndex > 0 -> 1f
                        else -> (state.firstVisibleItemScrollOffset / rampPx).coerceIn(0f, 1f)
                    }
                }
            }
            val headerStrengthState = animateFloatAsState(
                targetValue = scrolled,
                animationSpec = tween(200),
                label = "searchHeaderBand",
            )
            LaunchedEffect(Unit) {
                snapshotFlow { headerStrengthState.value }
                    .collect { onScrollStrengthChange(it) }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LaunchedEffect(searchedKeyword) {
                    if (searchedKeyword.isNotBlank()) {
                        if (pagerState.currentPage != 0) pagerState.scrollToPage(0)

                        listStates.forEach { it.scrollToItem(0) }
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!wideScreen) {
                        if (wallpaperState.showing) {
                            WallpaperBackground()
                        } else {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(MiuixTheme.colorScheme.surface),
                            )
                        }
                    }
                    HorizontalPager(
                        state = pagerState,

                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .padding(start = contentStartPadding, end = contentEndPadding),
                        beyondViewportPageCount = 1,
                    ) { page ->
                        SearchResults(
                            category = page,
                            songs = songs,
                            artists = artists,
                            albums = albums,
                            playlists = playlists,
                            loading = loading,
                            listStates = listStates,
                            topPadding = listTop,
                            onPlaySongs = onPlaySongs,
                            onMore = onMore,
                            onOpenArtist = onOpenArtist,
                            onOpenAlbum = onOpenAlbum,
                            onOpenPlaylist = onOpenPlaylist,
                            onAddPlaylist = addPlaylistToLibrary,
                            addingPlaylistIds = addingPlaylistIds,
                            onLoadMoreSongs = { loadMoreSongs() },
                            loadingMoreSongs = loadingMore,
                            onLoadMorePlaylists = { loadMorePlaylists() },
                            loadingMorePlaylists = loadingMorePlaylists,
                            sourceMissing = sourceMissing,
                            searchPluginId = searchPluginId,
                        )
                    }
                }

                val tabRowWidthLimited = isTabRowWidthLimited()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = tabTop)
                        .padding(
                            start = contentStartPadding + GlassTopAppBarDefaults.HorizontalPadding,
                            end = contentEndPadding + GlassTopAppBarDefaults.HorizontalPadding,
                        )
                        .zIndex(2f),
                ) {
                    GlassTabRow(
                        tabs = listOf("歌曲", "歌手", "专辑", "歌单"),
                        selectedIndex = pagerState.currentPage,
                        onSelect = { index ->

                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        backdrop = null,
                        modifier = Modifier.globalTabRowWidth(tabRowWidthLimited),
                        colors = GlassTabRowDefaults.primaryColors(),
                    )
                }
            }
        }
        }
    }

    ConfirmDialog(
        show = showClearHistoryDialog,
        title = "清除搜索历史",
        summary = "确认清空所有搜索历史吗？",
        confirmText = "清空",
        onConfirm = {
            showClearHistoryDialog = false
            clearingHistory = true
        },
        onDismiss = { showClearHistoryDialog = false },
        backdrop = rememberPopupBackdrop(),
    )
}

private enum class SearchStage { History, Loading, Results }

@Composable
private fun SearchLoadingView() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        RefreshIndicator(text = "正在搜索", size = 22.dp, strokeWidth = 2.dp)
    }
}
