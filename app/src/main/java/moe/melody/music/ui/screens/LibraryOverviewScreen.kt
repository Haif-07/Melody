package moe.melody.music.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.CoverSize
import moe.melody.music.R
import moe.melody.music.music.FollowedArtist
import moe.melody.music.music.FollowedArtistAvatarCache
import moe.melody.music.music.NetCover
import moe.melody.music.music.Playlist
import moe.melody.music.music.Song
import moe.melody.music.music.SavedAlbum
import moe.melody.music.ui.components.TrackRow
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.LibraryModule
import moe.melody.music.music.LocalLibrary
import moe.melody.music.music.HiddenLibrary
import moe.melody.music.music.WebDavApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.CardInfoSection
import moe.melody.music.ui.components.CardInfoAction
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.components.EmptyState
import moe.melody.music.ui.components.SectionHeadingBottomPadding
import moe.melody.music.ui.components.SectionHeadingTopPadding
import moe.melody.music.ui.components.SectionSpacing
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import moe.melody.music.ui.utils.artistAlbumColumns
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import moe.melody.music.ui.components.SectionHeading
import moe.melody.music.ui.components.SectionTitleHorizontalPadding
import moe.melody.music.ui.components.SectionCardHorizontalPadding
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.ContactsCircle
import top.yukonga.miuix.kmp.icon.symbol.MyServices
import top.yukonga.miuix.kmp.icon.symbol.MyDevice
import top.yukonga.miuix.kmp.icon.symbol.CloudFill
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.blur.LayerBackdrop

private val LibraryOverviewPlayBarReserve = 133.dp

@Composable
fun LibraryOverviewScreen(
    onOpenFavorites: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenRecent: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onOpenAlbum: (SavedAlbum) -> Unit,
    onOpenAlbumShelf: (String?) -> Unit,
    onOpenArtist: (FollowedArtist) -> Unit,
    onOpenFollowedArtists: () -> Unit,
    onOpenLocalSongs: () -> Unit,
    onOpenCloudSongs: () -> Unit,
    onOpenScanMusic: () -> Unit,
    onOpenCloudSettings: () -> Unit,
    onLibrarySongMore: (Song) -> Unit,
    onRequestLocalPermission: () -> Unit,
    active: Boolean = true,
    inView: Boolean = active,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    scrollBehavior: ScrollBehavior? = null,
    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
) {
    val favorites by MusicLibrary.favorites.collectAsState()
    val favoritesCover by MusicLibrary.favoritesCover.collectAsState()
    val history by MusicLibrary.history.collectAsState()
    val playlists by MusicLibrary.playlists.collectAsState()
    val followedArtists by MusicLibrary.followedArtists.collectAsState()
    val savedAlbums by MusicLibrary.savedAlbums.collectAsState()

    val settings by MusicLibrary.settings.collectAsState()
    val localSongs by LocalLibrary.songs.collectAsState()
    val hiddenSongIds by HiddenLibrary.songIds.collectAsState()
    val hiddenFolderPaths by HiddenLibrary.folders.collectAsState()
    val visibleLocalSongs = remember(localSongs, hiddenSongIds, hiddenFolderPaths) {
        HiddenLibrary.visibleSongs(localSongs, hiddenSongIds, hiddenFolderPaths)
    }
    var showCustomize by remember { mutableStateOf(false) }
    val modules = settings.libraryModules
    val cloudEnabled = LibraryModule.CLOUD_SONGS in modules
    val cloudConfigured = settings.webdavUrl.isNotBlank()
    var cloudSongs by remember(settings.webdavUrl, settings.webdavUsername, settings.webdavPassword, settings.webdavFullScan) {
        mutableStateOf<List<Song>>(emptyList())
    }
    var cloudLoading by remember { mutableStateOf(false) }
    var cloudError by remember { mutableStateOf<String?>(null) }
    var cloudReload by remember { mutableIntStateOf(0) }
    LaunchedEffect(active, cloudEnabled, settings.webdavUrl, settings.webdavUsername,
        settings.webdavPassword, settings.webdavFullScan, cloudReload) {
        if (!active || !cloudEnabled || !cloudConfigured) {
            cloudLoading = false
            return@LaunchedEffect
        }
        cloudLoading = true
        cloudError = null
        try {
            val result = WebDavApi.listSongs()
            currentCoroutineContext().ensureActive()
            cloudSongs = result.getOrNull().orEmpty()
            cloudError = result.exceptionOrNull()?.message
        } finally {
            if (currentCoroutineContext().isActive) cloudLoading = false
        }
    }
    val visibleCloudSongs = remember(cloudSongs, hiddenFolderPaths) {
        cloudSongs.filterNot { HiddenLibrary.isFolderHidden(it.folderPath, hiddenFolderPaths) }
    }

    val playlistCardOrder by MusicLibrary.playlistCardOrder.collectAsState()
    val overviewPlaylists = remember(playlists, favorites, favoritesCover, playlistCardOrder) {
        moe.melody.music.music.PlaylistCardOrder.arrange(
            playlists, favoritesPlaylist(favorites, favoritesCover), playlistCardOrder,
        ).take(6)
    }
    val recentSongs = remember(history) { history.asReversed().filterNot { it.isRadio }.take(3) }
    val profileFollowedArtists = remember(followedArtists) {
        followedArtists.asReversed().take(15)
    }
    val sourceShelfAlbums = remember(savedAlbums) { savedAlbums.asReversed() }
    var initialShelfAlbumKey by rememberSaveable { mutableStateOf(sourceShelfAlbums.randomOrNull()?.key) }
    var shelfEntry by rememberSaveable { mutableIntStateOf(0) }
    var shelfEntered by remember { mutableStateOf(false) }
    var focusedShelfAlbumKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(inView, sourceShelfAlbums.isEmpty()) {
        if (inView && sourceShelfAlbums.isNotEmpty()) {
            if (shelfEntered || sourceShelfAlbums.none { it.key == initialShelfAlbumKey }) {
                initialShelfAlbumKey = sourceShelfAlbums.random().key
            }
            shelfEntry++
            focusedShelfAlbumKey = initialShelfAlbumKey
            shelfEntered = true
        }
    }
    val shelfAlbums = remember(sourceShelfAlbums, initialShelfAlbumKey) {
        centeredShelfAlbums(sourceShelfAlbums, initialShelfAlbumKey)
    }

    val titlePad = SectionTitleHorizontalPadding
    val cardPad = SectionCardHorizontalPadding
    val titleStart = titlePad + contentStartInset
    val titleEnd = titlePad + contentEndInset
    val cardStart = cardPad + contentStartInset
    val cardEnd = cardPad + contentEndInset

    val cardShape = rememberSquircleShape(20.dp)
    val cardColors = cardGlassColors()

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()

                .overScrollVertical(onOffsetChanged = { offset ->
                    scrollBehavior?.state?.overscrollOffset = offset
                })

                .then(
                    scrollBehavior?.let {
                        Modifier.nestedScroll(it.nestedScrollConnection)
                    } ?: Modifier,
                )
                .verticalScroll(rememberScrollState())
                .padding(
                    top = topInset + 4.dp,
                    bottom = LibraryOverviewPlayBarReserve + 24.dp,
                ),
        ) {
            if (modules.isEmpty()) {
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd).cardGlass(cardShape),
                    insideMargin = PaddingValues(0.dp), colors = cardColors,
                ) {
                    CardInfoSection(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                        title = "曲库由你来安排", subtitle = "点击下方自定义，添加你需要的模块")
                }
            }
            modules.forEachIndexed { index, module ->
                key(module) {
                    if (index > 0) Spacer(Modifier.height(SectionSpacing))
                    when (module) {
                        LibraryModule.ALBUM_SHELF -> {
                            Row(Modifier.fillMaxWidth().padding(start = titleStart, end = titleEnd),
                                verticalAlignment = Alignment.CenterVertically) {
                                SectionHeading(text = "专辑架", modifier = Modifier.weight(1f))
                                IconButton(onClick = { onOpenAlbumShelf(focusedShelfAlbumKey) }, backgroundColor = Color.Transparent,
                                    minWidth = 40.dp, minHeight = 40.dp) {
                                    Icon(painter = painterResource(R.drawable.ic_album_shelf_expand),
                                        contentDescription = "横屏展示专辑", modifier = Modifier.size(20.dp)
                                            .offset(y = (SectionHeadingTopPadding - SectionHeadingBottomPadding) / 2),
                                        tint = MiuixTheme.colorScheme.onSurfaceSecondary)
                                }
                            }
                            if (shelfAlbums.isEmpty()) {
                                Card(
                                    cornerRadius = 20.dp,
                                    modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd).cardGlass(cardShape),
                                    insideMargin = PaddingValues(0.dp), colors = cardColors,
                                ) {
                                    CardInfoSection(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                                        title = "还没有收藏专辑", subtitle = "在专辑详情页点击收藏，专辑就会出现在这里")
                                }
                            } else if (initialShelfAlbumKey != null) key(shelfEntry) {
                                LibraryAlbumShelf(
                                    albums = shelfAlbums, onOpen = onOpenAlbum,
                                    contentStartInset = contentStartInset, contentEndInset = contentEndInset,
                                    active = active,
                                    onFocusedAlbumChange = { focusedShelfAlbumKey = it.key },
                                    initialAlbumKey = initialShelfAlbumKey,
                                )
                            }
                        }
                        LibraryModule.RECENT -> {
                            ProfilePlaylistsHeading(title = "最近播放", startPadding = titleStart, endPadding = titleEnd,
                                onClick = onOpenRecent)
                            if (recentSongs.isEmpty()) {
                                Card(
                                    cornerRadius = 20.dp,
                                    modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd).cardGlass(cardShape),
                                    insideMargin = PaddingValues(0.dp), colors = cardColors,
                                ) {
                                    CardInfoSection(icon = MiuixIcons.Symbol.MyServices.toImageVector(),
                                        title = "还没有播放记录", subtitle = "听过的歌曲会显示在这里")
                                }
                            } else LazyRow(
                                modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
                                contentPadding = PaddingValues(start = cardStart, end = cardEnd),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                itemsIndexed(recentSongs, key = { _, song -> song.id }) { index, song ->
                                    Box(Modifier.width(156.dp)) {
                                        LibraryRecentCard(song = song, onClick = { onPlay(recentSongs, index) }, onMore = { onMore(song) })
                                    }
                                }
                            }
                        }
                        LibraryModule.PLAYLISTS -> {
                            LibraryPlaylistSection(
                                playlists = overviewPlaylists,
                                titleStart = titleStart, titleEnd = titleEnd, cardStart = cardStart, cardEnd = cardEnd,
                                onOpenAll = onOpenPlaylists,
                                onOpen = { playlist ->
                                    if (playlist.id == FavoritesPlaylistId) onOpenFavorites() else onOpenPlaylist(playlist)
                                },
                            )
                        }
                        LibraryModule.FOLLOWED_ARTISTS -> {
                            ProfilePlaylistsHeading(title = "关注艺人", startPadding = titleStart, endPadding = titleEnd,
                                onClick = onOpenFollowedArtists)
                            if (followedArtists.isEmpty()) {
                                Card(cornerRadius = 20.dp,
                                    modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd).cardGlass(cardShape),
                                    insideMargin = PaddingValues(0.dp), colors = cardColors,
                                ) {
                                    CardInfoSection(icon = MiuixIcons.Symbol.ContactsCircle.toImageVector(),
                                        title = "还没有关注艺人", subtitle = "你喜欢的歌手将显示在这里")
                                }
                            } else {
                                LazyRow(modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
                                    contentPadding = PaddingValues(start = cardStart, end = cardEnd),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(profileFollowedArtists, key = { index, artist ->
                                        "${artist.pluginId}\u0000${artist.name}\u0000${artist.id}\u0000$index"
                                    }) { _, artist ->
                                        ProfileFollowedArtistItem(artist = artist, onClick = { onOpenArtist(artist) })
                                    }
                                }
                            }
                        }
                        LibraryModule.LOCAL_SONGS -> LibrarySongsModule(
                            title = module.title, songs = visibleLocalSongs,
                            titleStart = titleStart, titleEnd = titleEnd, cardStart = cardStart, cardEnd = cardEnd,
                            onOpenAll = onOpenLocalSongs, onPlay = onPlay, onMore = onLibrarySongMore,
                            emptyTitle = "还没有本地歌曲", emptySummary = "扫描设备中的音乐，添加到曲库",
                            icon = MiuixIcons.Symbol.MyDevice.toImageVector(),
                            emptyAction = CardInfoAction("扫描音乐", onClick = onOpenScanMusic),
                            previewRows = 5,
                        )
                        LibraryModule.CLOUD_SONGS -> LibrarySongsModule(
                            title = module.title, songs = visibleCloudSongs,
                            titleStart = titleStart, titleEnd = titleEnd, cardStart = cardStart, cardEnd = cardEnd,
                            onOpenAll = onOpenCloudSongs, onPlay = onPlay, onMore = onLibrarySongMore,
                            emptyTitle = when {
                                !cloudConfigured -> "尚未配置云端音乐"
                                cloudLoading -> "正在读取云端歌曲"
                                cloudError != null -> "云端歌曲加载失败"
                                else -> "还没有云端歌曲"
                            },
                            emptySummary = when {
                                !cloudConfigured -> "连接 WebDAV 服务器，访问你的云端音乐"
                                cloudError != null -> cloudError.orEmpty()
                                cloudLoading -> "歌曲读取完成后会显示在这里"
                                else -> "上传音乐后，可进入云端音乐刷新列表"
                            },
                            icon = MiuixIcons.Symbol.CloudFill.toImageVector(),
                            emptyAction = when {
                                !cloudConfigured -> CardInfoAction("设置云端", onClick = onOpenCloudSettings)
                                cloudError != null -> CardInfoAction("重试", onClick = { cloudReload++ })
                                else -> null
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            TextButton(
                text = "自定义",
                onClick = { showCustomize = true },
                modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd),
            )
        }
    }
    LibraryCustomizeDialog(
        show = showCustomize,
        modules = modules,
        order = settings.libraryModuleOrder,
        onDismiss = { showCustomize = false },
        onSave = { order, hidden ->
            val selected = order.filterNot { it in hidden }
            MusicLibrary.setLibraryLayout(order, hidden)
            showCustomize = false
            if (LibraryModule.LOCAL_SONGS in selected && LibraryModule.LOCAL_SONGS !in modules) {
                onRequestLocalPermission()
            }
        },
    )
}

@Composable
private fun ProfileFollowedArtistItem(
    artist: FollowedArtist,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interaction)
    val context = LocalContext.current
    var avatarPath by remember(artist) { mutableStateOf(FollowedArtistAvatarCache.path(context, artist)) }
    LaunchedEffect(artist) {
        FollowedArtistAvatarCache.ensure(context, artist)
        avatarPath = FollowedArtistAvatarCache.path(context, artist)
    }
    Column(
        modifier = Modifier
            .width(76.dp)
            .chipBounce(bounce)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NetCover(
            url = avatarPath ?: artist.avatar.ifBlank { null },
            modifier = Modifier
                .size(64.dp)
                .musicContainerSource(MusicContainerDestination.Artist(artist.name, artist.id, artist.pluginId,
                    avatar = avatarPath ?: artist.avatar),
                    sourceKey = "followed-artist:${artist.pluginId}:${artist.name}:${artist.id}",
                    cornerRadius = 32.dp, shape = CircleShape, previewCover = avatarPath ?: artist.avatar)
                .clip(CircleShape),
            corner = 100.dp,
            maxSize = CoverSize.SMALL.decode,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = artist.name,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun FollowedArtistsScreen(
    onOpenArtist: (FollowedArtist) -> Unit,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
) {
    val followedArtists by MusicLibrary.followedArtists.collectAsState()
    val artists = remember(followedArtists) { followedArtists.asReversed() }
    val columns = artistAlbumColumns()

    DetailPage(
        title = "关注艺人",
        onBack = onBack,
        backdrop = backdrop,
        header = {},
        body = { topInset, scrollBehavior ->
            if (artists.isEmpty()) {
                EmptyState(
                    icon = MiuixIcons.Symbol.ContactsCircle.toImageVector(),
                    text = "暂无关注歌手",
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(onOffsetChanged = { offset ->
                            scrollBehavior.state.overscrollOffset = offset
                        })
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topInset,
                        bottom = secondaryBottomInset(),
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(artists, key = { "${it.pluginId}\u0000${it.name}\u0000${it.id}" }) { artist ->
                        FollowedArtistGridItem(
                            artist = artist,
                            onClick = { onOpenArtist(artist) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun FollowedArtistGridItem(
    artist: FollowedArtist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interactionSource)
    val context = LocalContext.current
    var avatarPath by remember(artist) { mutableStateOf(FollowedArtistAvatarCache.path(context, artist)) }
    LaunchedEffect(artist) {
        FollowedArtistAvatarCache.ensure(context, artist)
        avatarPath = FollowedArtistAvatarCache.path(context, artist)
    }
    Column(
        modifier = modifier
            .chipBounce(bounce)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NetCover(
            url = avatarPath ?: artist.avatar.ifBlank { null },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .musicContainerSource(MusicContainerDestination.Artist(artist.name, artist.id, artist.pluginId,
                    avatar = avatarPath ?: artist.avatar),
                    sourceKey = "followed-artist-grid:${artist.pluginId}:${artist.name}:${artist.id}",
                    cornerRadius = 100.dp, shape = CircleShape, previewCover = avatarPath ?: artist.avatar)
                .clip(CircleShape),
            corner = 100.dp,
            maxSize = CoverSize.MEDIUM.decode,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = artist.name,
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.onSurface,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun ProfilePlaylistsHeading(
    title: String,
    startPadding: Dp,
    endPadding: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingSlotSize: Dp = 18.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(
                start = startPadding,
                end = endPadding,
                top = SectionHeadingTopPadding,
                bottom = SectionHeadingBottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.size(trailingSlotSize), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(),
                contentDescription = "查看$title",
                modifier = Modifier.size(18.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        }
    }
}

@Composable
private fun LibrarySongsModule(
    title: String, songs: List<Song>,
    titleStart: Dp, titleEnd: Dp, cardStart: Dp, cardEnd: Dp,
    onOpenAll: () -> Unit, onPlay: (List<Song>, Int) -> Unit, onMore: (Song) -> Unit,
    emptyTitle: String, emptySummary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyAction: CardInfoAction?,
    previewRows: Int = 3,
) {
    ProfilePlaylistsHeading(title = title, startPadding = titleStart, endPadding = titleEnd, onClick = onOpenAll)
    val shape = rememberSquircleShape(20.dp)
    Card(
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth().padding(start = cardStart, end = cardEnd).cardGlass(shape),
        insideMargin = PaddingValues(0.dp), colors = cardGlassColors(),
    ) {
        if (songs.isEmpty()) {
            CardInfoSection(icon = icon, title = emptyTitle, subtitle = emptySummary,
                actions = listOfNotNull(emptyAction))
        } else {
            songs.take(previewRows).forEachIndexed { index, song ->
                TrackRow(song = song, onClick = { onPlay(songs, index) }, onMore = { onMore(song) })
            }
        }
    }
}

@Composable
private fun LibraryPlaylistSection(
    playlists: List<Playlist>,
    titleStart: Dp, titleEnd: Dp, cardStart: Dp, cardEnd: Dp,
    onOpenAll: () -> Unit, onOpen: (Playlist) -> Unit,
) {
    ProfilePlaylistsHeading(title = "歌单", startPadding = titleStart, endPadding = titleEnd, onClick = onOpenAll)
    LazyRow(
        modifier = Modifier.fillMaxWidth().overScrollHorizontal(),
        contentPadding = PaddingValues(start = cardStart, end = cardEnd),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(playlists, key = { it.id }) { playlist ->
            Box(Modifier.width(156.dp)) {
                PlaylistCard(playlist = playlist, selected = false, selectionMode = false,
                    onClick = { onOpen(playlist) }, onLongPress = null, coverAspectRatio = 1f)
            }
        }
    }
}

@Composable
fun RecentSongsScreen(onBack: () -> Unit, backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit, onMore: (Song) -> Unit) {
    val history by MusicLibrary.history.collectAsState()
    val songs = remember(history) { history.asReversed().filterNot { it.isRadio } }
    DetailPage(title = "最近播放", onBack = onBack, backdrop = backdrop, header = {}) {
        if (songs.isEmpty()) item {
            Text("还没有播放记录", modifier = Modifier.fillMaxWidth().padding(24.dp),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
        items(songs, key = { it.id }) { song ->
            TrackRow(song = song, modifier = Modifier.padding(horizontal = 12.dp),
                coverCorner = 8.dp,
                onClick = { onPlay(songs, songs.indexOf(song)) }, onMore = { onMore(song) })
        }
    }
}
