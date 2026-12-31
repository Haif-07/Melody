package moe.melody.music.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.melody.music.music.LocalIsWideScreen
import moe.melody.music.music.LocalRailContentInset
import moe.melody.music.music.Song
import moe.melody.music.music.trackKey
import moe.melody.music.music.StreamApi
import moe.melody.music.music.runCatchingCancellable
import moe.melody.music.music.WallpaperBackground
import moe.melody.music.music.WallpaperManager
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.effects.contentCrossfade
import moe.melody.music.ui.search.SearchBarBlockHeight
import moe.melody.music.ui.search.SearchTabRowGap
import moe.melody.music.ui.utils.globalTabRowWidth
import moe.melody.music.ui.utils.isTabRowWidthLimited
import moe.melody.music.ui.utils.searchTopInsets
import java.util.concurrent.atomic.AtomicInteger
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class ArtistSearchStage { Idle, Loading, Results }

@Composable
internal fun ColumnScope.ArtistSearchScreen(
    artistName: String,
    pluginId: String,
    query: String,
    active: Boolean,
    resultState: ArtistSearchResultState,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenAlbum: (String, String, String, String) -> Unit,
    onScrollStrengthChange: (Float) -> Unit = {},
) {
    val density = LocalDensity.current
    val wideScreen = LocalIsWideScreen.current
    val scope = rememberCoroutineScope()
    val wallpaperState by WallpaperManager.state.collectAsState()

    var songs by resultState.songs
    var albums by resultState.albums
    var loading by resultState.loading
    var searchedKeyword by resultState.searchedKeyword
    val searchSeq = remember { AtomicInteger(0) }

    val freshPagerState = rememberPagerState(pageCount = { 2 })
    val pagerState = remember(resultState) {
        resultState.pagerState ?: freshPagerState.also { resultState.pagerState = it }
    }
    val freshListStates = listOf(rememberLazyListState(), rememberLazyListState())
    val listStates = remember(resultState) {
        resultState.listStates ?: freshListStates.also { resultState.listStates = it }
    }
    val songListState = listStates[0]
    val albumListState = listStates[1]

    LaunchedEffect(query, artistName, pluginId, active) {
        val my = searchSeq.incrementAndGet()
        val kw = query.trim()
        if (!active || kw.isBlank()) {
            loading = false
            if (kw.isBlank()) {
                songs = emptyList()
                albums = emptyList()
                searchedKeyword = ""
            }
            return@LaunchedEffect
        }
        if (kw == searchedKeyword) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        try {
            delay(400)
            coroutineScope {
                val songJob = async {
                    runCatchingCancellable { StreamApi.searchArtistSongs(pluginId, artistName.trim(), kw, 50) }
                        .getOrDefault(emptyList())
                }
                val albumJob = async {
                    runCatchingCancellable { StreamApi.searchArtistAlbums(pluginId, artistName.trim(), kw, 30) }
                        .getOrDefault(emptyList())
                }
                val matchedSongs = songJob.await()
                val matchedAlbums = albumJob.await()
                if (my != searchSeq.get()) return@coroutineScope
                songs = matchedSongs.distinctBy { it.trackKey }
                albums = matchedAlbums.distinctBy { "${it.id}\u0000${it.mid}\u0000${it.name}" }
                searchedKeyword = kw
            }
        } finally {
            if (my == searchSeq.get()) {
                loading = false
            }
        }
    }

    LaunchedEffect(searchedKeyword) {
        if (searchedKeyword.isNotBlank() && resultState.positionedKeyword != searchedKeyword) {
            if (pagerState.currentPage != 0) pagerState.scrollToPage(0)
            listStates.forEach { it.scrollToItem(0) }
            resultState.positionedKeyword = searchedKeyword
        }
    }

    LaunchedEffect(active) {
        if (!active) {
            onScrollStrengthChange(0f)
        }
    }

    val keyword = query.trim()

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

    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val contentStartPadding = LocalRailContentInset.current() +
        cutout.calculateStartPadding(LayoutDirection.Ltr)
    val contentEndPadding = cutout.calculateEndPadding(LayoutDirection.Ltr)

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
        label = "artistSearchHeaderBand",
    )
    LaunchedEffect(Unit) {
        snapshotFlow { headerStrengthState.value }.collect(onScrollStrengthChange)
    }

    val stage = when {
        keyword.isEmpty() -> ArtistSearchStage.Idle
        loading -> ArtistSearchStage.Loading
        searchedKeyword.isNotBlank() -> ArtistSearchStage.Results
        else -> ArtistSearchStage.Loading
    }
    AnimatedContent(
        targetState = stage,
        modifier = Modifier.fillMaxWidth().weight(1f),
        transitionSpec = {
            contentCrossfade().using(SizeTransform(clip = false))
        },
        label = "artistSearchStage",
    ) { current ->
        when (current) {
            ArtistSearchStage.Idle -> Box(modifier = Modifier.fillMaxSize()) {
                LaunchedEffect(Unit) { onScrollStrengthChange(0f) }
            }

            ArtistSearchStage.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(start = contentStartPadding, end = contentEndPadding),
            ) {
                LaunchedEffect(Unit) { onScrollStrengthChange(0f) }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    RefreshIndicator(text = "正在搜索", size = 22.dp, strokeWidth = 2.dp)
                }
            }

            ArtistSearchStage.Results -> {
                val contentPadding = PaddingValues(
                    top = listTop,
                    bottom = secondaryBottomInset(),
                )
                Box(modifier = Modifier.fillMaxSize()) {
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
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (page == 0) {
                                    SongResultList(
                                        songs = songs,
                                        loading = loading,
                                        listState = listStates[0],
                                        contentPadding = contentPadding,
                                        onPlaySongs = onPlaySongs,
                                        onMore = onMore,
                                        onLoadMore = {},
                                        loadingMore = false,
                                    )
                                } else {
                                    if (albums.isEmpty() && !loading) {
                                        EmptyHint(
                                            text = "没有找到相关专辑",
                                            centered = true,
                                            icon = MiuixIcons.Symbol.Album2.toImageVector(),
                                        )
                                    } else {
                                        LazyColumn(
                                            state = listStates[1],
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = contentPadding,
                                        ) {
                                            items(albums, key = { "${it.id}\u0000${it.mid}\u0000${it.name}" }, contentType = { "album" }) { album ->
                                                AlbumResultRow(
                                                    album = album,
                                                    onClick = {
                                                        onOpenAlbum(album.name, album.artist, album.id, album.mid)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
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
                            tabs = listOf("歌曲", "专辑"),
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
}
