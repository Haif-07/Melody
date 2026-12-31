package moe.melody.music.ui.screens
import android.animation.ValueAnimator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import moe.melody.music.R
import moe.melody.music.music.FollowedArtist
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.Song
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.components.SkeletonBlock
import moe.melody.music.ui.components.rememberSkeletonAlpha
import moe.melody.music.ui.components.SongPairRow
import moe.melody.music.ui.components.TrackRow
import moe.melody.music.ui.components.trackRowPressFeedback
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.search.SearchSourceFabReserve
import moe.melody.music.ui.basic.rememberChipBounce
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Item
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.Album1
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import moe.melody.music.music.CoverSize
import moe.melody.music.music.CoverOverrideStore
import androidx.compose.ui.text.font.FontWeight
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.LocalLibrary
import moe.melody.music.music.WebDavApi
import moe.melody.music.music.NetCover
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.StreamApi.SearchAlbum
import moe.melody.music.music.StreamApi.SearchArtist
import moe.melody.music.music.StreamApi.SearchPlaylist
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.squircle.squircleClip
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import moe.melody.music.music.SearchHistoryStore
import moe.melody.music.music.StreamApi
import moe.melody.music.music.SongRecommender
import moe.melody.music.ui.utils.contentFraction
import moe.melody.music.ui.utils.songColumns
import top.yukonga.miuix.kmp.utils.overScrollVertical
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.collectIsPressedAsState
import moe.melody.music.ui.components.CardInfoAction
import moe.melody.music.ui.components.CardInfoSection
import moe.melody.music.ui.components.SectionArrowHeading
import moe.melody.music.music.HomeModule
import top.yukonga.miuix.kmp.basic.TextButton
import moe.melody.music.ui.components.SectionHeading
import moe.melody.music.ui.components.SectionSpacing
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.components.formatTime
import moe.melody.music.music.ArtworkColorCache
import moe.melody.music.music.trackKey
import moe.melody.music.ui.theme.artworkCardFallback
import moe.melody.music.ui.theme.artworkCardSurface
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape

internal val PlayBarTopReserve = 133.dp

private const val BoardCardCount = 4
private val RecommendCardGap = 28.dp
private const val RecommendCardAngle = 50f
private val RecommendCardOutline = Brush.linearGradient(listOf(
    Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.18f),
))
private enum class RecommendSectionState { Loading, Empty, Ready }

private object RecommendStore {
    val ids = MutableStateFlow<List<String>?>(null)
    var sourceKey: String? = null
    var expandedSongs: List<Song> = emptyList()
}

private fun coveredRecommendations(songs: List<Song>): List<Song> = songs
    .filter { !it.isRadio && StreamApi.coverUrl(it, CoverSize.MEDIUM.request).isNotBlank() }
    .distinctBy { it.id }

@Composable
internal fun ExploreScreen(
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenAlbum: (MusicContainerDestination.Album) -> Unit,
    onOpenPlaylist: (StreamApi.TrendItem) -> Unit = {},
    onOpenRecommendedPlaylists: () -> Unit = {},
    onOpenRankings: () -> Unit = {},
    onOpenRadio: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenLocalLibrary: () -> Unit = {},
    onOpenCloudServers: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSourceSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    bottomInset: Dp = PlayBarTopReserve,
    playerTopInRoot: () -> Float = { Float.NaN },
    active: Boolean = true,
    scrollBehavior: ScrollBehavior? = null,

    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
    onBackgroundChanged: (Brush?) -> Unit = {},
) {
    val scheme = MiuixTheme.colorScheme
    val history by MusicLibrary.history.collectAsState()
    val playlists by MusicLibrary.playlists.collectAsState()
    val favorites by MusicLibrary.favorites.collectAsState()
    val localLibrarySongs by LocalLibrary.songs.collectAsState()
    val cloudLibrarySongs = WebDavApi.cachedSongs()
    val followedArtists by MusicLibrary.followedArtists.collectAsState()
    val settings by MusicLibrary.settings.collectAsState()
    var showCustomize by remember { mutableStateOf(false) }
    val homeModules = settings.homeModuleOrder.filterNot { it in settings.hiddenHomeModules }
    val plugins by MusicFreePluginStore.plugins.collectAsState()
    val enabledSourceKey = remember(plugins) {
        plugins.filter { it.enabled }.sortedBy { it.order }
            .joinToString("|") { "${it.id}:${it.updatedAt}" }
    }
    val currentSourceKey by rememberUpdatedState(enabledSourceKey)
    var completedSourceKey by remember { mutableStateOf(RecommendStore.sourceKey) }
    var recommendationRequest by remember { mutableIntStateOf(0) }
    var recommendationLoading by remember(enabledSourceKey) {
        mutableStateOf(enabledSourceKey.isNotBlank() &&
            (RecommendStore.sourceKey != enabledSourceKey || RecommendStore.ids.value.isNullOrEmpty()))
    }

    val localPool = remember(history, playlists, favorites) {
        (history + favorites + playlists.flatMap { it.songs })
            .distinctBy { it.id }

            .filterNot { it.isRadio }
    }
    var expandedPool by remember(enabledSourceKey) {
        mutableStateOf(if (RecommendStore.sourceKey == enabledSourceKey) RecommendStore.expandedSongs else emptyList())
    }
    val coverRevision = CoverOverrideStore.revision.intValue
    val recommendPool = remember(localPool, expandedPool, coverRevision) {
        coveredRecommendations(localPool + expandedPool)
    }
    val poolById = remember(recommendPool) { recommendPool.associateBy { it.id } }

    val preferenceEnabled = settings.playlistPreferenceEnabled
    val preferences = settings.playlistPreferences

    fun publishRecommendations(seeds: List<Song>, expanded: List<Song>, sourceKey: String) {
        expandedPool = expanded
        RecommendStore.expandedSongs = expanded
        RecommendStore.sourceKey = sourceKey
        RecommendStore.ids.value = coveredRecommendations(seeds + expanded).shuffled().take(10).map { it.id }
        completedSourceKey = sourceKey
    }

    LaunchedEffect(localPool, followedArtists, preferenceEnabled, preferences, enabledSourceKey) {
        if (enabledSourceKey.isBlank()) {
            recommendationRequest++
            expandedPool = emptyList()
            RecommendStore.expandedSongs = emptyList()
            RecommendStore.sourceKey = enabledSourceKey
            completedSourceKey = enabledSourceKey
            recommendationLoading = false
            return@LaunchedEffect
        }
        if (completedSourceKey == enabledSourceKey && !RecommendStore.ids.value.isNullOrEmpty()) {
            recommendationLoading = false
            return@LaunchedEffect
        }
        val request = ++recommendationRequest
        recommendationLoading = true
        try {
            val expanded = SongRecommender.recommend(
                seeds = localPool, followed = followedArtists, preferences = preferences,
                preferenceEnabled = preferenceEnabled,
            )
            if (recommendationRequest == request && currentSourceKey == enabledSourceKey) {
                publishRecommendations(localPool, expanded, enabledSourceKey)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (recommendationRequest == request && currentSourceKey == enabledSourceKey) {
                publishRecommendations(localPool, emptyList(), enabledSourceKey)
            }
        } finally {
            if (recommendationRequest == request && currentSourceKey == enabledSourceKey) recommendationLoading = false
        }
    }

    val recommendedIds by RecommendStore.ids.collectAsState()
    val recommendSongs: List<Song> = remember(recommendedIds, poolById) {
        recommendedIds?.mapNotNull { poolById[it] }.orEmpty().ifEmpty { recommendPool.take(10) }
    }
    val recommendSection = when {
        recommendSongs.isNotEmpty() -> RecommendSectionState.Ready
        enabledSourceKey.isNotBlank() && (recommendationLoading || completedSourceKey != enabledSourceKey) -> RecommendSectionState.Loading
        else -> RecommendSectionState.Empty
    }

    val refreshScope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()
    var refreshing by remember { mutableStateOf(false) }

    // Pager may retain an older interval/key callback while its count is updated.
    // Read the same current snapshot from count, keys and content, including while
    // AnimatedContent keeps the outgoing Ready section alive during a refresh.
    val recommendPages by rememberUpdatedState(remember(recommendSongs) { RecommendationPages(recommendSongs) })
    val recommendPagerState = rememberPagerState(pageCount = { recommendPages.size })
    val recommendationMotion = remember { ValueAnimator.areAnimatorsEnabled() }
    val recommendCovers = remember(recommendSongs, coverRevision) {
        recommendSongs.associate { song ->
            song.trackKey to StreamApi.coverUrl(song, CoverSize.MEDIUM.request).ifBlank { null }
        }
    }
    val recommendColors = remember { mutableStateMapOf<String, Color?>() }
    val recommendFallback = artworkCardFallback(scheme.primary)

    var boardPool by remember { mutableStateOf<List<StreamApi.TrendItem>>(emptyList()) }
    var recommendBoards by remember { mutableStateOf<List<StreamApi.TrendItem>>(emptyList()) }

    val primarySourceId = remember(plugins) {
        plugins.filter { it.enabled }.minByOrNull { it.order }?.id.orEmpty()
    }
    var rankingPreview by remember { mutableStateOf<List<StreamApi.TrendItem>>(emptyList()) }
    LaunchedEffect(primarySourceId, active, settings.hiddenHomeModules) {
        if (!active || HomeModule.RANKINGS in settings.hiddenHomeModules) return@LaunchedEffect
        rankingPreview = runCatching { StreamApi.rankingBoards(4) }.getOrDefault(emptyList())
    }
    val preferenceKey = if (settings.playlistPreferenceEnabled) settings.playlistPreferences.joinToString("\n") else ""
    LaunchedEffect(primarySourceId, preferenceKey) {
        boardPool = emptyList()
        recommendBoards = emptyList()
        if (primarySourceId.isBlank()) return@LaunchedEffect
        val cached = runCatching { StreamApi.recommendBoards() }.getOrDefault(emptyList())
        if (cached.isNotEmpty()) {
            boardPool = cached
            recommendBoards = cached.take(BoardCardCount)
        }
    }

    fun refreshRecommend() {
        if (refreshing) return

        val seeds = localPool
        val followed = followedArtists
        val preferenceOn = preferenceEnabled
        val prefs = preferences
        val boards = boardPool
        val sourceKey = enabledSourceKey
        val request = ++recommendationRequest
        refreshing = true
        recommendationLoading = enabledSourceKey.isNotBlank()
        refreshScope.launch {
            try {
                val expanded = SongRecommender.recommend(
                    seeds = seeds, followed = followed, preferences = prefs, preferenceEnabled = preferenceOn,
                )
                if (currentSourceKey != sourceKey || recommendationRequest != request) return@launch
                publishRecommendations(seeds, expanded, sourceKey)
                recommendationLoading = false
                if (boards.isEmpty()) {
                    val fresh = runCatching { StreamApi.refreshBoards() }.getOrDefault(emptyList())
                    if (currentSourceKey == sourceKey && fresh.isNotEmpty()) {
                        boardPool = fresh
                        recommendBoards = fresh.take(BoardCardCount)
                    }
                } else {
                    recommendBoards = boards.shuffled().take(BoardCardCount)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (currentSourceKey == sourceKey && recommendationRequest == request) {
                    publishRecommendations(seeds, expandedPool, sourceKey)
                }
            } finally {
                if (currentSourceKey == sourceKey && recommendationRequest == request) recommendationLoading = false
                refreshing = false
            }
        }
    }

    LaunchedEffect(recommendPool) {
        val previous = RecommendStore.ids.value
        if (recommendPool.isEmpty()) {
            if (!previous.isNullOrEmpty()) RecommendStore.ids.value = emptyList()
            return@LaunchedEffect
        }
        val available = recommendPool.map { it.id }.toSet()
        val retained = previous.orEmpty().filter { it in available }
        if (previous != null && retained.size == previous.size && retained.isNotEmpty()) return@LaunchedEffect
        val extra = recommendPool.filterNot { it.id in retained }.shuffled().take((10 - retained.size).coerceAtLeast(0))
        RecommendStore.ids.value = retained + extra.map { it.id }
    }

    LaunchedEffect(recommendCovers, active) {
        if (!active) return@LaunchedEffect
        val urls = recommendCovers.values.filterNotNull().distinct()
        val currentCover = recommendSongs.getOrNull(recommendPagerState.currentPage)
            ?.let { recommendCovers[it.trackKey] }
        val prioritized = listOfNotNull(currentCover) + urls.filterNot { it == currentCover }
        prioritized.forEach { url ->
            if (url in recommendColors) return@forEach
            try {
                val bitmap = CoverLoader.pin(url, CoverSize.MEDIUM.decode) ?: return@forEach
                val color = ArtworkColorCache.sample(url, bitmap, excludeNearWhite = true).palette
                    ?.dominant?.let(::artworkCardSurface)
                // Null also marks a fully pale cover as processed; its card uses
                // the themed fallback instead of retrying or becoming white.
                recommendColors[url] = color
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A failed artwork request keeps the themed fallback color.
            }
        }
    }

    val columns = songColumns()
    val fraction = contentFraction(columns)

    val titlePad = 26.dp
    val cardPad = RecommendedPlaylistCardPadding
    val cardShape = rememberSquircleShape(20.dp)
    val cardColors = cardGlassColors()
    val pageScrollState = rememberLazyStaggeredGridState()

    val recommendBackground = remember(recommendSongs, recommendCovers, recommendFallback, scheme) {
        derivedStateOf {
            if (recommendSongs.isEmpty()) return@derivedStateOf null
            val position = (recommendPagerState.currentPage + recommendPagerState.currentPageOffsetFraction)
                .coerceIn(0f, recommendSongs.lastIndex.toFloat())
            val from = floor(position).toInt()
            val to = (from + 1).coerceAtMost(recommendSongs.lastIndex)
            fun colorAt(index: Int): Color = recommendCovers[recommendSongs[index].trackKey]
                ?.let { recommendColors[it] } ?: recommendFallback
            val color = lerp(colorAt(from), colorAt(to), position - from)
            val strength = if (scheme.surface.luminance() > 0.5f) 0.48f else 0.34f
            Brush.verticalGradient(
                0f to lerp(scheme.surface, color, strength),
                0.6f to lerp(scheme.surface, color, strength * 0.78f),
                1f to lerp(scheme.surface, color, strength * 0.35f),
            )
        }
    }
    val backgroundChanged by rememberUpdatedState(onBackgroundChanged)
    LaunchedEffect(recommendBackground) {
        snapshotFlow { recommendBackground.value }.collect { backgroundChanged(it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                recommendBackground.value?.let { drawRect(it) }
            }

            .then(scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier),
    ) {
        var viewportTopInRoot by remember { mutableFloatStateOf(Float.NaN) }
        BoxWithConstraints(modifier = Modifier.fillMaxSize().onGloballyPositioned {
            viewportTopInRoot = it.positionInRoot().y
        }) {
        val density = LocalDensity.current
        val fullHeightPx = with(density) { maxHeight.toPx() }
        val playerTop = playerTopInRoot()
        val measuredBottomInset = if (playerTop.isFinite() && viewportTopInRoot.isFinite()) {
            with(density) {
                (fullHeightPx - (playerTop - viewportTopInRoot)).coerceIn(0f, fullHeightPx).toDp()
            }
        } else 0.dp
        val playerReserve = maxOf(bottomInset, measuredBottomInset)
        var recommendHeadingHeight by remember(density) { mutableStateOf(44.dp) }
        var expandedTopInset by remember(maxWidth, maxHeight, density) { mutableStateOf(topInset) }
        LaunchedEffect(topInset) {
            // Keep the card stable while the large page title collapses during scrolling.
            expandedTopInset = maxOf(expandedTopInset, topInset)
        }
        val recommendMaxHeight = (maxHeight - maxOf(topInset, expandedTopInset) - 4.dp -
            recommendHeadingHeight - 20.dp - playerReserve - 8.dp).coerceAtLeast(0.dp)

        val pinContent = LocalConfiguration.current.let {
            it.screenWidthDp > it.screenHeightDp
        } && !refreshing && (
            pageScrollState.firstVisibleItemIndex > 0 || pageScrollState.firstVisibleItemScrollOffset > 0
            )

        PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = { refreshRecommend() },
            pullToRefreshState = pullState,

            contentPadding = PaddingValues(top = topInset),
            refreshTexts = listOf("下拉刷新推荐", "松开刷新推荐", "正在为你重新推荐", "推荐已更新"),
            refreshTextStyle = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            ),
        ) {
            val landscape = maxWidth > maxHeight
            val boardColumns = recommendedPlaylistColumns(
                maxWidth, landscape, contentStartInset, contentEndInset,
            )
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(boardColumns),
                state = pageScrollState,
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (pinContent) Modifier.cancelRefreshPush(fullHeightPx) else Modifier)
                    .overScrollVertical(onOffsetChanged = { offset -> scrollBehavior?.state?.overscrollOffset = offset }),
                contentPadding = PaddingValues(
                    start = contentStartInset,
                    end = contentEndInset,
                    top = topInset + 4.dp,
                    bottom = playerReserve + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(-cardPad),
                verticalItemSpacing = 0.dp,
            ) {
                homeModules.forEach { module ->
                    if (module == HomeModule.RECOMMENDATIONS) {
                        item(key = "recommend", span = StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.fillMaxWidth()) {
                        SectionHeading(
                            text = "猜你想听",
                            startPadding = titlePad,
                            endPadding = titlePad,
                            modifier = Modifier.onSizeChanged {
                                recommendHeadingHeight = with(density) { it.height.toDp() }
                            },
                        )

                        AnimatedContent(
                            targetState = recommendSection,
                            transitionSpec = {
                                (
                                    fadeIn(animationSpec = tween(260)) + slideInVertically(
                                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    ) { h -> h / 10 }
                                    ).togetherWith(
                                    fadeOut(animationSpec = tween(170)),
                                ).using(
                                    SizeTransform(clip = false) { _, _ ->
                                        tween(300, easing = FastOutSlowInEasing)
                                    },
                                )
                            },
                            label = "recommendSection",
                        ) { section ->
                            if (section == RecommendSectionState.Empty) {
                                Card(
                                    cornerRadius = 20.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = cardPad, end = cardPad)
                                        .cardGlass(cardShape),

                                    insideMargin = PaddingValues(0.dp),
                                    colors = cardColors,
                                ) {
                                    CardInfoSection(
                                        icon = MiuixIcons.Symbol.Album1.toImageVector(),
                                        title = "还没有推荐歌曲",
                                        subtitle = if (enabledSourceKey.isBlank()) "添加音源，或播放、收藏一些歌曲后再来看看"
                                            else "暂时没有符合条件的歌曲，可以先播放、收藏歌曲或关注艺人",

                                        actions = listOf(
                                            CardInfoAction("添加 MusicFree 音源", onClick = onOpenSourceSettings),
                                            CardInfoAction("搜索歌曲", onClick = onOpenSearch),
                                            CardInfoAction("扫描本地歌曲", onClick = onOpenLocalLibrary),
                                            CardInfoAction("配置 WebDAV 服务器", onClick = onOpenCloudServers),
                                            CardInfoAction("个性化应用设置", onClick = onOpenSettings),
                                        ),
                                    )
                                }
                            } else {
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val naturalCardWidth = minOf(380.dp, maxWidth * 0.84f)
                                    val naturalCoverSize = (naturalCardWidth - 28.dp).coerceAtLeast(1.dp)
                                    val textHeight = with(density) {
                                        (16.sp.toPx() + 26.sp.toPx() * 2f + 16.sp.toPx()).toDp()
                                    }
                                    val compact = recommendMaxHeight < naturalCoverSize + textHeight + 108.dp
                                    // Preserve square artwork. If a short window needs a smaller
                                    // card, reduce both dimensions together instead of cropping its height.
                                    val cardChrome = 28.dp + textHeight + 44.dp +
                                        (if (compact) 24.dp else 36.dp)
                                    val cardWidth = minOf(naturalCardWidth,
                                        (recommendMaxHeight - cardChrome + 28.dp).coerceAtLeast(minOf(220.dp, naturalCardWidth)),
                                    )
                                    val sidePadding = (maxWidth - cardWidth) / 2
                                    if (section == RecommendSectionState.Loading) {
                                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            RecommendCardSkeleton(compact, active,
                                                Modifier.width(cardWidth))
                                        }
                                    } else {
                                    HorizontalPager(
                                        state = recommendPagerState,
                                        pageSize = PageSize.Fixed(cardWidth),
                                        pageSpacing = RecommendCardGap,
                                        contentPadding = PaddingValues(horizontal = sidePadding, vertical = 10.dp),
                                        beyondViewportPageCount = 1,
                                        key = { recommendPages.keyAt(it) },
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                                    ) { index ->
                                        val song = recommendPages.songAt(index) ?: return@HorizontalPager
                                        val coverUrl = recommendCovers[song.trackKey]
                                        val depthOrder by remember(recommendPagerState, index) {
                                            derivedStateOf {
                                                -abs((recommendPagerState.currentPage - index) +
                                                    recommendPagerState.currentPageOffsetFraction).roundToInt().toFloat()
                                            }
                                        }
                                        fun performCardAction(action: () -> Unit) {
                                            if (recommendPagerState.isScrollInProgress) return
                                            val offset = (recommendPagerState.currentPage - index) +
                                                recommendPagerState.currentPageOffsetFraction
                                            if (abs(offset) * RecommendCardAngle >= 90f) return
                                            if (recommendPagerState.settledPage == index) {
                                                action()
                                            } else {
                                                refreshScope.launch { recommendPagerState.animateScrollToPage(index) }
                                            }
                                        }
                                        val albumDestination = remember(song, coverUrl, localLibrarySongs, cloudLibrarySongs,
                                            history, favorites, playlists) { recommendationAlbumDestination(song, coverUrl.orEmpty()) }
                                        RecommendCard(
                                            song = song,
                                            albumDestination = albumDestination,
                                            coverUrl = coverUrl,
                                            background = coverUrl?.let { recommendColors[it] } ?: recommendFallback,
                                            active = active,
                                            motionEnabled = recommendationMotion,
                                            pageOffset = {
                                                (recommendPagerState.currentPage - index) +
                                                    recommendPagerState.currentPageOffsetFraction
                                            },
                                            compact = compact,
                                            onMore = { performCardAction { onMore(song) } },
                                            onPlay = { performCardAction {
                                                val pages = recommendPages
                                                if (pages.songAt(index) != null) onPlaySongs(pages.songs, index)
                                            } },
                                            modifier = Modifier.zIndex(depthOrder),
                                            onClick = { album -> performCardAction {
                                                onOpenAlbum(album)
                                            } },
                                        )
                                    }
                                    }
                                }
                            }
                        }
                        }
                        }

                        if (settings.radioModeEnabled) item(key = "radio", span = StaggeredGridItemSpan.FullLine) {
                        Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(SectionSpacing))

                        SectionHeading(
                            text = "电台模式",
                            startPadding = titlePad,
                            endPadding = titlePad,
                        )

                        RadioModeCard(
                            onOpen = onOpenRadio,
                            startPadding = cardPad,
                            endPadding = cardPad,
                        )
                        }
                        }

                    } else {
                        item(key = "${module.key}-heading", span = StaggeredGridItemSpan.FullLine) {
                            Column(Modifier.fillMaxWidth()) {
                                Spacer(Modifier.height(10.dp))
                                SectionArrowHeading(module.title,
                                    onClick = if (module == HomeModule.PLAYLISTS) onOpenRecommendedPlaylists else onOpenRankings,
                                    startPadding = titlePad, endPadding = cardPad)
                            }
                        }
                        when (module) {
                            HomeModule.RECOMMENDATIONS -> Unit
                            HomeModule.PLAYLISTS -> recommendedPlaylistCards(
                                recommendBoards, landscape, active, onOpenPlaylist,
                            )
                            HomeModule.RANKINGS -> staggeredItemsIndexed(rankingPreview, key = { _, item -> "ranking:${item.id}" }) { _, item ->
                                Box(Modifier.animateItem().padding(start = cardPad, end = cardPad, bottom = cardPad)) {
                                    RankingCard(item = item, active = active, onClick = { onOpenPlaylist(item) })
                                }
                            }
                        }
                    }
                }
                item(key = "customize", span = StaggeredGridItemSpan.FullLine) {
                    TextButton("自定义", onClick = { showCustomize = true },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = cardPad, vertical = 12.dp))
                }

            }
        }
        }
    }
    HomeCustomizeSheet(showCustomize, settings.homeModuleOrder, settings.hiddenHomeModules,
        onDismiss = { showCustomize = false }, onSave = { order, hidden ->
            MusicLibrary.setHomeLayout(order, hidden)
            showCustomize = false
        })
}

private fun Modifier.cancelRefreshPush(fullHeightPx: Float): Modifier = layout { measurable, constraints ->
    val available = constraints.maxHeight
    if (available == Constraints.Infinity) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }
    val shift = (fullHeightPx - available).coerceAtLeast(0f)
    val placeable = measurable.measure(
        constraints.copy(minHeight = 0, maxHeight = fullHeightPx.roundToInt()),
    )
    layout(placeable.width, placeable.height) {
        placeable.placeRelative(0, -shift.roundToInt())
    }
}

@Composable
private fun RadioModeCard(
    onOpen: () -> Unit,
    startPadding: Dp = 20.dp,
    endPadding: Dp = 20.dp,
) {
    val shape = rememberSquircleShape(20.dp)

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bounce = rememberChipBounce(interactionSource)
    val highlightAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.12f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f),
        label = "radioCardHighlight",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startPadding, end = endPadding)
            .chipBounce(bounce)
            .clip(shape)
            .background(Color(0xFF1F222B))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpen,
            ),
    ) {
        Image(
            painter = painterResource(R.drawable.radio_mode_card_bg),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = highlightAlpha)),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Spacer(Modifier.height(42.dp))
            Image(
                painter = painterResource(R.drawable.ic_listen_moe_wordmark),
                contentDescription = "LISTEN.moe",
                modifier = Modifier.height(26.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "不知道听什么？点击收听 LISTEN.moe 吧",
                color = Color(0xFFF6EADA).copy(alpha = 0.8f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
internal fun SearchResults(
    category: Int,
    songs: List<Song>,
    artists: List<SearchArtist>,
    albums: List<SearchAlbum>,
    playlists: List<SearchPlaylist>,
    loading: Boolean,
    listStates: List<androidx.compose.foundation.lazy.LazyListState>,
    topPadding: Dp,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenArtist: (String, String) -> Unit,
    onOpenAlbum: (String, String, String, String) -> Unit,
    onOpenPlaylist: (SearchPlaylist) -> Unit,
    onAddPlaylist: (SearchPlaylist) -> Unit,
    addingPlaylistIds: Set<String>,
    onLoadMoreSongs: () -> Unit,
    loadingMoreSongs: Boolean,
    onLoadMorePlaylists: () -> Unit,
    loadingMorePlaylists: Boolean,
    sourceMissing: Boolean = false,
    searchPluginId: String = "",
) {
    val contentPadding = PaddingValues(
        top = topPadding,
        bottom = secondaryBottomInset() + SearchSourceFabReserve,
    )
    val songState = listStates.getOrNull(0) ?: rememberLazyListState()
    val artistState = listStates.getOrNull(1) ?: rememberLazyListState()
    val albumState = listStates.getOrNull(2) ?: rememberLazyListState()
    val playlistState = listStates.getOrNull(3) ?: rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        when (category) {
            0 -> SongResultList(
                songs = songs,
                loading = loading,
                listState = songState,
                contentPadding = contentPadding,
                onPlaySongs = onPlaySongs,
                onMore = onMore,
                onLoadMore = onLoadMoreSongs,
                loadingMore = loadingMoreSongs,
                emptyText = if (sourceMissing) "请先选择音源" else "没有找到相关歌曲",
            )

            1 -> if (artists.isEmpty() && !loading) {
                EmptyHint(
                    text = if (sourceMissing) "请先选择音源" else "没有找到相关歌手",
                    centered = true,
                    icon = MiuixIcons.Symbol.ContactsCircle.toImageVector(),
                )
            } else {
                LazyColumn(
                    state = artistState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                ) {
                    items(artists, key = { it.id }) { a ->
                        ArtistResultRow(
                            artist = a,
                            pluginId = searchPluginId,
                            onClick = { onOpenArtist(a.name, a.id) },
                        )
                    }
                }
            }

            2 -> if (albums.isEmpty() && !loading) {
                EmptyHint(
                    text = if (sourceMissing) "请先选择音源" else "没有找到相关专辑",
                    centered = true,
                    icon = MiuixIcons.Symbol.Album2.toImageVector(),
                )
            } else {
                LazyColumn(
                    state = albumState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                ) {
                    items(albums, key = { it.id }) { al ->
                        AlbumResultRow(album = al, onClick = { onOpenAlbum(al.name, al.artist, al.id, al.mid) })
                    }
                }
            }

            3 -> if (playlists.isEmpty() && !loading) {
                EmptyHint(
                    text = if (sourceMissing) "请先选择音源" else "没有找到相关歌单",
                    centered = true,
                    icon = MiuixIcons.Symbol.Item.toImageVector(),
                )
            } else {
                LazyColumn(
                    state = playlistState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding,
                ) {
                    items(playlists, key = { it.id }) { p ->
                        PlaylistResultRow(
                            playlist = p,
                            adding = p.id in addingPlaylistIds,
                            onClick = { onOpenPlaylist(p) },
                            onAdd = { onAddPlaylist(p) },
                        )
                    }
                    if (loadingMorePlaylists) {
                        item(key = "loadingMorePlaylists") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                RefreshIndicator(text = "正在加载", size = 20.dp, strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SongResultList(
    songs: List<Song>,
    loading: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    contentPadding: PaddingValues,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onLoadMore: () -> Unit,
    loadingMore: Boolean,
    emptyText: String = "没有找到相关歌曲",
) {
    val columns = songColumns()
    if (songs.isEmpty() && !loading) {
        EmptyHint(
            text = emptyText,
            centered = true,
            icon = MiuixIcons.Symbol.Music2.toImageVector(),
        )
    } else {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            itemsIndexed(songs.chunked(columns), key = { _, group -> group.first().id }) { groupIndex, group ->
                SongPairRow(
                    pair = group,
                    startIndex = groupIndex * columns,
                    columns = columns,

                    cellHorizontalPadding = 0.dp,
                ) { index, song ->
                    TrackRow(
                        song = song,
                        onClick = { onPlaySongs(songs, index) },
                        onMore = { onMore(song) },
                        forceSourceTag = true,
                        contentPadding = if (columns == 2) {
                            PaddingValues(vertical = 8.dp)
                        } else {
                            PaddingValues(start = 16.dp, top = 8.dp, end = 0.dp, bottom = 8.dp)
                        },
                    )
                }
            }
            if (loadingMore) {
                item(key = "loadingMore") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RefreshIndicator(text = "正在加载", size = 20.dp, strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ArtistResultRow(
    artist: SearchArtist,
    pluginId: String,
    onClick: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val followedArtists by MusicLibrary.followedArtists.collectAsState()
    val isFollowed = followedArtists.any { it.name == artist.name && it.pluginId == pluginId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackRowPressFeedback(
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
            )
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetCover(
            url = StreamApi.sizedCover(artist.avatar, CoverSize.SMALL.request).ifBlank { null },
            modifier = Modifier.size(48.dp),
            corner = 100.dp,
            maxSize = CoverSize.SMALL.decode,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = artist.name,
                color = scheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (artist.songCount > 0) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${artist.songCount} 首歌曲",
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        ArtistFollowAction(
            isFollowed = isFollowed,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                MusicLibrary.toggleFollowedArtist(
                    FollowedArtist(
                        name = artist.name,
                        id = artist.id,
                        pluginId = pluginId,
                        avatar = artist.avatar,
                    ),
                )
            },
        )
    }
}

@Composable
internal fun AlbumResultRow(album: SearchAlbum, onClick: () -> Unit) {
    val scheme = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackRowPressFeedback(
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
            )
            .padding(start = 16.dp, end = 0.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetCover(
            url = StreamApi.sizedCover(album.cover, CoverSize.SMALL.request).ifBlank { null },
            modifier = Modifier.size(48.dp),
            corner = 12.dp,
            maxSize = CoverSize.SMALL.decode,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album.name,
                color = scheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(album.artist.ifBlank { "未知艺人" })
                    if (album.size > 0) append(" · ${album.size} 首歌曲")
                },
                color = scheme.onSurfaceVariantSummary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PlaylistResultRow(
    playlist: SearchPlaylist,
    adding: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    var fallbackCover by remember(playlist.id) { mutableStateOf("") }
    LaunchedEffect(playlist.id, playlist.cover) {
        fallbackCover = if (playlist.cover.isBlank()) {
            StreamApi.playlistFirstCover(playlist.id)
        } else {
            ""
        }
    }
    val cover = remember(playlist.cover, fallbackCover) {
        StreamApi.sizedCover(
            playlist.cover.ifBlank { fallbackCover },
            CoverSize.SMALL.request,
        ).ifBlank { null }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .trackRowPressFeedback(
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick,
            )

            .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NetCover(
            url = cover,
            modifier = Modifier.size(48.dp),
            corner = 12.dp,
            maxSize = CoverSize.SMALL.decode,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                color = scheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = buildString {
                    append(playlist.creator.ifBlank { "网易云音乐" })
                    if (playlist.trackCount > 0) append(" · ${playlist.trackCount} 首")
                },
                color = scheme.onSurfaceVariantSummary,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !adding,
                    onClick = onAdd,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                contentDescription = "添加到歌单",
                modifier = Modifier.size(24.dp).graphicsLayer { alpha = if (adding) 0.35f else 1f },
                colorFilter = ColorFilter.tint(scheme.onSurface),
            )
        }
    }
}

@Composable
private fun RecommendCardSkeleton(compact: Boolean, active: Boolean, modifier: Modifier = Modifier) {
    val alpha = rememberSkeletonAlpha(active)
    val shape = rememberSquircleShape(28.dp)
    val background = artworkCardFallback(MiuixTheme.colorScheme.primary)
    Card(
        modifier = modifier.border(1.dp, RecommendCardOutline, shape)
            .semantics { contentDescription = "正在加载推荐歌曲" },
        cornerRadius = 28.dp, insideMargin = PaddingValues(14.dp),
        colors = CardDefaults.defaultColors(color = background),
    ) {
        Column(Modifier.fillMaxWidth()) {
            SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(1f), alpha, corner = 18.dp)
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.46f).height(16.dp), alpha)
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            Column(Modifier.fillMaxWidth().height(52.dp), verticalArrangement = Arrangement.SpaceBetween) {
                SkeletonBlock(Modifier.fillMaxWidth(0.88f).height(22.dp), alpha)
                SkeletonBlock(Modifier.fillMaxWidth(0.64f).height(22.dp), alpha)
            }
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.58f).height(16.dp), alpha)
            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBlock(Modifier.weight(1f).height(44.dp), alpha, corner = 22.dp)
                SkeletonBlock(Modifier.size(44.dp), alpha, corner = 22.dp)
            }
        }
    }
}

@Composable
private fun RecommendCard(
    song: Song,
    albumDestination: MusicContainerDestination.Album,
    coverUrl: String?,
    background: Color,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    motionEnabled: Boolean,
    compact: Boolean,
    pageOffset: () -> Float,
    onMore: () -> Unit,
    onPlay: () -> Unit,
    onClick: (MusicContainerDestination.Album) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bounce = rememberChipBounce(interactionSource)
    val cardShape = rememberSquircleShape(28.dp)
    val foreground = if (background.luminance() > 0.179f) Color.Black else Color.White
    val secondary = foreground.copy(alpha = 0.66f)
    val highlightAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.08f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f),
        label = "recommendCardHighlight",
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val offset = pageOffset()
                if (motionEnabled) {
                    val step = RecommendCardAngle * PI.toFloat() / 180f
                    val angle = -offset * step
                    val gap = RecommendCardGap.toPx()
                    // Place each flat card tangent to the same cylinder, with a gap between its edges.
                    val radius = (size.width * cos(step / 2f) + gap) / (2f * sin(step / 2f))
                    val camera = radius * 3f
                    val depth = radius * (1f - cos(angle))
                    val perspective = camera / (camera + depth)
                    val scale = perspective * bounce.scale.value
                    scaleX = scale
                    scaleY = scale
                    rotationY = -offset * RecommendCardAngle
                    // Cancel the pager's flat translation, then project the cylinder's circular path.
                    translationX = radius * sin(angle) * perspective + offset * (size.width + gap)
                    cameraDistance = camera + depth
                    alpha = if (abs(offset) * RecommendCardAngle < 90f) 1f else 0f
                } else {
                    scaleX = bounce.scale.value
                    scaleY = scaleX
                    rotationY = 0f
                    translationX = 0f
                    cameraDistance = size.width * 8f
                    alpha = 1f
                }
                translationY = 0f
                shadowElevation = 0f
                shape = cardShape
                clip = false
            }
            .musicContainerSource(
                destination = albumDestination,
                sourceKey = "recommend:${song.source}:${song.id}",
                cornerRadius = 28.dp,
                containerColor = background,
                shape = cardShape,
                previewCover = coverUrl,
            )
            .border(1.dp, RecommendCardOutline, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(albumDestination) },
            ),
        cornerRadius = 28.dp,
        insideMargin = PaddingValues(14.dp),
        colors = CardDefaults.defaultColors(
            color = lerp(background, foreground, highlightAlpha),
            contentColor = foreground,
        ),
    ) {
        Column(Modifier.fillMaxWidth()) {
            NetCover(
                url = coverUrl,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                corner = 18.dp,
                maxSize = CoverSize.MEDIUM.decode,
                pinned = true,
                active = active,
            )
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            Text(
                text = song.artistText,
                color = secondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            Text(
                text = song.name,
                color = foreground,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            Text(
                text = song.album,
                color = secondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (compact) 8.dp else 12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Card(
                    modifier = Modifier.weight(1f).height(44.dp),
                    cornerRadius = 22.dp,
                    insideMargin = PaddingValues(0.dp),
                    colors = CardDefaults.defaultColors(
                        color = Color.White.copy(alpha = 0.94f),
                        contentColor = Color(0xFF181819),
                    ),
                    onClick = onPlay,
                ) {
                    Row(
                        Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Symbol.Play.toImageVector(),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF181819),
                        )
                        Text(
                            text = if (song.durationMs > 0) "播放 · ${formatTime(song.durationMs)}" else "播放",
                            color = Color(0xFF181819),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onMore,
                    modifier = Modifier.size(44.dp)
                        .border(1.dp, foreground.copy(alpha = 0.14f), CircleShape),
                    minWidth = 44.dp,
                    minHeight = 44.dp,
                    backgroundColor = foreground.copy(alpha = 0.06f),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.More.toImageVector(),
                        contentDescription = "${song.name}更多操作",
                        modifier = Modifier.size(18.dp),
                        tint = foreground,
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlaylistCard(
    item: StreamApi.TrendItem,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    titleSize: TextUnit = 20.sp,
    titleWeight: FontWeight = FontWeight.Bold,
    titleLines: Int = 1,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val advancedMaterial = LocalAdvancedMaterialEnabled.current

    val bounce = rememberChipBounce(interactionSource)

    val coverUrl = remember(item.cover) {
        StreamApi.sizedCover(item.cover, CoverSize.MEDIUM.request).ifBlank { null }
    }
    val highlightAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.12f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 600f),
        label = "playlistCardHighlight",
    )
    Box(
        modifier = modifier
            .chipBounce(bounce)
            .musicContainerSource(
                MusicContainerDestination.OnlinePlaylist(item.id, item.name, item.cover),
                sourceKey = "home-playlist:${item.id}", cornerRadius = 20.dp,
                previewCover = coverUrl,
            )
            .squircleClip(20.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        NetCover(
            url = coverUrl,
            modifier = Modifier.fillMaxSize(),
            corner = 0.dp,
            maxSize = CoverSize.MEDIUM.decode,
            pinned = true,
            placeholder = false,
            active = active,
        )
        if (advancedMaterial) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(38.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.58f to Color.Transparent,
                                    0.74f to Color.Black,
                                    1.0f to Color.Black,
                                )
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                NetCover(
                    url = coverUrl,
                    modifier = Modifier.fillMaxSize(),
                    corner = 0.dp,
                    maxSize = CoverSize.MEDIUM.decode,
                    pinned = true,
                    placeholder = false,
                    active = active,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = if (advancedMaterial) 0.40f else 0.62f),
                        )
                    )
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = highlightAlpha)),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        ) {
            Text(
                text = item.name,
                color = Color.White,
                fontSize = titleSize,
                fontWeight = titleWeight,
                maxLines = titleLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchHistorySection(
    history: List<String>,
    topPadding: Dp,
    onPick: (String) -> Unit,
    onClear: () -> Unit,
    clearing: Boolean = false,
    onClearFinished: () -> Unit = {},
) {
    val headerAlpha = remember { Animatable(1f) }
    val clearAlpha = remember { Animatable(1f) }
    var present by remember { mutableStateOf(history.isNotEmpty() || clearing) }
    LaunchedEffect(history.isEmpty(), clearing) {
        when {
            history.isNotEmpty() -> {
                present = true
                headerAlpha.snapTo(1f)
                if (!clearing) clearAlpha.snapTo(1f)
            }

            clearing -> present = true

            clearAlpha.value <= 0f -> present = false

            else -> {
                headerAlpha.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                present = false
                headerAlpha.snapTo(1f)
            }
        }
    }
    if (!present) return

    val scheme = MiuixTheme.colorScheme

    val chipBg = scheme.surfaceContainerHigh

    val headerColor = scheme.onSurface
    val hPad = 16.dp
    val headerPad = 16.dp

    var removingKeywords by remember { mutableStateOf(setOf<String>()) }
    val clearScope = rememberCoroutineScope()
    LaunchedEffect(history) {
        if (removingKeywords.isNotEmpty()) {
            removingKeywords = removingKeywords.intersect(history.toSet())
        }
    }

    LaunchedEffect(clearing) {
        if (!clearing) {
            if (history.isNotEmpty()) clearAlpha.snapTo(1f)
            return@LaunchedEffect
        }
        clearAlpha.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        onClearFinished()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())

            .graphicsLayer { alpha = clearAlpha.value }
            .padding(top = topPadding + 8.dp, bottom = 140.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = headerAlpha.value }
                .padding(horizontal = headerPad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "搜索历史",
                color = headerColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            val clearInteraction = remember { MutableInteractionSource() }
            Icon(
                imageVector = MiuixIcons.Symbol.Delete.toImageVector(),
                contentDescription = "清除搜索历史",
                tint = headerColor,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        interactionSource = clearInteraction,
                        indication = null,
                        enabled = !clearing,
                        onClick = {
                            clearScope.launch {
                                delay(120)
                                onClear()
                            }
                        },
                    ),
            )
        }
        Spacer(Modifier.height(16.dp))
        Box {
            FlowRow(
                modifier = Modifier.padding(horizontal = hPad),
                horizontalArrangement = Arrangement.Start,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                history.forEach { keyword ->
                    key(keyword) {
                        HistoryChip(
                            keyword = keyword,
                            removing = keyword in removingKeywords,
                            chipBg = chipBg,
                            onPick = { onPick(keyword) },
                            onLongClick = {
                                if (keyword !in removingKeywords) {
                                    removingKeywords = removingKeywords + keyword
                                }
                            },
                            onGone = { SearchHistoryStore.remove(keyword) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HistoryChip(
    keyword: String,
    removing: Boolean,
    chipBg: Color,
    onPick: () -> Unit,
    onLongClick: () -> Unit,
    onGone: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme

    val progress = remember { Animatable(0f) }
    LaunchedEffect(removing) {
        if (removing) {
            progress.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
            onGone()
        }
    }

    val p = progress.value
    val interactionSource = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interactionSource)

    Box {
        Row(
            modifier = Modifier.graphicsLayer { alpha = 1f - p },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .graphicsLayer {
                        val s = bounce.scale.value * (1f - p)
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(chipBg)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { if (!removing) onPick() },
                        onLongClick = { if (!removing) onLongClick() },
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = keyword,
                    color = scheme.onSurface,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))
        }
    }
}
