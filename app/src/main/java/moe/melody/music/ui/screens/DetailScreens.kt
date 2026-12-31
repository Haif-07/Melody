package moe.melody.music.ui.screens

import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import android.widget.Toast
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.takeOrElse
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import moe.melody.music.ui.components.LocalSystemBarsHidden
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import top.yukonga.miuix.kmp.basic.Icon
import moe.melody.music.ui.components.StableTopAppBarInset
import moe.melody.music.ui.components.stableTopAppBarHorizontalInsets
import moe.melody.music.ui.components.HyperSheet
import moe.melody.music.ui.components.SheetCardAlpha
import moe.melody.music.ui.components.LocalSheetContentBottomInset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.floor
import moe.melody.music.music.CoverResolver
import moe.melody.music.music.CoverSize
import moe.melody.music.music.HiddenLibrary
import moe.melody.music.music.LocalLibrary
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.PlaylistCoverStore
import moe.melody.music.music.Song
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.LibraryCollections
import moe.melody.music.ui.components.ArtistPickerSheet
import moe.melody.music.music.savedAlbumKey
import moe.melody.music.music.WebDavApi
import moe.melody.music.music.WallpaperManager
import moe.melody.music.music.WallpaperBackground
import moe.melody.music.music.LocalFixedWallpaperBackdrop
import moe.melody.music.music.LocalIsWideScreen
import moe.melody.music.music.LocalRailContentInset
import moe.melody.music.music.LocalRailObstructionStart
import moe.melody.music.music.fixedWallpaperRegion
import moe.melody.music.music.StreamApi
import moe.melody.music.music.runCatchingCancellable
import moe.melody.music.ui.components.AlphabetSideBar
import moe.melody.music.ui.components.AlphabetSideBarWidth
import moe.melody.music.ui.components.GlassTopBarBandDefaults
import moe.melody.music.ui.components.GlassTopBarBandHost
import moe.melody.music.ui.components.TopBarSlotGlassButton
import moe.melody.music.ui.components.TopBarSlotSwap
import moe.melody.music.ui.components.TopBarIcon
import moe.melody.music.ui.components.LocalTopBarContentColor
import moe.melody.music.ui.components.LocalArtworkTopBarContrast
import moe.melody.music.ui.components.LocalFixedTopBarButtonAppearance
import moe.melody.music.ui.components.ArtworkBackdropState
import moe.melody.music.ui.components.ArtworkButtonAppearance
import moe.melody.music.ui.components.rememberArtworkTopBarContrast
import moe.melody.music.ui.components.rememberArtworkStatusBarStyle
import moe.melody.music.ui.components.rememberArtworkNavigationButtonAppearance
import moe.melody.music.ui.components.ArtworkTopBarSampleLayout
import moe.melody.music.ui.components.TopBarIconDefaults
import moe.melody.music.ui.components.rememberScrollingArtworkTopBarAppearance
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import moe.melody.music.ui.utils.StatusBarIconAppearance
import moe.melody.music.ui.components.topBarContentColor
import moe.melody.music.ui.theme.extractTopBarBackgroundColor
import moe.melody.music.ui.components.toTopBarVector
import moe.melody.music.ui.components.rememberGlassTopBarBandStrength
import moe.melody.music.ui.components.ConfirmDialog
import moe.melody.music.ui.components.GlassMenuOption
import moe.melody.music.ui.components.GlassMenuSection
import moe.melody.music.ui.components.GlassMenuSectionsPopup
import moe.melody.music.ui.effects.miuix.LocalActiveBackdrop
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.rememberPopupBackdrop
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.SelectionAction
import moe.melody.music.ui.components.SelectionBarState
import moe.melody.music.ui.components.SongPairRow
import moe.melody.music.ui.components.TrackRow
import moe.melody.music.ui.components.rememberPlaylistCoverPick
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState
import top.yukonga.miuix.kmp.utils.overScrollVertical
import moe.melody.music.ui.utils.AlphabetSections
import moe.melody.music.ui.utils.LibrarySortKey
import moe.melody.music.ui.utils.LibrarySortTarget
import moe.melody.music.ui.utils.hasAlphabetSections
import moe.melody.music.ui.utils.songColumns
import moe.melody.music.ui.utils.sortedForLibraryIndexed
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.FolderFill
import top.yukonga.miuix.kmp.icon.symbol.Music2
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateTo
import androidx.compose.ui.graphics.graphicsLayer
import moe.melody.music.ui.player.BottomBarAreaHeight
import moe.melody.music.ui.effects.contentFade
import moe.melody.music.ui.effects.rememberContentFade

private val SecondaryBottomGap = 20.dp

internal fun secondaryBottomInset(): Dp = BottomBarAreaHeight + SecondaryBottomGap

val LocalTabRowCollapse = staticCompositionLocalOf { 0f }

internal class PullRefreshSpec(
    val isRefreshing: Boolean,
    val onRefresh: () -> Unit,
    val texts: List<String> = listOf("下拉刷新", "松手刷新", "正在刷新", "刷新成功"),

    val topInset: Dp = 0.dp,
)

private const val DetailLeadingItemCount = 1

private inline fun interpolateOverPages(
    pagerState: PagerState,
    lastIndex: Int,
    valueAt: (Int) -> Float,
): Float {
    if (lastIndex <= 0) return valueAt(0)
    val p = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
        .coerceIn(0f, lastIndex.toFloat())
    val lo = floor(p).toInt().coerceIn(0, lastIndex)
    val hi = (lo + 1).coerceAtMost(lastIndex)
    val t = (p - lo).coerceIn(0f, 1f)
    val start = valueAt(lo)
    return if (t <= 0f) start else start + (valueAt(hi) - start) * t
}

@Composable
internal fun DetailPage(
    title: String,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    header: @Composable () -> Unit,
    background: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    compactTitle: Boolean = false,
    bleedHeader: Boolean = false,
    overscrollEnabled: Boolean = true,

    autoHideTitle: Boolean = false,
    autoHideTitleInWideScreen: Boolean = false,
    trackHeroTitle: Boolean = false,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),

    pagerState: PagerState? = null,
    pagerStates: List<LazyListState> = emptyList(),
    pagerList: (LazyListScope.(Int) -> Unit)? = null,

    pagerPageOverlay: (@Composable (Int) -> Unit)? = null,

    hideWallpaper: Boolean = false,
    adaptTopBarToBackground: Boolean = false,
    activeBackdrop: LayerBackdrop? = null,

    listModifier: Modifier = Modifier,
    endAction: (@Composable () -> Unit)? = null,

    endActionSelecting: (@Composable () -> Unit)? = null,
    endActionWidth: Dp = 44.dp,
    multiSelect: Boolean = false,

    selectionCount: Int = 0,
    onExitMultiSelect: (() -> Unit)? = null,

    topBarBottomContent: @Composable () -> Unit = {},
    overlay: @Composable BoxScope.() -> Unit = {},
    pullRefresh: PullRefreshSpec? = null,

    glassTabBar: Boolean = false,

    body: (@Composable (topInset: Dp, scrollBehavior: ScrollBehavior) -> Unit)? = null,
    list: LazyListScope.() -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val scrollBehavior = MiuixScrollBehavior()
    val density = LocalDensity.current
    val navigationIdle = !LocalNavTransitionScope.current.isRunning
    val heroTitleState = remember(title) { MusicHeroTitleState() }
    val heroTitleFadeDistance = with(density) { 16.dp.toPx() }

    val isWideScreen = LocalIsWideScreen.current
    val railObstructionStart = LocalRailObstructionStart.current()
    val fixedWallpaperBackdrop = LocalFixedWallpaperBackdrop.current
    val wallpaperState by WallpaperManager.state.collectAsState()
    val wallpaperImage = if (!hideWallpaper && wallpaperState.showing) {
        val rendered by WallpaperManager.render.collectAsState()
        rendered?.image ?: WallpaperManager.shownImage
    } else null
    val backgroundArtwork = remember(wallpaperImage, wallpaperState.dim) { ArtworkBackdropState() }
    SideEffect { backgroundArtwork.image = wallpaperImage }
    val backgroundContrast = if (adaptTopBarToBackground && !hideWallpaper && wallpaperState.showing) {
        rememberArtworkTopBarContrast(backgroundArtwork, imageDim = wallpaperState.dim, canConfirm = navigationIdle)
    } else null
    val surfaceAppearance = if (adaptTopBarToBackground && (hideWallpaper || !wallpaperState.showing)) {
        ArtworkButtonAppearance(topBarContentColor(MiuixTheme.colorScheme.surface) == Color.White)
    } else null
    val backgroundStatusBarHeight = if (LocalSystemBarsHidden.current) 0f
        else WindowInsets.statusBarsIgnoringVisibility.getTop(density).toFloat()
    val backgroundStatusBarStyle = backgroundContrast?.let { rememberArtworkStatusBarStyle(it, backgroundStatusBarHeight) }
    var wallpaperTopColor by remember(wallpaperImage) { mutableStateOf<Color?>(null) }
    LaunchedEffect(wallpaperImage) {
        val image = wallpaperImage ?: return@LaunchedEffect
        wallpaperTopColor = withContext(Dispatchers.Default) {
            runCatching { image.asAndroidBitmap().extractTopBarBackgroundColor() }.getOrNull()
        }
    }

    val cutoutPadding = WindowInsets.displayCutout.asPaddingValues()
    val cutoutStart = cutoutPadding.calculateStartPadding(LayoutDirection.Ltr)
    val cutoutEnd = cutoutPadding.calculateEndPadding(LayoutDirection.Ltr)

    val contentStartInset = LocalRailContentInset.current() + cutoutStart

    val wallpaperBackdrop = rememberLayerBackdrop()

    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }

    val pagerHeaderScroll = remember(pagerState, pagerStates) {
        if (pagerState == null || pagerStates.isEmpty()) {
            null
        } else {
            derivedStateOf {
                val height = headerHeightPx.toFloat()
                interpolateOverPages(pagerState, pagerStates.lastIndex) { index ->
                    val state = pagerStates.getOrNull(index) ?: return@interpolateOverPages 0f
                    val first = state.layoutInfo.visibleItemsInfo.firstOrNull()
                    val raw = if (first == null || first.index > 0) {
                        height
                    } else {
                        -first.offset.toFloat()
                    }
                    raw.coerceIn(0f, height)
                }
            }
        }
    }

    val selectionTitleAlpha = remember { Animatable(0f) }

    val collapsedTitleAlpha = remember(listState, autoHideTitle, multiSelect, pagerState, pagerStates,
        pagerHeaderScroll, trackHeroTitle, heroTitleState, heroTitleFadeDistance) {
        derivedStateOf {
            val total = headerHeightPx.coerceAtLeast(1).toFloat()
            fun progressOf(state: LazyListState?): Float {
                if (state == null) return 0f
                val scrolled = if (state.firstVisibleItemIndex > 0) {
                    total
                } else {
                    state.firstVisibleItemScrollOffset.toFloat()
                }
                return (scrolled / (total * 0.7f)).coerceIn(0f, 1f)
            }
            when {
                !autoHideTitle -> 1f
                multiSelect || selectionTitleAlpha.value > 0f -> selectionTitleAlpha.value
                trackHeroTitle -> when {
                    listState.firstVisibleItemIndex > 0 -> 1f
                    !heroTitleState.titleBottomY.isFinite() || !heroTitleState.topBarBottomY.isFinite() -> 0f
                    else -> ((heroTitleState.topBarBottomY - heroTitleState.titleBottomY) / heroTitleFadeDistance)
                        .coerceIn(0f, 1f)
                }
                pagerHeaderScroll != null ->
                    (pagerHeaderScroll.value / (total * 0.8f)).coerceIn(0f, 1f)
                else -> progressOf(listState)
            }
        }
    }

    val pagerHeaderAlpha = remember(pagerHeaderScroll) {
        if (pagerHeaderScroll == null) {
            null
        } else {
            derivedStateOf {
                val total = headerHeightPx.coerceAtLeast(1).toFloat()
                val t = (pagerHeaderScroll.value / total - 0.62f) / 0.24f
                (1f - t).coerceIn(0f, 1f)
            }
        }
    }

    val pageScrolled by remember(pagerState, pagerStates, listState) {
        derivedStateOf {
            val state = pagerStates.getOrNull(pagerState?.currentPage ?: 0) ?: listState
            state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0
        }
    }

    val barTitle = when {
        !multiSelect -> title
        selectionCount > 0 -> "已选择 $selectionCount 项"
        else -> "请选择项目"
    }
    var shownTitle by remember { mutableStateOf(barTitle) }
    val titleSwap = remember { Animatable(1f) }
    var prevSelecting by remember { mutableStateOf(multiSelect) }
    LaunchedEffect(barTitle, multiSelect) {
        val selectionChanged = multiSelect != prevSelecting
        prevSelecting = multiSelect
        if (shownTitle == barTitle && !selectionChanged) return@LaunchedEffect
        if (selectionChanged && multiSelect) {
            selectionTitleAlpha.snapTo(0f)
            titleSwap.snapTo(1f)
            shownTitle = barTitle
            selectionTitleAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        } else if (selectionChanged) {
            val titleVisible = collapsedTitleAlpha.value > 0f || glassTabBar
            if (titleVisible) {
                titleSwap.animateTo(0f, tween(120, easing = FastOutSlowInEasing))
            }
            selectionTitleAlpha.snapTo(0f)

            shownTitle = barTitle
            if (titleVisible) {
                titleSwap.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
            } else {
                titleSwap.snapTo(1f)
            }
        } else {
            shownTitle = barTitle
        }
    }

    val bandStrength = rememberGlassTopBarBandStrength(
        scrollBehavior = scrollBehavior,
        expandable = !compactTitle && !isWideScreen,
        isContentScrolled = pageScrolled,
    )
    val artworkContrast = if (bleedHeader && trackHeroTitle) {
        rememberArtworkTopBarContrast(backdrop = heroTitleState.artwork, canConfirm = navigationIdle)
    } else null
    val statusBarHeight = if (LocalSystemBarsHidden.current) 0f else WindowInsets.statusBarsIgnoringVisibility.getTop(density).toFloat()
    val layoutDirection = LocalLayoutDirection.current
    val topBarInset = (if (LocalSystemBarsHidden.current) WindowInsets.captionBar
        else WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.captionBar)).getTop(density).toFloat()
    val horizontalInsets = (if (LocalSystemBarsHidden.current) WindowInsets.displayCutout
        else WindowInsets.displayCutout.union(WindowInsets.navigationBarsIgnoringVisibility)).asPaddingValues()
    val navigationLeadingInset = LocalRailContentInset.current() +
        horizontalInsets.calculateStartPadding(layoutDirection) + GlassTopAppBarDefaults.HorizontalPadding
    val artworkScrollOffset: () -> Float = remember(listState) {
        { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat()
            else Float.POSITIVE_INFINITY }
    }
    val scrollingAppearance = artworkContrast?.let {
        rememberScrollingArtworkTopBarAppearance(
            contrast = it,
            layout = ArtworkTopBarSampleLayout(
                statusBarHeight = statusBarHeight,
                topInset = topBarInset,
                leadingInset = with(density) { navigationLeadingInset.toPx() },
                buttonSize = with(density) { GlassTopAppBarDefaults.ButtonSize.toPx() },
                rowHeight = with(density) { TopAppBarDefaults.CollapsedHeight.toPx() },
                iconSize = with(density) { TopBarIconDefaults.Size.toPx() },
                bandOverhang = with(density) { GlassTopBarBandDefaults.Overhang.toPx() },
                rightToLeft = layoutDirection == LayoutDirection.Rtl,
            ),
            scrollOffset = artworkScrollOffset,
            bandStrength = bandStrength,
            advancedMaterial = advancedMaterial,
        )
    }
    if (scrollingAppearance != null) StatusBarIconAppearance(scrollingAppearance.lightIcons)
    else if (backgroundStatusBarStyle != null) StatusBarIconAppearance(backgroundStatusBarStyle.lightIcons)
    else if (surfaceAppearance != null) StatusBarIconAppearance(surfaceAppearance.lightIcons)
    val navigationAppearance = scrollingAppearance ?: backgroundContrast?.let {
        rememberArtworkNavigationButtonAppearance(
            contrast = it,
            topInset = topBarInset,
            leadingInset = with(density) { navigationLeadingInset.toPx() },
            buttonSize = with(density) { GlassTopAppBarDefaults.ButtonSize.toPx() },
            rowHeight = with(density) { TopAppBarDefaults.CollapsedHeight.toPx() },
            rightToLeft = layoutDirection == LayoutDirection.Rtl,
        )
    } ?: surfaceAppearance

    val wallpaperBackground = wallpaperTopColor?.let { lerp(it, Color.Black, wallpaperState.dim) }
    val navigationTint = if (adaptTopBarToBackground) {
        surfaceAppearance?.iconColor ?: backgroundStatusBarStyle?.let { ArtworkButtonAppearance(it.lightIcons).iconColor }
            ?: MiuixTheme.colorScheme.onSurface
    } else if (!hideWallpaper && wallpaperState.showing && wallpaperBackground != null) {
        topBarContentColor(wallpaperBackground)
    } else MiuixTheme.colorScheme.onSurface
    val navIcon: @Composable () -> Unit = {
        CompositionLocalProvider(LocalTopBarContentColor provides (navigationAppearance?.iconColor
            ?: if (adaptTopBarToBackground) navigationTint else null)) {
        TopBarSlotSwap(
            selecting = multiSelect,
            align = Alignment.CenterStart,
            normal = {
                TopBarSlotGlassButton(onClick = onBack, appearanceOverride = navigationAppearance) {
                    TopBarIcon(
                        symbol = MiuixIcons.Symbol.ChevronBackward,
                        contentDescription = "返回",
                        tint = navigationAppearance?.iconColor ?: MiuixTheme.colorScheme.onSurface,
                    )
                }
            },
            selectingContent = {
                TopBarSlotGlassButton(onClick = { (onExitMultiSelect ?: onBack)() }, appearanceOverride = navigationAppearance) {
                    TopBarIcon(
                        symbol = MiuixIcons.Symbol.Close1,
                        contentDescription = "退出多选",
                        tint = navigationAppearance?.iconColor ?: MiuixTheme.colorScheme.onSurface,
                    )
                }
            },
        )
        }
    }
    val barActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (endAction != null || endActionSelecting != null) {
            TopBarSlotSwap(
                selecting = multiSelect,
                align = Alignment.CenterEnd,
                normal = {
                    Box(
                        modifier = Modifier.widthIn(min = endActionWidth),
                        contentAlignment = Alignment.Center,
                    ) { endAction?.invoke() }
                },
                selectingContent = {
                    Box(
                        modifier = Modifier.widthIn(min = endActionWidth),
                        contentAlignment = Alignment.Center,
                    ) { endActionSelecting?.invoke() }
                },
            )
        }
    }

    val tabRowCollapse = remember(scrollBehavior, isWideScreen) {
        derivedStateOf {
            val state = scrollBehavior.state
            if (isWideScreen || state.heightOffsetLimit == 0f) {
                0f
            } else {
                state.collapsedFraction.coerceIn(0f, 1f)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().onGloballyPositioned { coordinates ->
            if (artworkContrast != null) {
                heroTitleState.artwork.pageCoordinates = coordinates
                val origin = coordinates.localToWindow(Offset.Zero)
                val end = coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                heroTitleState.artwork.pageBounds = Rect(origin, end)
            }
            if (backgroundContrast != null) {
                backgroundArtwork.pageCoordinates = coordinates
                backgroundArtwork.coverCoordinates = coordinates
                val origin = coordinates.localToWindow(Offset.Zero)
                val end = coordinates.localToWindow(Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
                backgroundArtwork.pageBounds = Rect(origin, end)
                backgroundArtwork.coverBounds = Rect(origin, end)
            }
        },
        contentWindowInsets = if (LocalSystemBarsHidden.current) WindowInsets.displayCutout
            else WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout),
        containerColor = if (
            !hideWallpaper && wallpaperState.showing
        ) {
            Color.Transparent
        } else {
            MiuixTheme.colorScheme.surface
        },
        topBar = {
            CompositionLocalProvider(LocalTopBarContentColor provides (scrollingAppearance?.iconColor ?: navigationTint),
                LocalArtworkTopBarContrast provides if (artworkContrast == null) backgroundContrast else null,
                LocalFixedTopBarButtonAppearance provides (scrollingAppearance ?: surfaceAppearance)) {
            Box {
            val tabCollapsed = if (glassTabBar) tabRowCollapse.value else 0f
            val tabTopPadding = 12.dp * (1f - tabCollapsed) + 6.dp * tabCollapsed
            val tabBottomPadding = 24.dp * (1f - tabCollapsed) + 12.dp * tabCollapsed
            GlassTopBarBandHost(
                backdrop = backdrop,
                advanced = advancedMaterial,
                strength = bandStrength,
                bottomContentHeight = if (glassTabBar) {
                    GlassTabRowDefaults.Height + tabTopPadding + tabBottomPadding
                } else {
                    null
                },
            ) {
                CompositionLocalProvider(LocalTabRowCollapse provides tabCollapsed) {
            if (glassTabBar) {
                StableTopAppBarInset {
                GlassTopAppBar(
                    title = shownTitle,
                    largeTitle = shownTitle,
                    contentModifier = Modifier
                        .stableTopAppBarHorizontalInsets()
                        .padding(start = LocalRailContentInset.current()),
                    subtitle = "",

                    expandable = !compactTitle && !isWideScreen,
                    defaultWindowInsetsPadding = false,
                    isContentScrolled = pageScrolled,
                    backdrop = backdrop,
                    progressiveBlur = false,
                    bandBrush = GlassTopBarBandDefaults.TransparentBrush,
                    bandOverhang = 0.dp,
                    scrollBehavior = scrollBehavior,
                    titleAlpha = {
                        titleSwap.value * if (multiSelect) selectionTitleAlpha.value else 1f
                    },
                    centerObstructionStart = railObstructionStart ?: Dp.Unspecified,
                    navigationIcon = navIcon,
                    actions = barActions,
                    bottomContent = topBarBottomContent,
                )
                }
            } else {
                StableTopAppBarInset {
                Box(Modifier.onGloballyPositioned { coordinates ->
                    if (trackHeroTitle) {
                        heroTitleState.topBarBottomY = coordinates.positionInRoot().y + coordinates.size.height
                    }
                }) {
                GlassTopAppBar(
                    title = shownTitle,
                    largeTitle = shownTitle,

                    contentModifier = Modifier
                        .stableTopAppBarHorizontalInsets()
                        .padding(start = LocalRailContentInset.current()),

                    subtitle = if (isWideScreen) "" else subtitle.orEmpty(),

                    expandable = !compactTitle && !isWideScreen,
                    defaultWindowInsetsPadding = false,
                    backdrop = backdrop,
                    progressiveBlur = false,
                    bandBrush = GlassTopBarBandDefaults.TransparentBrush,
                    bandOverhang = 0.dp,
                    scrollBehavior = scrollBehavior,

                    titleAlpha = {
                        titleSwap.value * if (isWideScreen && !autoHideTitleInWideScreen) {
                            1f
                        } else {
                            collapsedTitleAlpha.value
                        }
                    },

                    centerObstructionStart = railObstructionStart ?: Dp.Unspecified,
                    navigationIcon = navIcon,
                    actions = barActions,
                    bottomContent = topBarBottomContent,
                )
                }
                }
            }
            }
            }
            }
            }
        },
    ) { contentPadding ->
        val topBarHeightDp = contentPadding.calculateTopPadding()
        CompositionLocalProvider(LocalActiveBackdrop provides (activeBackdrop ?: wallpaperBackdrop)) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()

                        .layerBackdrop(backdrop),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(MiuixTheme.colorScheme.surface),
                    )
                    if (!hideWallpaper && wallpaperState.showing && fixedWallpaperBackdrop != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(wallpaperBackdrop)
                                .fixedWallpaperRegion(fixedWallpaperBackdrop),
                        )
                    } else if (!hideWallpaper) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(wallpaperBackdrop),
                        ) {
                            WallpaperBackground()
                        }
                    }
                    Box(Modifier.matchParentSize()) { background() }
                val listBody: @Composable () -> Unit = {
                    val pg = pagerState
                    val pages = pagerList
                    if (pg != null && pages != null) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            HorizontalPager(
                                state = pg,
                                modifier = Modifier.fillMaxSize(),

                                beyondViewportPageCount = 1,
                                userScrollEnabled = !multiSelect,
                            ) { page ->
                                val pageState = pagerStates.getOrNull(page) ?: listState
                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = pageState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .overScrollVertical(isEnabled = { overscrollEnabled },
                                                onOffsetChanged = { offset -> scrollBehavior.state.overscrollOffset = offset })

                                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                                            .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove),
                                        contentPadding = PaddingValues(
                                            bottom = secondaryBottomInset(),
                                        ),
                                        overscrollEffect = if (overscrollEnabled) rememberOverscrollEffect() else null,
                                    ) {
                                        item(key = "detail-header-space") {
                                            Spacer(Modifier.height(topBarHeightDp + headerHeightDp))
                                        }
                                        pages(this, page)
                                    }
                                    if (pagerPageOverlay != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(
                                                    top = topBarHeightDp + headerHeightDp,
                                                    bottom = 96.dp,
                                                ),
                                        ) {
                                            pagerPageOverlay.invoke(page)
                                        }
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = topBarHeightDp)
                                    .graphicsLayer {
                                        translationY = -(pagerHeaderScroll?.value ?: 0f)
                                        alpha = pagerHeaderAlpha?.value ?: 1f
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onSizeChanged { headerHeightPx = it.height },
                                ) {
                                    CompositionLocalProvider(LocalMusicHeroTitleState provides
                                        if (trackHeroTitle) heroTitleState else null) { header() }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .overScrollVertical(isEnabled = { overscrollEnabled },
                                    onOffsetChanged = { offset -> scrollBehavior.state.overscrollOffset = offset })
                                .nestedScroll(scrollBehavior.nestedScrollConnection)
                                .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove),
                            contentPadding = PaddingValues(
                                top = if (bleedHeader) 0.dp else topBarHeightDp,
                                bottom = secondaryBottomInset(),
                            ),
                            overscrollEffect = if (overscrollEnabled) rememberOverscrollEffect() else null,
                        ) {
                            item {
                                Box(Modifier.fillMaxWidth().onSizeChanged { headerHeightPx = it.height }) {
                                    CompositionLocalProvider(LocalMusicHeroTitleState provides
                                        if (trackHeroTitle) heroTitleState else null) { header() }
                                }
                            }
                            list()
                        }
                    }
                }

                val bodyContent = body
                val refresh = pullRefresh
                if (bodyContent != null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(start = contentStartInset, end = cutoutEnd)
                            .then(listModifier),
                    ) {
                        bodyContent(topBarHeightDp + 12.dp, scrollBehavior)
                    }
                } else if (refresh != null) {
                    PullToRefresh(
                        isRefreshing = refresh.isRefreshing,
                        onRefresh = refresh.onRefresh,
                        contentPadding = PaddingValues(top = topBarHeightDp + refresh.topInset),
                        refreshTexts = refresh.texts,
                        modifier = Modifier.fillMaxSize().padding(start = contentStartInset, end = cutoutEnd),
                    ) {
                        Box(Modifier.fillMaxSize().then(listModifier)) {
                            listBody()
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize().padding(start = contentStartInset, end = cutoutEnd).then(listModifier)) {
                        listBody()
                    }
                }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = contentStartInset, end = cutoutEnd)
                        .padding(
                            top = if (bleedHeader) headerHeightDp else topBarHeightDp + headerHeightDp,
                            bottom = 96.dp,
                        ),
                ) {
                    overlay()
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBack: () -> Unit,
    onOpenSearch: (List<Song>) -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit = {},
    onMore: (Song, Boolean) -> Unit,
    onSelectionChange: (SelectionBarState?) -> Unit = {},
    onExport: (() -> Unit)? = null,
    onBatchAddToPlaylist: (List<Song>) -> Unit = {},
    onBatchAddToQueue: (List<Song>) -> Unit = {},
) {
    val playlists by MusicLibrary.playlists.collectAsState()
    val playlist = playlists.firstOrNull { it.id == playlistId }
    val hiddenSongIds by HiddenLibrary.songIds.collectAsState()
    val hiddenFolderPaths by HiddenLibrary.folders.collectAsState()

    val songs = remember(playlist?.songs, hiddenSongIds, hiddenFolderPaths) {
        HiddenLibrary.visibleSongs(playlist?.songs.orEmpty(), hiddenSongIds, hiddenFolderPaths)
    }

    val listFade = rememberContentFade(songs)
    val shownSongs = listFade.shown
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val pickCover = rememberPlaylistCoverPick()
    val columns = songColumns()
    val cover = remember(playlist?.cover, songs) {
        playlist?.cover?.ifBlank { null }
            ?: songs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.SMALL.request) }?.ifBlank { null }
    }

    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multiSelect = selecting
    fun exitSelect() {
        selecting = false
        selectedIds = emptySet()
    }
    BackHandler(enabled = multiSelect) { exitSelect() }
    var confirmDelete by remember { mutableStateOf(false) }
    val allSelected = songs.isNotEmpty() && songs.all { it.id in selectedIds }
    fun toggleSelectAll() {
        selectedIds = if (allSelected) emptySet() else songs.map { it.id }.toSet()
    }
    LaunchedEffect(selectedIds, songs, selecting) {
        if (!selecting) {
            onSelectionChange(null)
            return@LaunchedEffect
        }
        val picked = songs.filter { it.id in selectedIds }
        val hasPicked = picked.isNotEmpty()
        onSelectionChange(
            SelectionBarState(
                count = picked.size,
                actions = listOf(
                    SelectionAction(
                        label = "添加到",
                        icon = MiuixIcons.Symbol.AddCircle.toImageVector(),
                        enabled = hasPicked,
                    ) { onBatchAddToPlaylist(picked) },
                    SelectionAction(
                        label = "加入队列",
                        icon = MiuixIcons.Symbol.Playlist.toImageVector(),
                        enabled = hasPicked,
                    ) {
                        onBatchAddToQueue(picked)
                        exitSelect()
                    },
                    SelectionAction(
                        label = "删除",
                        icon = MiuixIcons.Symbol.Delete.toImageVector(),
                        tint = scheme.error,
                        enabled = hasPicked,
                    ) { confirmDelete = true },
                ),
                selectAllAction = SelectionAction(
                    label = if (allSelected) "取消全选" else "全选",
                    icon = MiuixIcons.Symbol.SelectAll.toTopBarVector(),
                    tint = if (allSelected) scheme.primary else Color.Unspecified,
                ) { toggleSelectAll() },
                onExit = { exitSelect() },
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionChange(null) }
    }

    val listState = rememberLazyListState()
    var dragOrder by remember(shownSongs) { mutableStateOf<List<Song>?>(null) }
    val displaySongs = dragOrder ?: shownSongs
    val reorderState = rememberReorderableLazyListState(lazyListState = listState, onMove = { from: LazyListItemInfo, to: LazyListItemInfo ->
        val base = dragOrder ?: songs
        val fromIndex = from.index - DetailLeadingItemCount
        val toIndex = to.index - DetailLeadingItemCount
        if (fromIndex in base.indices && toIndex in base.indices && fromIndex != toIndex) {
            val next = base.toMutableList()
            next.add(toIndex, next.removeAt(fromIndex))
            dragOrder = next
        }
    })

    var confirmRemoveCover by remember { mutableStateOf(false) }
    val hasCustomCover = !playlist?.cover.isNullOrBlank()

    val topSelectAllAction: @Composable () -> Unit = {
        TopBarSlotGlassButton(
            onClick = { toggleSelectAll() },
        ) {
            TopBarIcon(
                symbol = MiuixIcons.Symbol.SelectAll,
                contentDescription = if (allSelected) "取消全选" else "全选",
                tint = (if (allSelected) scheme.primary else Color.Unspecified).takeOrElse { MiuixTheme.colorScheme.onSurface },
            )
        }
    }

    val endActionWidth = 44.dp

    val searchAction: @Composable () -> Unit = {
        TopBarSlotGlassButton(onClick = { onOpenSearch(songs) }) {
            TopBarIcon(
                symbol = MiuixIcons.Symbol.Search,
                contentDescription = "搜索歌单歌曲",
            )
        }
    }

    val menuAnchor = rememberGlassPopupAnchor()
    var menuExpanded by remember { mutableStateOf(false) }
    MusicDetailTheme(cover) { colors, detailBackdrop ->
        DetailPage(
            title = playlist?.name ?: "歌单",
            onBack = onBack,
            backdrop = backdrop,
            compactTitle = true,
            overscrollEnabled = false,
            bleedHeader = true,
            hideWallpaper = true,
            activeBackdrop = detailBackdrop,
            background = { MusicDetailBackground(colors.surface, detailBackdrop) },
            autoHideTitle = true,
            autoHideTitleInWideScreen = true,
            trackHeroTitle = true,
            listState = listState,

            listModifier = Modifier.contentFade(listFade),
            endAction = searchAction,
            endActionSelecting = topSelectAllAction,
            endActionWidth = endActionWidth,
            multiSelect = multiSelect,
            selectionCount = selectedIds.size,
            onExitMultiSelect = { exitSelect() },
            header = {
                MusicHeroHeader(
                    cover = cover, title = playlist?.name ?: "歌单", subtitle = "歌单", summary = "${songs.size} 首歌曲",
                    onPlay = { if (songs.isNotEmpty()) onPlay(songs, 0) },
                    onShuffle = { if (songs.isNotEmpty()) onShuffle(songs) },
                    actionIcon = MiuixIcons.Symbol.More.toImageVector(), actionDescription = "歌单操作",
                    onAction = { menuExpanded = true },
                    onCoverLongPress = { pickCover(playlistId) },
                    actionModifier = Modifier.glassPopupAnchor(menuAnchor, 24.dp, floating = true),
                    actionIconModifier = Modifier.glassPopupAnchorContent(menuAnchor),
                )
            },
        ) {
            if (shownSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 100.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LibraryEmptyState(
                            icon = MiuixIcons.Symbol.Music2.toImageVector(),
                            text = "歌单还没有歌曲",
                        )
                    }
                }
            } else {
                songRows(
                    songs = displaySongs,
                    columns = columns,
                    coverCorner = 8.dp,
                    multiSelect = multiSelect,
                    selectedIds = selectedIds,
                    onToggleSelect = { song ->
                        selectedIds = if (song.id in selectedIds) {
                            selectedIds - song.id
                        } else {
                            selectedIds + song.id
                        }
                    },
                    onPlayAt = { index -> onPlay(displaySongs, index) },
                    onMore = { song -> onMore(song, true) },
                    onLongPress = { song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selecting = true
                        selectedIds = selectedIds + song.id
                    },
                    reorderState = if (columns == 1) reorderState else null,
                    onReorderSettled = {
                        dragOrder?.let { MusicLibrary.applyPlaylistOrder(playlistId, it) }
                    },
                )
            }
        }

        GlassMenuSectionsPopup(
            expanded = menuExpanded, anchor = menuAnchor, backdrop = detailBackdrop,
            anchorContent = { Icon(MiuixIcons.Symbol.More.toImageVector(), "歌单操作", modifier = Modifier.size(24.dp), tint = colors.onSurface) },
            onDismiss = { menuExpanded = false },
            sections = listOf(GlassMenuSection(options = listOfNotNull(
                GlassMenuOption("更换封面") { pickCover(playlistId) },
                if (hasCustomCover) GlassMenuOption("清除封面") { confirmRemoveCover = true } else null,
                onExport?.let { export -> GlassMenuOption("导出歌单") { export() } },
            ))),
        )
    }

    ConfirmDialog(
        show = confirmDelete,
        title = "删除歌曲",
        summary = "是否删除这些歌曲？",
        onConfirm = {
            confirmDelete = false
            val targets = songs.filter { it.id in selectedIds }
            targets.forEach { MusicLibrary.removeSongFromPlaylist(playlistId, it.id) }
            exitSelect()
        },
        onDismiss = { confirmDelete = false },
        backdrop = rememberPopupBackdrop(),
    )

    ConfirmDialog(
        show = confirmRemoveCover,
        title = "删除歌单封面",
        summary = "确认移除歌单封面吗？移除后歌单封面将显示第一首歌曲的专辑封面",
        confirmText = "确定",
        onConfirm = {
            confirmRemoveCover = false
            val old = MusicLibrary.playlist(playlistId)?.cover.orEmpty()
            MusicLibrary.setPlaylistCover(playlistId, "")
            PlaylistCoverStore.delete(old)
            Toast.makeText(context, "已移除歌单封面", Toast.LENGTH_SHORT).show()
        },
        onDismiss = { confirmRemoveCover = false },
        backdrop = rememberPopupBackdrop(),
    )
}

@Composable
fun FolderSongsScreen(
    folderPath: String,
    folderName: String,
    isCloud: Boolean = false,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onMore: (Song) -> Unit,
    onSelectionChange: (SelectionBarState?) -> Unit = {},
    onBatchAddToPlaylist: (List<Song>) -> Unit = {},
    onBatchAddToQueue: (List<Song>) -> Unit = {},
    onRequestDelete: (List<Song>) -> Unit = {},
) {
    val localSongs by LocalLibrary.songs.collectAsState()
    val hiddenSongIds by HiddenLibrary.songIds.collectAsState()
    val hiddenFolderPaths by HiddenLibrary.folders.collectAsState()
    var cloudFolderSongs by remember { mutableStateOf(emptyList<Song>()) }
    val folderSongs = remember(localSongs, cloudFolderSongs, folderPath, isCloud, hiddenSongIds, hiddenFolderPaths) {
        val target = folderPath.trimEnd('/')
        if (isCloud) {
            cloudFolderSongs.filter { it.folderPath.trimEnd('/').equals(target, ignoreCase = true) }
        } else {
            localSongs.filter {
                it.folderPath.trimEnd('/').equals(target, ignoreCase = true) &&
                    !HiddenLibrary.isHidden(it, hiddenSongIds, hiddenFolderPaths)
            }
        }
    }
    LaunchedEffect(isCloud) {
        if (isCloud) cloudFolderSongs = WebDavApi.listSongs().getOrNull().orEmpty()
    }
    val folderSort by MusicLibrary.librarySort.collectAsState()
    val sortKey = folderSort.folder.key
    val sortDescending = folderSort.folder.descending

    val indexedSongs = remember(folderSongs, sortKey, sortDescending) {
        folderSongs.sortedForLibraryIndexed(sortKey, sortDescending)
    }
    val songs = indexedSongs.songs
    val isDownload = isDownloadFolder(folderPath)

    val listFade = rememberContentFade(songs)
    val shownSongs = listFade.shown
    val columns = songColumns()
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multiSelect = selecting
    fun exitSelect() {
        selecting = false
        selectedIds = emptySet()
    }
    BackHandler(enabled = multiSelect) { exitSelect() }
    var confirmHide by remember { mutableStateOf(false) }

    val allSelected = songs.isNotEmpty() && songs.all { it.id in selectedIds }
    fun toggleSelectAll() {
        selectedIds = if (allSelected) emptySet() else songs.map { it.id }.toSet()
    }

    LaunchedEffect(selectedIds, songs, selecting) {
        if (!selecting) {
            onSelectionChange(null)
            return@LaunchedEffect
        }
        val picked = songs.filter { it.id in selectedIds }
        val hasPicked = picked.isNotEmpty()
        onSelectionChange(
            SelectionBarState(
                count = picked.size,
                actions = listOf(
                    SelectionAction(
                        label = "添加到",
                        icon = MiuixIcons.Symbol.AddCircle.toImageVector(),
                        enabled = hasPicked,
                    ) { onBatchAddToPlaylist(picked) },
                    SelectionAction(
                        label = "加入队列",
                        icon = MiuixIcons.Symbol.Playlist.toImageVector(),
                        enabled = hasPicked,
                    ) {
                        onBatchAddToQueue(picked)
                        exitSelect()
                    },
                    *buildList {
                        if (!isCloud) {
                            add(
                                SelectionAction(
                                    label = "隐藏",
                                    icon = MiuixIcons.Symbol.Hide.toImageVector(),
                                    enabled = hasPicked,
                                ) {
                                    confirmHide = true
                                },
                            )
                            add(
                                SelectionAction(
                                    label = "删除",
                                    icon = MiuixIcons.Symbol.Delete.toImageVector(),
                                    tint = scheme.error,
                                    enabled = hasPicked,
                                ) {
                                    onRequestDelete(picked)
                                    exitSelect()
                                },
                            )
                        }
                    }.toTypedArray(),
                ),
                selectAllAction = SelectionAction(
                    label = if (allSelected) "取消全选" else "全选",
                    icon = MiuixIcons.Symbol.SelectAll.toTopBarVector(),
                    tint = if (allSelected) scheme.primary else Color.Unspecified,
                ) { toggleSelectAll() },
                onExit = { exitSelect() },
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionChange(null) }
    }

    val listState = rememberLazyListState()
    val sortAnchor = rememberGlassPopupAnchor()
    var sortExpanded by remember { mutableStateOf(false) }

    val showAlphabetIndex = columns == 1 &&
        !multiSelect &&
        songs.isNotEmpty() &&
        sortKey.hasAlphabetSections
    val alphabetSections = remember(sortDescending) {
        if (sortDescending) AlphabetSections.asReversed() else AlphabetSections
    }

    ConfirmDialog(
        show = confirmHide,
        title = "隐藏歌曲",
        summary = "是否要隐藏${selectedIds.size}首歌曲？",
        confirmText = "隐藏",
        onConfirm = {
            val picked = songs.filter { it.id in selectedIds }
            confirmHide = false
            exitSelect()
            HiddenLibrary.hideSongs(picked)
        },
        onDismiss = { confirmHide = false },
        backdrop = rememberPopupBackdrop(),
    )

    val sortAction: (@Composable () -> Unit)? = if (songs.isEmpty()) {
        null
    } else {
        {
            TopBarSlotGlassButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    sortExpanded = !sortExpanded
                },
                modifier = Modifier.glassPopupAnchor(
                    anchor = sortAnchor,
                    cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                    floating = true,
                ),
            ) {
                TopBarIcon(
                    symbol = MiuixIcons.Symbol.Tune,
                    contentDescription = "排序方式",
                    modifier = Modifier.glassPopupAnchorContent(sortAnchor),
                    tint = scheme.onSurface,
                )
            }
        }
    }

    DetailPage(
        title = folderName,
        onBack = onBack,
        backdrop = backdrop,
        compactTitle = true,
        autoHideTitle = true,
        autoHideTitleInWideScreen = true,
        listState = listState,
        listModifier = Modifier.contentFade(listFade),
        multiSelect = multiSelect,
        selectionCount = selectedIds.size,
        onExitMultiSelect = { exitSelect() },
        endAction = sortAction,
        endActionSelecting = {
            TopBarSlotGlassButton(
                onClick = { toggleSelectAll() },
            ) {
                TopBarIcon(
                    symbol = MiuixIcons.Symbol.SelectAll,
                    contentDescription = if (allSelected) "取消全选" else "全选",
                    tint = (if (allSelected) scheme.primary else Color.Unspecified)
                        .takeOrElse { scheme.onSurface },
                )
            }
        },
        overlay = {
            if (showAlphabetIndex) {
                AlphabetSideBar(
                    sectionIndexMap = indexedSongs.sectionIndexMap,
                    itemCount = shownSongs.size,
                    scrollStateKey = listState,
                    isAtTarget = { target ->
                        listState.firstVisibleItemIndex == target &&
                            listState.firstVisibleItemScrollOffset == 0
                    },
                    scrollToItem = { target -> listState.scrollToItem(target) },
                    sections = alphabetSections,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp),
                )
            }
        },
        header = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EmptyCoverCard(
                    icon = if (isDownload) {
                        MiuixIcons.Symbol.FileDownloads.toImageVector()
                    } else {
                        MiuixIcons.Symbol.FolderFill.toImageVector()
                    },
                    iconAlpha = 0.45f,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = folderName,
                    color = scheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${songs.size} 首歌曲",
                    color = scheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote1,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = folderPath,
                    color = scheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.footnote2,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(16.dp))
            }
        },
    ) {
        if (shownSongs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 100.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LibraryEmptyState(
                        icon = if (isDownload) {
                            MiuixIcons.Symbol.FileDownloads.toImageVector()
                        } else {
                            MiuixIcons.Symbol.FolderFill.toImageVector()
                        },
                        text = "文件夹里还没有歌曲",
                    )
                }
            }
        } else {
            songRows(
                songs = shownSongs,
                columns = columns,
                multiSelect = multiSelect,
                endInset = if (columns == 1) AlphabetSideBarWidth else 0.dp,
                selectedIds = selectedIds,
                onToggleSelect = { song ->
                    selectedIds = if (song.id in selectedIds) {
                        selectedIds - song.id
                    } else {
                        selectedIds + song.id
                    }
                },
                onPlayAt = { index -> onPlay(shownSongs, index) },
                onMore = { song -> onMore(song) },
                onLongPress = { song ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    selecting = true
                    selectedIds = selectedIds + song.id
                },
                showLocalBadge = false,
            )
        }
    }

    GlassMenuSectionsPopup(
        expanded = sortExpanded,
        anchor = sortAnchor,
        anchorContent = {
            TopBarIcon(
                symbol = MiuixIcons.Symbol.Tune,
                contentDescription = null,
                tint = scheme.onSurface,
            )
        },
        backdrop = backdrop,
        onDismiss = { sortExpanded = false },
        sections = listOf(
            GlassMenuSection(
                options = LibrarySortKey.values().map { key ->
                    GlassMenuOption(
                        label = key.label,
                        selected = key == sortKey,
                    ) {
                        MusicLibrary.setLibrarySort(
                            target = LibrarySortTarget.FOLDER,
                            key = key,
                            descending = sortDescending,
                        )
                    }
                },
            ),
            GlassMenuSection(
                options = listOf(
                    GlassMenuOption(
                        label = "倒序",
                        selected = sortDescending,
                    ) {
                        MusicLibrary.setLibrarySort(
                            target = LibrarySortTarget.FOLDER,
                            key = sortKey,
                            descending = !sortDescending,
                        )
                    },
                ),
            ),
        ),
    )
}

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenSearch: (List<Song>) -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit = {},
    onMore: (Song) -> Unit,
    onSelectionChange: (SelectionBarState?) -> Unit = {},
    onBatchAddToPlaylist: (List<Song>) -> Unit = {},
    onBatchAddToQueue: (List<Song>) -> Unit = {},
) {
    val favorites by MusicLibrary.favorites.collectAsState()
    val hiddenSongIds by HiddenLibrary.songIds.collectAsState()
    val hiddenFolderPaths by HiddenLibrary.folders.collectAsState()

    val songs = remember(favorites, hiddenSongIds, hiddenFolderPaths) {
        HiddenLibrary.visibleSongs(favorites, hiddenSongIds, hiddenFolderPaths)
    }

    val listFade = rememberContentFade(songs)
    val shownSongs = listFade.shown
    val favoriteColumns = songColumns()
    val customCover by MusicLibrary.favoritesCover.collectAsState()
    val cover = remember(customCover, songs) {
        customCover.ifBlank { null }
            ?: songs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.LARGE.request) }?.ifBlank { null }
    }
    val pickCover = rememberPlaylistCoverPick()
    val menuAnchor = rememberGlassPopupAnchor()
    var menuExpanded by remember { mutableStateOf(false) }
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current

    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val multiSelect = selecting
    fun exitSelect() {
        selecting = false
        selectedIds = emptySet()
    }
    BackHandler(enabled = multiSelect) { exitSelect() }

    val allSelected = songs.isNotEmpty() && songs.all { it.id in selectedIds }
    fun toggleSelectAll() {
        selectedIds = if (allSelected) emptySet() else songs.map { it.id }.toSet()
    }

    var confirmUnfavorite by remember { mutableStateOf(false) }
    LaunchedEffect(selectedIds, songs, selecting) {
        if (!selecting) {
            onSelectionChange(null)
            return@LaunchedEffect
        }
        val picked = songs.filter { it.id in selectedIds }
        val hasPicked = picked.isNotEmpty()
        onSelectionChange(
            SelectionBarState(
                count = picked.size,
                actions = listOf(
                    SelectionAction(
                        label = "添加到",
                        icon = MiuixIcons.Symbol.AddCircle.toImageVector(),
                        enabled = hasPicked,
                    ) { onBatchAddToPlaylist(picked) },
                    SelectionAction(
                        label = "加入队列",
                        icon = MiuixIcons.Symbol.Playlist.toImageVector(),
                        enabled = hasPicked,
                    ) {
                        onBatchAddToQueue(picked)
                        exitSelect()
                    },
                    SelectionAction(
                        label = "删除",
                        icon = MiuixIcons.Symbol.Delete.toImageVector(),
                        tint = scheme.error,
                        enabled = hasPicked,
                    ) { confirmUnfavorite = true },
                ),
                selectAllAction = SelectionAction(
                    label = if (allSelected) "取消全选" else "全选",
                    icon = MiuixIcons.Symbol.SelectAll.toTopBarVector(),
                    tint = if (allSelected) scheme.primary else Color.Unspecified,
                ) { toggleSelectAll() },
                onExit = { exitSelect() },
            )
        )
    }
    DisposableEffect(Unit) {
        onDispose { onSelectionChange(null) }
    }

    val listState = rememberLazyListState()
    var dragOrder by remember(shownSongs) { mutableStateOf<List<Song>?>(null) }
    val displaySongs = dragOrder ?: shownSongs
    val reorderState = rememberReorderableLazyListState(lazyListState = listState, onMove = { from: LazyListItemInfo, to: LazyListItemInfo ->
        val base = dragOrder ?: songs
        val fromIndex = from.index - DetailLeadingItemCount
        val toIndex = to.index - DetailLeadingItemCount
        if (fromIndex in base.indices && toIndex in base.indices && fromIndex != toIndex) {
            val next = base.toMutableList()
            next.add(toIndex, next.removeAt(fromIndex))
            dragOrder = next
        }
    })

    val endActionWidth = 44.dp
    val searchAction: @Composable () -> Unit = {
        TopBarSlotGlassButton(onClick = { onOpenSearch(songs) }) {
            TopBarIcon(
                symbol = MiuixIcons.Symbol.Search,
                contentDescription = "搜索收藏歌曲",
            )
        }
    }

    MusicDetailTheme(cover) { colors, detailBackdrop ->
        DetailPage(
            title = "最爱歌曲",
            onBack = onBack,
            backdrop = backdrop,
            compactTitle = true,
            overscrollEnabled = false,
            autoHideTitle = true,
            autoHideTitleInWideScreen = true,
            bleedHeader = true,
            trackHeroTitle = true,
            hideWallpaper = true,
            activeBackdrop = detailBackdrop,
            background = { MusicDetailBackground(colors.surface, detailBackdrop) },
            multiSelect = multiSelect,
            selectionCount = selectedIds.size,
            onExitMultiSelect = { exitSelect() },
            listState = listState,

            listModifier = Modifier.contentFade(listFade),
            endAction = searchAction,
            endActionWidth = endActionWidth,
            endActionSelecting = {
                TopBarSlotGlassButton(
                    onClick = { toggleSelectAll() },
                ) {
                    TopBarIcon(
                        symbol = MiuixIcons.Symbol.SelectAll,
                        contentDescription = if (allSelected) "取消全选" else "全选",
                        tint = (if (allSelected) scheme.primary else Color.Unspecified)
                            .takeOrElse { scheme.onSurface },
                    )
                }
            },
            header = {
                MusicHeroHeader(cover = cover, title = "最爱歌曲", subtitle = "歌单", summary = "${songs.size} 首歌曲",
                    onPlay = { if (songs.isNotEmpty()) onPlay(songs, 0) },
                    onShuffle = { if (songs.isNotEmpty()) onShuffle(songs) },
                    actionIcon = MiuixIcons.Symbol.More.toImageVector(), actionDescription = "歌单操作",
                    onAction = { menuExpanded = true }, onCoverLongPress = { pickCover(FavoritesPlaylistId) },
                    actionModifier = Modifier.glassPopupAnchor(menuAnchor, 24.dp, floating = true),
                    actionIconModifier = Modifier.glassPopupAnchorContent(menuAnchor))
            },
        ) {
            if (shownSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 100.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LibraryEmptyState(
                            icon = MiuixIcons.Symbol.FavoritesFill.toImageVector(),
                            text = "暂无收藏的歌曲",
                        )
                    }
                }
            } else {
                songRows(
                    songs = displaySongs,
                    columns = favoriteColumns,
                    coverCorner = 8.dp,
                    multiSelect = multiSelect,
                    selectedIds = selectedIds,
                    onToggleSelect = { song ->
                        selectedIds = if (song.id in selectedIds) {
                            selectedIds - song.id
                        } else {
                            selectedIds + song.id
                        }
                    },
                    onPlayAt = { index -> onPlay(displaySongs, index) },
                    onMore = { song -> onMore(song) },
                    onLongPress = { song ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selecting = true
                        selectedIds = selectedIds + song.id
                    },
                    reorderState = if (favoriteColumns == 1) reorderState else null,
                    onReorderSettled = {
                        dragOrder?.let { MusicLibrary.applyFavoriteOrder(it) }
                    },
                )
            }
        }

        GlassMenuSectionsPopup(expanded = menuExpanded, anchor = menuAnchor, backdrop = detailBackdrop,
            anchorContent = { Icon(MiuixIcons.Symbol.More.toImageVector(), "歌单操作", modifier = Modifier.size(24.dp), tint = colors.onSurface) },
            onDismiss = { menuExpanded = false }, sections = listOf(GlassMenuSection(options = listOfNotNull(
                GlassMenuOption("更换封面") { pickCover(FavoritesPlaylistId) },
                if (customCover.isNotBlank()) GlassMenuOption("清除封面") {
                    MusicLibrary.setPlaylistCover(FavoritesPlaylistId, "")
                    PlaylistCoverStore.delete(customCover)
                } else null,
            ))))
    }

    ConfirmDialog(
        show = confirmUnfavorite,
        title = "取消收藏",
        summary = "是否取消收藏这些歌曲？",
        confirmText = "取消收藏",
        onConfirm = {
            confirmUnfavorite = false
            val targets = songs.filter { it.id in selectedIds }
            targets.forEach { MusicLibrary.removeFavorite(it.id) }
            exitSelect()
        },
        onDismiss = { confirmUnfavorite = false },
        backdrop = rememberPopupBackdrop(),
    )
}

private fun LazyListScope.songRows(
    songs: List<Song>,
    columns: Int,
    multiSelect: Boolean,

    endInset: Dp = 0.dp,
    selectedIds: Set<String>,
    onToggleSelect: (Song) -> Unit,
    onPlayAt: (Int) -> Unit,
    onMore: (Song) -> Unit,
    onLongPress: (Song) -> Unit,

    reorderState: ReorderableLazyListState? = null,
    onReorderSettled: () -> Unit = {},

    showLocalBadge: Boolean = true,
    coverCorner: Dp = 24.dp,
) {
    if (columns > 1) {
        itemsIndexed(
            songs.chunked(columns),
            key = { _, group -> group.first().id },
        ) { groupIndex, group ->
            SongPairRow(
                pair = group,
                startIndex = groupIndex * columns,
                columns = columns,
            ) { index, song ->
                TrackRow(
                    song = song,
                    highlightCurrentSong = true,
                    coverCorner = coverCorner,
                    onClick = { if (multiSelect) onToggleSelect(song) else onPlayAt(index) },
                    onMore = { onMore(song) },
                    selectionMode = multiSelect,
                    selected = song.id in selectedIds,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    onLongPress = if (multiSelect) null else ({ onLongPress(song) }),
                    showLocalBadge = showLocalBadge,
                )
            }
        }
    } else {
        itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
            val row: @Composable (Modifier) -> Unit = { rowModifier ->
                TrackRow(
                    song = song,
                    modifier = rowModifier,
                    highlightCurrentSong = true,
                    coverCorner = coverCorner,
                    onClick = { if (multiSelect) onToggleSelect(song) else onPlayAt(index) },
                    onMore = { onMore(song) },
                    selectionMode = multiSelect,
                    selected = song.id in selectedIds,
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = endInset, bottom = 8.dp),
                    onLongPress = if (multiSelect) null else ({ onLongPress(song) }),
                    showLocalBadge = showLocalBadge,
                )
            }
            if (reorderState != null) {
                ReorderableItem(state = reorderState, key = song.id) {
                    row(
                        Modifier.longPressDraggableHandle(
                            enabled = multiSelect,
                            onDragStopped = onReorderSettled,
                        ),
                    )
                }
            } else {
                row(Modifier)
            }
        }
    }
}

@Composable
fun AlbumScreen(
    albumName: String,
    artistName: String,
    albumId: String = "",
    pluginId: String = "",
    albumMid: String = "",
    librarySongs: List<Song> = emptyList(),
    collectedAlbum: SavedAlbum? = null,
    initialCover: String = "",
    localOnly: Boolean = false,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit = {},
    onMore: (Song) -> Unit,
    onOpenArtist: (String) -> Unit = {},
) {
    val columns = songColumns()
    val savedAlbums by MusicLibrary.savedAlbums.collectAsState()
    // A retained source keeps a stable navigation key; seed each new visit from current data.
    val sourceAlbum = remember(collectedAlbum?.key) {
        savedAlbums.firstOrNull { it.key == collectedAlbum?.key } ?: collectedAlbum
    }
    val localCollection = localOnly || sourceAlbum?.key?.startsWith("local:") == true ||
        (sourceAlbum?.songs ?: librarySongs).let { it.isNotEmpty() && it.all { song -> song.isLocal && !song.isCloud } }
    val cloudCollection = sourceAlbum?.key?.startsWith("cloud:") == true ||
        (sourceAlbum?.songs ?: librarySongs).let { it.isNotEmpty() && it.all(Song::isCloud) }
    val fileCollection = localCollection || cloudCollection
    val effectivePluginId = remember(pluginId, sourceAlbum, localCollection, cloudCollection) {
        if (localCollection) "local" else if (cloudCollection) "cloud" else sourceAlbum?.pluginId ?: pluginId
    }
    var songs by remember { mutableStateOf(sourceAlbum?.songs ?: librarySongs) }
    var loading by remember { mutableStateOf(sourceAlbum?.songs.isNullOrEmpty() && librarySongs.isEmpty()) }
    var failure by remember { mutableStateOf<StreamApi.AlbumFailure?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var cover by remember { mutableStateOf(sourceAlbum?.cover?.ifBlank { null } ?: initialCover.ifBlank { null }) }
    var albumTitle by remember { mutableStateOf(sourceAlbum?.name ?: albumName) }
    var albumArtist by remember { mutableStateOf(sourceAlbum?.artist ?: artistName) }
    var resolvedAlbumId by remember { mutableStateOf(sourceAlbum?.albumId ?: albumId) }
    var resolvedAlbumMid by remember { mutableStateOf(sourceAlbum?.albumMid ?: albumMid) }
    var resolvedPluginId by remember { mutableStateOf(effectivePluginId) }
    var publishDate by remember { mutableStateOf(sourceAlbum?.publishDate.orEmpty()) }
    var description by remember { mutableStateOf(sourceAlbum?.description.orEmpty()) }
    var showAlbumInfo by remember { mutableStateOf(false) }
    var showAlbumArtists by remember { mutableStateOf(false) }
    val albumArtists = remember(fileCollection, songs) {
        if (fileCollection) LibraryCollections.albumArtists(songs) else emptyList()
    }
    val albumArtistSong = remember(fileCollection, songs, albumArtists) {
        if (fileCollection && albumArtists.isNotEmpty()) {
            songs.firstOrNull()?.copy(artists = albumArtists, artistIds = emptyList())
        } else null
    }
    LaunchedEffect(albumId, albumMid, effectivePluginId, albumName, artistName, librarySongs, sourceAlbum, reload) {
        failure = null
        if (fileCollection) {
            songs = sourceAlbum?.songs ?: librarySongs
            albumArtist = LibraryCollections.albumArtists(songs).joinToString(" / ").ifBlank { "未知艺人" }
            cover = sourceAlbum?.cover?.ifBlank { null } ?: initialCover.ifBlank { null }
                ?: songs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.LARGE.request) }?.ifBlank { null }
            loading = false
            return@LaunchedEffect
        }
        if (sourceAlbum != null && sourceAlbum.songs.isNotEmpty()) {
            loading = false
            return@LaunchedEffect
        }
        if (librarySongs.isNotEmpty()) {
            cover = initialCover.ifBlank { null }
                ?: librarySongs.firstOrNull()?.let { StreamApi.coverUrl(it, CoverSize.LARGE.request) }?.ifBlank { null }
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val result = runCatchingCancellable {
            StreamApi.albumInfo(sourceAlbum?.albumId ?: albumId, effectivePluginId,
                sourceAlbum?.albumMid ?: albumMid, sourceAlbum?.name ?: albumName, sourceAlbum?.artist ?: artistName)
        }.getOrNull() ?: StreamApi.AlbumResult.Unavailable(StreamApi.AlbumFailure.LOAD_FAILED)
        if (result is StreamApi.AlbumResult.Success) {
            val info = result.info
            songs = info.songs
            albumTitle = info.name.ifBlank { albumName }
            albumArtist = info.artist.ifBlank { artistName }
            cover = CoverResolver.forUrl(info.cover, CoverResolver.DETAIL).ifBlank { cover }
            resolvedAlbumId = info.id
            resolvedAlbumMid = info.mid
            resolvedPluginId = info.pluginId
            publishDate = info.publishDate
            description = info.description
        } else if (result is StreamApi.AlbumResult.Unavailable) failure = result.reason
        loading = false
    }
    val candidateKey = remember(sourceAlbum?.key, fileCollection, cloudCollection, songs, albumTitle, albumArtist,
        resolvedAlbumId, resolvedAlbumMid, resolvedPluginId) { sourceAlbum?.key ?: if (fileCollection) {
        (if (cloudCollection) "cloud:" else "local:") + (songs.firstOrNull()?.let { moe.melody.music.music.LibraryCollections.albumFor(it, songs).key }
            ?: "$albumTitle\u0000$albumArtist")
    } else savedAlbumKey(resolvedAlbumId, resolvedAlbumMid, albumTitle, albumArtist, resolvedPluginId) }
    val storedAlbum = savedAlbums.firstOrNull {
        it.key == candidateKey || (!fileCollection && it.pluginId == resolvedPluginId &&
            (it.albumId.isBlank() || resolvedAlbumId.isBlank()) &&
            it.name.equals(albumTitle, ignoreCase = true) && it.artist.equals(albumArtist, ignoreCase = true))
    }
    val album = SavedAlbum(
        key = storedAlbum?.key ?: candidateKey,
        name = albumTitle, artist = albumArtist, cover = cover.orEmpty(),
        albumId = resolvedAlbumId, albumMid = resolvedAlbumMid, pluginId = resolvedPluginId,
        songs = songs, publishDate = publishDate, description = description,
    )
    val isSaved = savedAlbums.any { it.key == album.key }
    LaunchedEffect(album, isSaved, loading) {
        if (isSaved && !loading && album.songs.isNotEmpty()) MusicLibrary.updateSavedAlbum(album)
    }
    MusicDetailTheme(cover) { colors, detailBackdrop ->
        DetailPage(
            title = albumTitle, onBack = onBack, backdrop = backdrop,
            compactTitle = true, bleedHeader = true, autoHideTitle = true, autoHideTitleInWideScreen = true,
            overscrollEnabled = false,
            trackHeroTitle = true,
            hideWallpaper = true, activeBackdrop = detailBackdrop,
            background = { MusicDetailBackground(colors.surface, detailBackdrop) },
            header = {
                MusicHeroHeader(
                    cover = cover, title = albumTitle, subtitle = albumArtist,
                    summary = if (loading) "正在加载" else failure?.message
                        ?: ("${songs.size} 首歌曲" + if (publishDate.isNotBlank()) " · $publishDate" else ""),
                    onPlay = { if (songs.isNotEmpty()) onPlay(songs, 0) },
                    onShuffle = { if (songs.isNotEmpty()) onShuffle(songs) },
                    actionIcon = if (isSaved) ImageVector.vectorResource(moe.melody.music.R.drawable.ic_collection_check)
                        else MiuixIcons.Symbol.Add.toImageVector(),
                    actionDescription = if (isSaved) "取消收藏专辑" else "收藏专辑",
                    onAction = { MusicLibrary.toggleSavedAlbum(album) }, selected = isSaved,
                    selectedActionColor = colors.primary,
                    actionEnabled = isSaved || (!loading && failure == null && albumTitle.isNotBlank()), description = description,
                    onInfo = { showAlbumInfo = true },
                    loading = loading,
                    artists = if (fileCollection) albumArtists else null,
                    onArtistsClick = if (albumArtistSong != null) ({ showAlbumArtists = true }) else null,
                )
            },
        ) {
            val pendingTracks = loading && songs.isEmpty()
            val groups = songs.chunked(columns)
            if (!loading && songs.isEmpty()) item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyHint(failure?.message ?: "暂无歌曲")
                    if (failure?.retryable == true) {
                        top.yukonga.miuix.kmp.basic.TextButton("重试", onClick = { reload++ })
                    }
                }
            }
            items(count = if (pendingTracks) 4 else groups.size, key = { "album-tracks:$it" }) { groupIndex ->
                Column {
                    androidx.compose.animation.Crossfade(targetState = pendingTracks,
                        animationSpec = tween(280), label = "albumTrackRow") { pending ->
                    if (pending) MusicTrackRowSkeleton(columns, groupIndex, titleOnly = true)
                    else SongPairRow(pair = groups.getOrNull(groupIndex).orEmpty(),
                        startIndex = groupIndex * columns, columns = columns) { index, song ->
                        TrackRow(song = song, onClick = { onPlay(songs, index) }, onMore = { onMore(song) },
                            highlightCurrentSong = true, showCover = false, trackNumber = index + 1,
                            showSubtitle = false, showTrackDuration = false,
                            contentPadding = musicAlbumTrackPadding(columns))
                    }
                    }
                    top.yukonga.miuix.kmp.basic.HorizontalDivider(modifier = Modifier.padding(horizontal = MusicDetailContentInset))
                }
            }
        }
        AlbumWikiSheet(visible = showAlbumInfo, onDismiss = { showAlbumInfo = false }, text = description)
        ArtistPickerSheet(
            song = if (showAlbumArtists) albumArtistSong else null,
            onDismiss = { showAlbumArtists = false },
            onPick = { name, _ -> onOpenArtist(name) },
            backdrop = detailBackdrop,
            title = "专辑艺人",
        )
    }
}

@Composable
internal fun AlbumWikiSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    text: String,
    title: String = "专辑简介",
) {
    val scheme = MiuixTheme.colorScheme
    HyperSheet(visible = visible, onDismiss = onDismiss, innerScroll = true) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val bottomInset = LocalSheetContentBottomInset.current
            val sheetMaxHeight = (maxHeight - 58.dp - bottomInset).coerceAtLeast(180.dp)
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = bottomInset)) {
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp)) {
                    Text(
                        text = title,
                        modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                        color = scheme.onSurface,
                        fontSize = MiuixTheme.textStyles.title4.fontSize,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(scheme.surfaceContainer.copy(alpha = SheetCardAlpha), RoundedCornerShape(20.dp))
                        .heightIn(max = sheetMaxHeight)
                        .overScrollVertical()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = text,
                        color = scheme.onSurfaceSecondary,
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmptyCoverCard(
    icon: ImageVector,
    iconAlpha: Float,
) {
    val shape = rememberSquircleShape(18.dp)
    Card(
        cornerRadius = 18.dp,
        modifier = Modifier.size(96.dp).cardGlass(shape),
        insideMargin = PaddingValues(0.dp),
        colors = cardGlassColors(),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Image(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(46.dp),
                colorFilter = ColorFilter.tint(
                    MiuixTheme.colorScheme.onSurfaceSecondary.copy(alpha = iconAlpha)
                ),
            )
        }
    }
}

internal suspend fun saveOnlinePlaylistToLibrary(
    name: String,
    songs: List<Song>,
    coverUrl: String = "",
): Boolean {
    if (songs.isEmpty()) return false
    val playlist = MusicLibrary.createPlaylist(name.ifBlank { "在线歌单" })
    MusicLibrary.addSongsToPlaylist(playlist.id, songs)
    if (coverUrl.isNotBlank()) {
        PlaylistCoverStore.importFromUrl(playlist.id, coverUrl)?.let { path ->
            MusicLibrary.setPlaylistCover(playlist.id, path)
        }
    }
    return true
}

internal suspend fun addOnlinePlaylistToLibrary(
    playlistId: String,
    fallbackName: String,
    fallbackCover: String = "",
): Boolean {
    val info = runCatchingCancellable { StreamApi.playlistTracks(playlistId) }
        .getOrDefault(StreamApi.OnlinePlaylistInfo("", "", emptyList()))
    return saveOnlinePlaylistToLibrary(
        name = info.name.ifBlank { fallbackName },
        songs = info.songs,
        coverUrl = info.cover.ifBlank { fallbackCover },
    )
}

@Composable
fun OnlinePlaylistScreen(
    playlistId: String,
    playlistName: String,
    initialCover: String = "",
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onPlay: (List<Song>, Int) -> Unit,
    onShuffle: (List<Song>) -> Unit = {},
    onMore: (Song) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    var name by remember(playlistId) { mutableStateOf(playlistName) }
    var songs by remember(playlistId) { mutableStateOf<List<Song>>(emptyList()) }
    var cover by remember(playlistId) { mutableStateOf(initialCover) }
    var loading by remember(playlistId) { mutableStateOf(true) }
    var adding by remember(playlistId) { mutableStateOf(false) }
    var added by remember(playlistId) { mutableStateOf(false) }
    val columns = songColumns()

    LaunchedEffect(playlistId) {
        loading = true
        val info = runCatchingCancellable { StreamApi.playlistTracks(playlistId) }
            .getOrDefault(StreamApi.OnlinePlaylistInfo("", "", emptyList()))
        if (info.name.isNotBlank()) name = info.name
        if (info.cover.isNotBlank()) cover = info.cover
        songs = info.songs
        loading = false
    }

    val coverUrl = remember(cover) {
        StreamApi.sizedCover(cover, CoverSize.LARGE.request).ifBlank { null }
    }

    fun addToLibrary() {
        if (adding) return
        adding = true
        scope.launch {
            val ok = if (songs.isNotEmpty()) {
                saveOnlinePlaylistToLibrary(name, songs, cover)
            } else {
                addOnlinePlaylistToLibrary(playlistId, name, cover)
            }
            adding = false
            added = ok
            Toast.makeText(
                context,
                if (ok) "已添加该歌单" else "添加失败，请重试",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    MusicDetailTheme(coverUrl) { colors, detailBackdrop ->
        DetailPage(
            title = name,
            onBack = onBack,
            backdrop = backdrop,
            compactTitle = true,
            overscrollEnabled = false,
            bleedHeader = true,
            hideWallpaper = true,
            activeBackdrop = detailBackdrop,
            background = { MusicDetailBackground(colors.surface, detailBackdrop) },
            autoHideTitle = true,
            autoHideTitleInWideScreen = true,
            trackHeroTitle = true,
            listState = listState,
            endAction = null,
            header = {
                MusicHeroHeader(
                    cover = coverUrl, title = name, subtitle = "歌单",
                    summary = if (loading) "正在加载" else "${songs.size} 首歌曲",
                    onPlay = { if (songs.isNotEmpty()) onPlay(songs, 0) },
                    onShuffle = { if (songs.isNotEmpty()) onShuffle(songs) },
                    actionIcon = (if (added) MiuixIcons.Symbol.FavoritesFill else MiuixIcons.Symbol.Add).toImageVector(),
                    actionDescription = if (added) "已添加歌单" else "添加歌单", onAction = { addToLibrary() },
                    selected = added, actionEnabled = !added && !adding && !loading && songs.isNotEmpty(),
                    loading = loading,
                )
            },
        ) {
            if (songs.isEmpty()) {
                if (loading) item(key = "playlist-loading-skeleton") { MusicTrackListSkeleton(columns) }
                else item { EmptyHint("歌单没有歌曲") }
            } else {
                itemsIndexed(
                    songs.chunked(columns),
                    key = { _, group -> group.first().id },
                ) { groupIndex, group ->
                    SongPairRow(
                        pair = group,
                        startIndex = groupIndex * columns,
                        columns = columns,
                    ) { index, song ->
                        TrackRow(
                            song = song,
                            onClick = { onPlay(songs, index) },
                            onMore = { onMore(song) },
                            highlightCurrentSong = true,
                            forceSourceTag = true,
                            coverCorner = 8.dp,
                            contentPadding = if (columns == 2) {
                                PaddingValues(vertical = 8.dp)
                            } else {
                                PaddingValues(start = 16.dp, top = 8.dp, end = 0.dp, bottom = 8.dp)
                            },
                        )
                    }
                }
            }
        }
    }
}
