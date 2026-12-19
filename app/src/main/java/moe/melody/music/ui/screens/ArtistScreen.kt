package moe.melody.music.ui.screens
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.effects.rememberLoadingAlpha
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.CoverSize
import moe.melody.music.music.FollowedArtist
import moe.melody.music.music.LocalRailContentInset
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.NetCover
import moe.melody.music.music.LibraryCollections
import moe.melody.music.music.Song
import moe.melody.music.music.WallpaperBackground
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.SectionHeading
import moe.melody.music.ui.components.TopBarSlotGlassButton
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import moe.melody.music.ui.components.FavoriteHeartRed
import moe.melody.music.ui.components.GlassExpandedTopBar
import moe.melody.music.ui.components.GlassTopBarBandHost
import moe.melody.music.ui.components.TopBarIcon
import moe.melody.music.ui.components.rememberGlassTopBarBandStrength
import moe.melody.music.ui.components.SkeletonBlock
import moe.melody.music.ui.components.rememberSkeletonAlpha
import moe.melody.music.ui.components.SongPairRow
import moe.melody.music.ui.components.TrackRow
import moe.melody.music.ui.components.TrackRowTrailingAction
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.utils.globalTabRowWidth
import moe.melody.music.ui.utils.isAppDarkTheme
import moe.melody.music.ui.utils.isTabRowWidthLimited
import moe.melody.music.ui.utils.artistAlbumColumns
import moe.melody.music.ui.utils.songColumns
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Album2
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal val ArtistContentInset = MusicDetailContentInset
private val ArtistTitleInset = MusicDetailHeadingInset
private val ArtistSectionGap = 12.dp

@Composable
fun ArtistScreen(
    artistName: String,
    artistId: String = "",
    pluginId: String = "",
    librarySongs: List<Song>? = null,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenAlbum: (String, String, String) -> Unit,
    onSearch: () -> Unit,
    onOpenSongs: (String, List<Song>, Boolean) -> Unit,
    onOpenAlbums: (String, List<StreamApi.ArtistAlbum>, Boolean) -> Unit,
) {
    val fileAlbums = remember(librarySongs) { librarySongs?.let(LibraryCollections::albums).orEmpty() }
    fun albumDestination(album: StreamApi.ArtistAlbum): MusicContainerDestination.Album =
        fileAlbums.firstOrNull { it.key == album.id }?.destination(album.cover)
            ?: MusicContainerDestination.Album(album.name, artistName, album.id, pluginId, album.mid, cover = album.cover)
    val columns = songColumns()
    val haptic = LocalHapticFeedback.current
    val followedArtists by MusicLibrary.followedArtists.collectAsState()

    var songs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    var artistPic by remember { mutableStateOf("") }
    var resolvedId by remember { mutableStateOf(artistId) }
    var songTotal by remember { mutableIntStateOf(0) }
    var hasMoreSongs by remember { mutableStateOf(true) }

    var albums by remember { mutableStateOf<List<StreamApi.ArtistAlbum>>(emptyList()) }
    var albumLoading by remember { mutableStateOf(true) }
    var hasMoreAlbums by remember { mutableStateOf(true) }

    var albumTotal by remember { mutableIntStateOf(0) }
    var infoBrief by remember { mutableStateOf("") }

    val hasWiki = infoBrief.isNotBlank()
    val songListState = rememberLazyListState()
    var showInfo by remember { mutableStateOf(false) }

    LaunchedEffect(artistName, artistId, pluginId, librarySongs, fileAlbums) {
        loading = true
        albumLoading = true
        songs = emptyList()
        albums = emptyList()
        hasMoreSongs = true
        hasMoreAlbums = true
        showInfo = false
        artistPic = ""
        infoBrief = ""
        songTotal = 0
        albumTotal = 0

        if (librarySongs != null) {
            songs = librarySongs
            albums = fileAlbums.map { album ->
                StreamApi.ArtistAlbum(id = album.key, name = album.name,
                    cover = album.songs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.MEDIUM.request) }.orEmpty(),
                    year = "", size = album.songs.size, artist = album.artist)
            }
            songTotal = songs.size
            albumTotal = albums.size
            artistPic = followedArtists.firstOrNull { it.name.equals(artistName, ignoreCase = true) }?.avatar.orEmpty()
            resolvedId = artistId
            hasMoreSongs = false
            hasMoreAlbums = false
            loading = false
            albumLoading = false
            return@LaunchedEffect
        }

        val info = runCatching { StreamApi.artistInfo(artistId, artistName, pluginId) }.getOrNull()
        val id = info?.id ?: artistId
        resolvedId = id
        artistPic = info?.avatar.orEmpty()
        val hot = info?.hotSongs.orEmpty()
        songs = hot
        songTotal = info?.songCount ?: hot.size
        albumTotal = info?.albumCount ?: 0
        infoBrief = info?.brief.orEmpty()

        hasMoreSongs = info?.hasMoreSongs == true && hot.isNotEmpty()
        loading = false

        if (id.isBlank()) {
            albumLoading = false
            hasMoreAlbums = false
            return@LaunchedEffect
        }
        val (firstAlbums, albumMore) = runCatching {
            StreamApi.artistAlbums(id, 1, pluginId, artistName)
        }.getOrDefault(emptyList<StreamApi.ArtistAlbum>() to false)
        albums = firstAlbums
        hasMoreAlbums = albumMore && firstAlbums.isNotEmpty()
        albumLoading = false
    }

    val cover = remember(artistPic) { artistPic.ifBlank { null } }
    val followed = followedArtists.any { it.name == artistName && it.pluginId == pluginId }
    val visibleSongs = songs.take(6)
    MusicDetailTheme(cover) { colors, detailBackdrop ->
        DetailPage(
            title = artistName, onBack = onBack, backdrop = backdrop,
            compactTitle = true, bleedHeader = true, autoHideTitle = true, autoHideTitleInWideScreen = true,
            trackHeroTitle = true,
            overscrollEnabled = false,
            hideWallpaper = true, activeBackdrop = detailBackdrop, listState = songListState,
            background = { MusicDetailBackground(colors.surface, detailBackdrop) },
            endAction = {
                TopBarSlotGlassButton(onClick = onSearch) { TopBarIcon(MiuixIcons.Symbol.Search, "搜索艺人歌曲") }
            },
            header = {
                Column(Modifier.fillMaxWidth()) {
                    MusicHeroHeader(
                        cover = cover, title = artistName, subtitle = "",
                        summary = listOfNotNull(songTotal.takeIf { it > 0 }?.let { "$it 首歌曲" },
                            albumTotal.takeIf { it > 0 }?.let { "$it 张专辑" }).joinToString(" · "),
                        artistMode = true,
                        loading = loading,
                        onInfo = if (hasWiki) ({ showInfo = true }) else null,
                        onPlay = { if (songs.isNotEmpty()) onPlay(songs, 0) },
                        onShuffle = { if (songs.isNotEmpty()) onPlay(songs.shuffled(), 0) },
                        actionIcon = (if (followed) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Favorites).toImageVector(),
                        actionDescription = if (followed) "取消关注" else "关注艺人", selected = followed,
                        onAction = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            MusicLibrary.toggleFollowedArtist(FollowedArtist(artistName, resolvedId, pluginId, artistPic))
                        },
                    )
                    // Reserve the featured card while its request runs, so late album
                    // data does not insert a new block above the song section.
                    AnimatedVisibility(visible = albumLoading || albums.isNotEmpty(),
                        exit = fadeOut(tween(180)) + shrinkVertically(tween(260))) {
                        Crossfade(targetState = albumLoading, animationSpec = tween(300), label = "artistFeaturedAlbum") { pending ->
                            if (pending || albums.isEmpty()) ArtistFeaturedAlbumSkeleton()
                            else albums.firstOrNull()?.let { album ->
                                ArtistFeaturedAlbumCard(album, artistName, pluginId,
                                    onClick = { onOpenAlbum(album.name, album.id, album.mid) },
                                    destination = albumDestination(album))
                            }
                        }
                    }
                    ProfilePlaylistsHeading(title = if (librarySongs != null) "歌曲" else "热门歌曲", startPadding = ArtistTitleInset, endPadding = ArtistTitleInset,
                        modifier = Modifier.padding(top = ArtistSectionGap),
                        onClick = { onOpenSongs(resolvedId, songs, hasMoreSongs || loading) })
                }
            },
        ) {
            item(key = "artist-hot-songs") {
                AnimatedContent(targetState = loading, label = "artistHotSongs",
                    transitionSpec = { artistSectionTransition() }) { pending ->
                    if (pending) MusicTrackListSkeleton(columns, rows = (6 + columns - 1) / columns)
                    else ArtistSongsPreview(visibleSongs, columns,
                        onPlay = { index -> onPlay(songs, index) }, onMore = onMore)
                }
            }
            item(key = "artist-albums-heading") {
                ProfilePlaylistsHeading(title = "专辑", startPadding = ArtistTitleInset, endPadding = ArtistTitleInset,
                    modifier = Modifier.padding(top = ArtistSectionGap),
                    onClick = { onOpenAlbums(resolvedId, albums, hasMoreAlbums || albumLoading) })
            }
            item(key = "artist-albums") {
                AnimatedContent(targetState = albumLoading, label = "artistAlbums",
                    transitionSpec = { artistSectionTransition() }) { pending ->
                    if (pending) ArtistAlbumsSkeleton()
                    else if (albums.isEmpty()) EmptyHint("暂无专辑", icon = MiuixIcons.Symbol.Album2.toImageVector())
                    else {
                        LazyRow(contentPadding = PaddingValues(horizontal = ArtistContentInset), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(albums.take(6), key = { "${it.id}\u0000${it.name}" }) { album ->
                                AlbumGridCell(album, onClick = { onOpenAlbum(album.name, album.id, album.mid) }, modifier = Modifier.width(156.dp),
                                    destination = albumDestination(album))
                            }
                        }
                    }
                }
            }
        }
        AlbumWikiSheet(visible = showInfo, onDismiss = { showInfo = false }, text = infoBrief, title = "艺人简介")
    }
}

private fun AnimatedContentTransitionScope<Boolean>.artistSectionTransition() =
    (fadeIn(tween(280, delayMillis = 40)) togetherWith fadeOut(tween(180)))
        .using(SizeTransform(sizeAnimationSpec = { _, _ -> tween(280, easing = FastOutSlowInEasing) }))

@Composable
private fun ArtistFeaturedAlbumCard(
    album: StreamApi.ArtistAlbum, artistName: String, pluginId: String, onClick: () -> Unit,
    destination: MusicContainerDestination.Album = MusicContainerDestination.Album(
        album.name, artistName, album.id, pluginId, album.mid, cover = album.cover),
) {
    val colors = MiuixTheme.colorScheme
    val shape = rememberSquircleShape(24.dp)
    Card(cornerRadius = 24.dp, insideMargin = PaddingValues(14.dp), colors = cardGlassColors(),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ArtistContentInset)
            .musicContainerSource(
                destination,
                sourceKey = "artist-featured:${album.id}:${album.mid}:${album.name}",
                cornerRadius = 24.dp, shape = shape, previewCover = album.cover.ifBlank { null },
            ).cardGlass(shape).clip(shape).clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            NetCover(album.cover.ifBlank { null }, modifier = Modifier.size(72.dp), corner = 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(album.year.ifBlank { "专辑" }, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
                Text(album.name, color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (album.size > 0) Text("${album.size} 首歌曲", color = colors.onSurfaceSecondary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ArtistFeaturedAlbumSkeleton() {
    val alpha = rememberSkeletonAlpha()
    val shape = rememberSquircleShape(24.dp)
    Card(cornerRadius = 24.dp, insideMargin = PaddingValues(14.dp), colors = cardGlassColors(),
        modifier = Modifier.fillMaxWidth().padding(horizontal = ArtistContentInset).cardGlass(shape)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            SkeletonBlock(Modifier.size(72.dp), alpha, corner = 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SkeletonBlock(Modifier.width(72.dp).height(12.dp), alpha)
                SkeletonBlock(Modifier.fillMaxWidth(0.82f).height(20.dp), alpha)
                SkeletonBlock(Modifier.width(88.dp).height(13.dp), alpha)
            }
        }
    }
}

@Composable
private fun ArtistAlbumsSkeleton() {
    val alpha = rememberSkeletonAlpha()
    LazyRow(contentPadding = PaddingValues(horizontal = ArtistContentInset),
        horizontalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false) {
        items(3) {
            Column(Modifier.width(156.dp)) {
                SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(1f), alpha, corner = 20.dp)
                Spacer(Modifier.height(6.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.78f).height(20.dp), alpha)
                Spacer(Modifier.height(2.dp))
                SkeletonBlock(Modifier.width(48.dp).height(16.dp), alpha)
            }
        }
    }
}

@Composable
internal fun ArtistFollowAction(
    isFollowed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackRowTrailingAction(
        onClick = onClick,
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = isFollowed,
            transitionSpec = { artistFavoriteIconTransition() },
            label = "artistFavoriteHeart",
        ) { liked ->
            Image(
                imageVector = if (liked) {
                    MiuixIcons.Symbol.FavoritesFill.toImageVector(SymbolWeights.Demibold)
                } else {
                    MiuixIcons.Symbol.Favorites.toImageVector(SymbolWeights.Demibold)
                },
                contentDescription = if (liked) "取消关注" else "关注歌手",
                modifier = Modifier.size(24.dp),
                colorFilter = ColorFilter.tint(
                    if (liked) FavoriteHeartRed else MiuixTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

private fun <S> AnimatedContentTransitionScope<S>.artistFavoriteIconTransition() =
    (
        fadeIn(tween(180, delayMillis = 130, easing = LinearOutSlowInEasing)) +
            scaleIn(
                tween(180, delayMillis = 130, easing = LinearOutSlowInEasing),
                initialScale = 0.6f,
            )
        ).togetherWith(
        fadeOut(tween(120, delayMillis = 20, easing = LinearEasing)) +
            scaleOut(tween(140, easing = LinearOutSlowInEasing), targetScale = 0.5f),
    )

@Composable
private fun ArtistSongsPreview(
    songs: List<Song>,
    columns: Int,
    onPlay: (Int) -> Unit,
    onMore: (Song) -> Unit,
) {
    if (songs.isEmpty()) {
        EmptyHint("暂无歌曲", icon = MiuixIcons.Symbol.Music2.toImageVector())
        return
    }
    Column(Modifier.fillMaxWidth()) {
        songs.chunked(columns).forEachIndexed { groupIndex, group ->
            SongPairRow(
                pair = group,
                startIndex = groupIndex * columns,
                columns = columns,
            ) { index, song ->
                TrackRow(
                    song = song,
                    onClick = { onPlay(index) },
                    onMore = { onMore(song) },
                    highlightCurrentSong = true,
                    forceSourceTag = true,
                    coverCorner = 8.dp,
                    contentPadding = musicDetailTrackPadding(columns),
                )
            }
            top.yukonga.miuix.kmp.basic.HorizontalDivider(modifier = Modifier.padding(horizontal = ArtistContentInset))
        }
    }
}

private fun LazyListScope.infoContent(brief: String) {
    item(key = "artist-info-brief") {
        Text(
            text = brief,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 12.dp),
        )
    }
}

@Composable
internal fun AlbumGridCell(
    album: StreamApi.ArtistAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destination: MusicContainerDestination.Album? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interactionSource)
    Column(
        modifier = modifier
            .chipBounce(bounce)
            .then(if (destination != null) Modifier.musicContainerSource(
                destination, sourceKey = "artist-grid:${album.id}:${album.mid}:${album.name}", cornerRadius = 20.dp,
                previewCover = StreamApi.sizedCover(album.cover, CoverSize.MEDIUM.request).ifBlank { null },
            ) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        NetCover(
            url = StreamApi.sizedCover(album.cover, CoverSize.MEDIUM.request).ifBlank { null },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
            corner = 20.dp,
            maxSize = CoverSize.MEDIUM.decode,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = album.name,
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurface,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
        )
        if (album.size > 0) {
            Text(
                text = "${album.size}首",
                modifier = Modifier.padding(top = 2.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}
