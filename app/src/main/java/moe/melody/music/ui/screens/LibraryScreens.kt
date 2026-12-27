package moe.melody.music.ui.screens
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import moe.melody.music.ui.components.EmptyState
import moe.melody.music.ui.effects.contentFade
import moe.melody.music.ui.effects.rememberContentFade
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.melody.music.music.CoverSize
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.NetCover
import moe.melody.music.music.Playlist
import moe.melody.music.music.PlaylistCardOrder
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import moe.melody.music.ui.components.SelectionAction
import moe.melody.music.ui.components.SelectionBarState
import moe.melody.music.ui.components.toTopBarVector
import moe.melody.music.ui.components.rememberPlaylistCoverPick
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.utils.isAppDarkTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import moe.melody.music.ui.utils.playlistColumns
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Rename
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

// Favorites share card ordering while keeping their existing storage and screen.
internal const val FavoritesPlaylistId = MusicLibrary.FAVORITES_PLAYLIST_ID
internal fun favoritesPlaylist(songs: List<Song>, cover: String = "") = Playlist(
    id = FavoritesPlaylistId, name = "最爱歌曲", songs = songs, cover = cover, createdAt = 0L,
)

@Composable
fun PlaylistScreen(
    onOpen: (Playlist) -> Unit,
    onOpenFavorites: () -> Unit,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    scrollBehavior: ScrollBehavior? = null,
    onRename: (Playlist) -> Unit = {},
    onSelectionChange: (SelectionBarState?) -> Unit = {},
    onBatchDelete: (List<Playlist>) -> Unit = {},
) {
    val playlists by MusicLibrary.playlists.collectAsState()
    val favorites by MusicLibrary.favorites.collectAsState()
    val favoritesCover by MusicLibrary.favoritesCover.collectAsState()
    val playlistCardOrder by MusicLibrary.playlistCardOrder.collectAsState()
    val favoritePlaylist = remember(favorites, favoritesCover) { favoritesPlaylist(favorites, favoritesCover) }
    val allPlaylists = remember(playlists, favoritePlaylist, playlistCardOrder) {
        PlaylistCardOrder.arrange(playlists, favoritePlaylist, playlistCardOrder)
    }
    val scheme = MiuixTheme.colorScheme
    val playlistCols = playlistColumns()
    val haptic = LocalHapticFeedback.current
    val pickCover = rememberPlaylistCoverPick()

    val contentFade = rememberContentFade(allPlaylists)
    val shownPlaylists = contentFade.shown

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    var deleteAnchor by remember { mutableIntStateOf(-1) }
    val motionScope = rememberCoroutineScope()

    var editing by remember { mutableStateOf(false) }
    val multiSelect = editing
    fun exitEdit() {
        editing = false
        selectedIds = emptySet()

        onSelectionChange(null)
    }
    BackHandler(enabled = multiSelect) { exitEdit() }

    LaunchedEffect(selectedIds, allPlaylists, editing) {
        if (!editing) return@LaunchedEffect
        val picked = allPlaylists.filter { it.id in selectedIds }
        val deletable = picked.filterNot { it.id == FavoritesPlaylistId }
        val allSelected = picked.size == allPlaylists.size
        onSelectionChange(
            SelectionBarState(
                count = picked.size,
                actions = listOf(
                    SelectionAction(
                        label = "设置封面",
                        icon = MiuixIcons.Symbol.Image.toImageVector(),
                        enabled = picked.size == 1,
                    ) {
                        picked.singleOrNull()?.let { pickCover(it.id) }
                        exitEdit()
                    },
                    SelectionAction(
                        label = "重命名",
                        icon = MiuixIcons.Symbol.Rename.toImageVector(),
                        enabled = picked.size == 1 && picked.single().id != FavoritesPlaylistId,
                    ) {
                        picked.singleOrNull()?.takeUnless { it.id == FavoritesPlaylistId }?.let { onRename(it) }
                        exitEdit()
                    },
                    SelectionAction(
                        label = "删除",
                        icon = MiuixIcons.Symbol.Delete.toImageVector(),
                        tint = scheme.error,
                        enabled = deletable.isNotEmpty(),
                    ) {
                        val removed = deletable.map { it.id }.toSet()
                        val anchor = allPlaylists.indexOfFirst { it.id in removed }
                        deleteAnchor = if (anchor >= 0) anchor else 0
                        if (deletable.isNotEmpty()) onBatchDelete(deletable)
                        exitEdit()

                        motionScope.launch {
                            delay(600)
                            deleteAnchor = -1
                        }
                    },
                ),
                selectAllAction = SelectionAction(
                    label = if (allSelected) "取消全选" else "全选",
                    icon = MiuixIcons.Symbol.SelectAll.toTopBarVector(),
                    tint = if (allSelected) scheme.primary else Color.Unspecified,
                ) {
                    selectedIds = if (allSelected) emptySet() else allPlaylists.map { it.id }.toSet()
                },
                onExit = { exitEdit() },
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionChange(null) }
    }

    val gridState = rememberLazyGridState()

    var dragOrder by remember(shownPlaylists) { mutableStateOf<List<Playlist>?>(null) }
    val displayPlaylists = dragOrder ?: shownPlaylists
    val reorderBottomInset = secondaryBottomInset()
    val reorderThresholdPadding = remember(topInset, reorderBottomInset) {
        PaddingValues(top = topInset, bottom = reorderBottomInset)
    }
    val reorderState = rememberReorderableLazyGridState(
        lazyGridState = gridState,
        scrollThresholdPadding = reorderThresholdPadding,
        scrollThreshold = ReorderScrollThreshold,
    ) { from, to ->
        val base = dragOrder ?: shownPlaylists
        val fromIndex = from.index
        val toIndex = to.index
        if (fromIndex in base.indices && toIndex in base.indices && fromIndex != toIndex) {
            val next = base.toMutableList()
            next.add(toIndex, next.removeAt(fromIndex))
            dragOrder = next
        }
    }
    val insetModifier = modifier

    Box(modifier = Modifier.fillMaxSize()) {
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(playlistCols),
        modifier = insetModifier
            .fillMaxSize()
            .contentFade(contentFade)
            .overScrollVertical(onOffsetChanged = { offset -> scrollBehavior?.state?.overscrollOffset = offset })
            .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)
            .then(
                scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) }
                    ?: Modifier
            ),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset,
            bottom = secondaryBottomInset(),
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(displayPlaylists, key = { _, p -> p.id }) { index, playlist ->
            ReorderableItem(
                state = reorderState,
                key = playlist.id,
                animateItemModifier = Modifier.animateItem(
                    fadeInSpec = tween(200),
                    placementSpec = if (deleteAnchor >= 0) {
                        tween<IntOffset>(
                            durationMillis = 260,
                            delayMillis = (kotlin.math.abs(index - deleteAnchor) * 20).coerceAtMost(100),
                            easing = FastOutSlowInEasing,
                        )
                    } else {
                        spring<IntOffset>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    },
                    fadeOutSpec = tween(260),
                ),
            ) {
                PlaylistCard(
                    playlist = playlist,
                    selected = playlist.id in selectedIds,
                    selectionMode = multiSelect,
                    dragModifier = Modifier.longPressDraggableHandle(
                        enabled = multiSelect,
                        onDragStopped = {
                            dragOrder?.let { MusicLibrary.applyPlaylistCardsOrder(it) }
                        },
                    ),
                    onClick = {
                        if (multiSelect) {
                            selectedIds = if (playlist.id in selectedIds) {
                                selectedIds - playlist.id
                            } else {
                                selectedIds + playlist.id
                            }
                        } else {
                            if (playlist.id == FavoritesPlaylistId) onOpenFavorites() else onOpen(playlist)
                        }
                    },
                    onLongPress = if (multiSelect) null else {
                        {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = setOf(playlist.id)
                            editing = true
                        }
                    },
                )
            }
        }
    }
    }
}

@Composable
internal fun LibraryEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    EmptyState(icon = icon, text = text, modifier = modifier)
}

private val PlaylistCoverCorner = 12.dp

private val ReorderScrollThreshold = 64.dp

@Composable
internal fun PlaylistCard(
    playlist: Playlist,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    dragModifier: Modifier = Modifier,
    coverAspectRatio: Float = 1f,
) {
    val scheme = MiuixTheme.colorScheme
    val cover = remember(playlist.cover, playlist.songs) {
        playlist.cover.ifBlank {
            playlist.songs.firstOrNull()?.let {
                StreamApi.coverUrl(it, CoverSize.MEDIUM.request)
            }.orEmpty()
        }.ifBlank { null }
    }
    val cardShape = rememberSquircleShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interaction)

    val cardModifier = dragModifier
        .fillMaxWidth()
        .then(if (selectionMode) Modifier else Modifier.chipBounce(bounce))
        .musicContainerSource(
            destination = if (playlist.id == FavoritesPlaylistId) MusicContainerDestination.Favorites
                else MusicContainerDestination.Playlist(playlist.id),
            sourceKey = "playlist:${playlist.id}", cornerRadius = 20.dp, shape = cardShape,
            containerColor = scheme.surfaceContainer,
            enabled = !selectionMode,
            previewCover = cover,
        )
        .cardGlass(cardShape)
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
            onLongClick = onLongPress,
        )

    Card(
        cornerRadius = 20.dp,
        modifier = cardModifier,
        insideMargin = PaddingValues(8.dp),
        colors = cardGlassColors(),
    ) {
        Column(modifier = Modifier.alpha(if (selectionMode && !selected) 0.68f else 1f)) {
            Box {
                if (cover != null) {
                    NetCover(
                        url = cover,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(coverAspectRatio),
                        corner = PlaylistCoverCorner,
                        maxSize = CoverSize.MEDIUM.decode,
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    PlaylistCoverPlaceholder(corner = PlaylistCoverCorner, aspectRatio = coverAspectRatio)
                }
                if (selectionMode) {
                    Checkbox(
                        state = if (selected) ToggleableState.On else ToggleableState.Off,
                        onClick = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(22.dp),
                    )
                }
            }
            Text(
                text = playlist.name,
                modifier = Modifier.padding(start = 6.dp, top = 12.dp),
                color = scheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${playlist.songs.size} 首",
                modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 6.dp),
                color = scheme.onSurfaceSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun PlaylistCoverPlaceholder(corner: Dp, aspectRatio: Float) {
    val placeholderGray = if (!isAppDarkTheme()) Color(0xFFE3E3E6) else Color(0xFF33353A)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(corner))
            .background(placeholderGray),
    )
}
