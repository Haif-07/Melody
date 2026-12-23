package moe.melody.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.CoverOverrideStore
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.Song
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val AlbumShelfCoverCorner = 12.dp
private val AlbumShelfSnapSpec = spring<Float>(dampingRatio = 0.95f, stiffness = 700f)
private const val AlbumShelfDragFactor = 0.88f
private const val AlbumShelfFlingVelocityFactor = 0.55f

private fun shelfRubberBand(pull: Float, limit: Float): Float =
    sign(pull) * limit * (1f - 1f / (1f + 0.55f * abs(pull) / limit))

@Composable
internal fun LibraryAlbumShelf(
    albums: List<SavedAlbum>,
    onOpen: (SavedAlbum) -> Unit,
    contentStartInset: Dp,
    contentEndInset: Dp,
    active: Boolean = true,
    maxCoverSize: Dp = 240.dp,
    coverWidthFraction: Float? = null,
    immersive: Boolean = false,
    expandedAlbumKey: String? = null,
    modifier: Modifier = Modifier,
    onFocusedAlbumChange: (SavedAlbum) -> Unit = {},
    initialAlbumKey: String? = null,
) {
    if (albums.isEmpty()) return
    val initialKey = rememberSaveable(initialAlbumKey) {
        initialAlbumKey?.takeIf { key -> albums.any { it.key == key } } ?: albums.random().key
    }
    val initialIndex = albums.indexOfFirst { it.key == initialKey }.coerceAtLeast(0)
    // Keep one position object so scrolling, snapping and hit testing all read
    // the same state when a new entry selects a different initial album.
    val position = rememberSaveable { mutableFloatStateOf(initialIndex.toFloat()) }
    var focusedAlbumKey by rememberSaveable { mutableStateOf(initialKey) }
    var appliedInitialKey by rememberSaveable { mutableStateOf(initialAlbumKey) }
    val albumKeys = remember(albums) { albums.map { it.key } }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val center by remember(position, albums.size) {
        derivedStateOf { position.floatValue.roundToInt().coerceIn(albums.indices) }
    }
    var retainedExpandedKey by remember { mutableStateOf(expandedAlbumKey) }
    LaunchedEffect(expandedAlbumKey) {
        if (expandedAlbumKey != null) retainedExpandedKey = expandedAlbumKey
    }
    val expansion by animateFloatAsState(
        targetValue = if (expandedAlbumKey != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 260f),
        label = "albumShelfExpansion",
    )
    val expandedIndex = albums.indexOfFirst { it.key == (expandedAlbumKey ?: retainedExpandedKey) }
    val selected = albums[if (expandedAlbumKey != null && expandedIndex >= 0) expandedIndex else center]
    val focusedCallback = rememberUpdatedState(onFocusedAlbumChange)
    LaunchedEffect(selected) { focusedCallback.value(selected) }
    val playback = if (immersive) {
        val value by remember {
            PlaybackController.state.map { it.song to it.isPlaying }.distinctUntilChanged()
        }.collectAsState(initial = remember { PlaybackController.state.value.let { it.song to it.isPlaying } })
        value
    } else null
    val nowPlaying = remember(selected, playback?.first) {
        playback?.first?.takeIf { song ->
            selected.songs.any { it.id == song.id && (it.source == song.source ||
                (it.name == song.name && it.artistText == song.artistText)) } ||
                (song.album.isNotBlank() && song.album == selected.name && song.artistText == selected.artist)
        }
    }
    val coverRevision = CoverOverrideStore.revision.intValue
    val dark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    BoxWithConstraints(modifier.fillMaxWidth().padding(start = contentStartInset, end = contentEndInset)) {
        val widthFraction = when {
            maxWidth >= 840.dp -> 0.18f
            maxWidth >= 600.dp -> 0.23f
            else -> 0.425f
        }
        val coverSize = minOf(maxCoverSize, maxWidth * (coverWidthFraction ?: widthFraction)) * 0.94f
        val density = LocalDensity.current
        val expandedOffset = with(density) { maxWidth.toPx() * -0.27f }
        val pageSpacingPx = with(density) { (coverSize.toPx() * AlbumShelfFrontSpread).coerceAtLeast(1f) }
        val snapVelocityThreshold = with(density) { 400.dp.toPx() }
        val maxFlingVelocity = with(density) { 1200.dp.toPx() }
        val reflectionHeight = coverSize * 0.20f
        val reflectionGap = coverSize * 0.025f
        val coverShape = remember { RoundedCornerShape(AlbumShelfCoverCorner) }
        val sceneTopPadding = if (immersive) 8.dp else 12.dp
        val lastPosition = albums.lastIndex.toFloat()
        val dragInteraction = remember { MutableInteractionSource() }
        val dragging by dragInteraction.collectIsDraggedAsState()
        var edgePull by remember { mutableFloatStateOf(0f) }
        val edgeLimit = with(density) { 44.dp.toPx() }
        val edgeTranslation by animateFloatAsState(
            targetValue = if (dragging && active) shelfRubberBand(edgePull, edgeLimit) else 0f,
            animationSpec = if (dragging) snap() else AlbumShelfSnapSpec,
            label = "albumShelfEdgeReturn",
        )
        LaunchedEffect(dragging, active) {
            if (!dragging || !active) edgePull = 0f
        }
        val scrollState = rememberScrollableState { delta ->
            // Resistance belongs to direct dragging. Fling and integer snapping
            // retain their native distance so every album still settles precisely.
            if (dragging) {
                var remaining = delta
                if (edgePull != 0f && sign(remaining) != sign(edgePull)) {
                    val unwind = sign(remaining) * minOf(abs(remaining), abs(edgePull))
                    edgePull += unwind
                    remaining -= unwind
                }
                val previous = position.floatValue
                val next = (previous - remaining * AlbumShelfDragFactor / pageSpacingPx).coerceIn(0f, lastPosition)
                position.floatValue = next
                val moved = (previous - next) * pageSpacingPx / AlbumShelfDragFactor
                edgePull = (edgePull + remaining - moved).coerceIn(-edgeLimit * 6f, edgeLimit * 6f)
                delta
            } else {
                val previous = position.floatValue
                val next = (previous - delta / pageSpacingPx).coerceIn(0f, lastPosition)
                position.floatValue = next
                (previous - next) * pageSpacingPx
            }
        }
        val snapLayout = remember(albums.size, pageSpacingPx, snapVelocityThreshold) {
            object : SnapLayoutInfoProvider {
                override fun calculateApproachOffset(velocity: Float, decayOffset: Float): Float {
                    val available = if (velocity > 0f) position.floatValue * pageSpacingPx
                    else (lastPosition - position.floatValue) * pageSpacingPx
                    // Coast for at most one album, then spring to the next whole
                    // cover. A fast release must not traverse the entire shelf.
                    return (abs(decayOffset) - pageSpacingPx)
                        .coerceIn(0f, minOf(available.coerceAtLeast(0f), pageSpacingPx)) * sign(velocity)
                }

                override fun calculateSnapOffset(velocity: Float): Float {
                    val current = position.floatValue
                    val target = when {
                        velocity >= snapVelocityThreshold -> floor(current).toInt()
                        velocity <= -snapVelocityThreshold -> ceil(current).toInt()
                        else -> current.roundToInt()
                    }.coerceIn(albums.indices)
                    return (current - target) * pageSpacingPx
                }
            }
        }
        val decay = rememberSplineBasedDecay<Float>()
        val flingBehavior = remember(snapLayout, decay, maxFlingVelocity) {
            val nativeFling = snapFlingBehavior(
                snapLayoutInfoProvider = snapLayout,
                decayAnimationSpec = decay,
                snapAnimationSpec = AlbumShelfSnapSpec,
            )
            object : FlingBehavior {
                override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                    val dampedVelocity = (initialVelocity * AlbumShelfFlingVelocityFactor)
                        .coerceIn(-maxFlingVelocity, maxFlingVelocity)
                    return with(nativeFling) { performFling(dampedVelocity) } / AlbumShelfFlingVelocityFactor
                }
            }
        }
        LaunchedEffect(albumKeys, initialAlbumKey) {
            scrollState.stopScroll()
            val targetKey = if (initialAlbumKey != null && initialAlbumKey != appliedInitialKey) {
                initialAlbumKey
            } else focusedAlbumKey
            val restored = albumKeys.indexOf(targetKey)
            position.floatValue = if (restored >= 0) restored.toFloat()
            else position.floatValue.coerceIn(0f, lastPosition)
            appliedInitialKey = initialAlbumKey
            snapshotFlow { position.floatValue.roundToInt().coerceIn(albums.indices) }
                .collect { focusedAlbumKey = albumKeys[it] }
        }
        LaunchedEffect(albumKeys, active) {
            var previous = position.floatValue.roundToInt().coerceIn(albums.indices)
            snapshotFlow { position.floatValue.roundToInt().coerceIn(albums.indices) }
                .distinctUntilChanged().collect { next ->
                    if (next != previous && active && scrollState.isScrollInProgress) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    previous = next
                }
        }
        LaunchedEffect(active) {
            if (!active) {
                scrollState.stopScroll()
                position.floatValue = center.toFloat()
            }
        }
        LaunchedEffect(scrollState, albumKeys, active, pageSpacingPx) {
            if (!active) return@LaunchedEffect
            var correction: Job? = null
            snapshotFlow { scrollState.isScrollInProgress }.collect { scrolling ->
                if (!scrolling && correction?.isActive != true) {
                    correction = launch {
                        if (scrollState.isScrollInProgress) return@launch
                        val target = position.floatValue.roundToInt().coerceIn(albums.indices)
                        val offset = (position.floatValue - target) * pageSpacingPx
                        if (abs(offset) > 0.5f) {
                            scrollState.animateScrollBy(offset, AlbumShelfSnapSpec)
                        }
                        // Fling cancellation and subpixel animation tolerances must
                        // never leave the shelf resting between two albums.
                        position.floatValue = target.toFloat()
                    }
                }
            }
        }
        val scrollToAlbum: (Int) -> Unit = { page ->
            scope.launch {
                scrollState.animateScrollBy(
                    value = (position.floatValue - page) * pageSpacingPx,
                    animationSpec = AlbumShelfSnapSpec,
                )
                position.floatValue = page.toFloat()
            }
        }
        val currentOnOpen by rememberUpdatedState(onOpen)
        val currentExpansion by rememberUpdatedState(expansion)
        val currentExpandedIndex by rememberUpdatedState(expandedIndex)
        val hitTester = remember { AlbumShelfHitTester() }
        val hitTransform = remember { AlbumShelfTransform() }
        val coverWidthPx = with(density) { coverSize.roundToPx() }
        val coverColumnHeightPx = coverWidthPx + with(density) {
            reflectionGap.roundToPx() + reflectionHeight.roundToPx()
        }
        val coverCornerPx = with(density) { AlbumShelfCoverCorner.toPx() }
        val openAlbum: (Int) -> Unit = { page ->
            if (active && !scrollState.isScrollInProgress &&
                (expandedAlbumKey == null || albums[page].key == expandedAlbumKey)) {
                if (center != page) scrollToAlbum(page)
                currentOnOpen(albums[page])
            }
        }
        val coverPicking = if (!immersive) Modifier else Modifier.pointerInput(
            active, albumKeys, coverWidthPx, coverColumnHeightPx, expandedAlbumKey,
        ) {
            fun pickCover(tap: Offset, amount: Float): Int? {
                val selectedIndex = currentExpandedIndex
                val candidates = if (expandedAlbumKey != null) listOfNotNull(selectedIndex.takeIf { it >= 0 })
                    else (maxOf(0, center - 3)..minOf(albums.lastIndex, center + 3))
                        .sortedWith(compareBy<Int> { abs(it - center) }.thenByDescending { it })
                val localX = tap.x - (size.width - coverWidthPx) * 0.5f
                return candidates.firstOrNull { index ->
                    hitTransform.update(index - position.floatValue, coverWidthPx.toFloat(),
                        index == selectedIndex, amount, expandedOffset, edgeTranslation)
                    hitTester.contains(hitTransform, coverWidthPx, coverColumnHeightPx,
                        localX, tap.y, coverCornerPx)
                }
            }
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val amount = currentExpansion
                val canPick = active && !scrollState.isScrollInProgress &&
                    (if (expandedAlbumKey == null) amount <= 0.01f else amount >= 0.99f)
                val page = if (canPick) pickCover(down.position, amount) else null
                var cancelled = !canPick
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed || event.changes.size > 1 ||
                        (change.position - down.position).getDistance() > viewConfiguration.touchSlop) cancelled = true
                    if (!change.pressed) {
                        if (!cancelled && page != null && !scrollState.isScrollInProgress) {
                            change.consume()
                            openAlbum(page)
                        }
                        break
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.matchParentSize()
                        .clipToBounds()
                        .semantics {
                            stateDescription = "第 ${center + 1} 张专辑，共 ${albums.size} 张"
                            customActions = listOf(
                                CustomAccessibilityAction("上一张专辑") {
                                    if (center == 0) false else {
                                        scrollToAlbum(center - 1)
                                        true
                                    }
                                },
                                CustomAccessibilityAction("下一张专辑") {
                                    if (center == albums.lastIndex) false else {
                                        scrollToAlbum(center + 1)
                                        true
                                    }
                                },
                            )
                        }
                        .scrollable(
                            state = scrollState,
                            orientation = Orientation.Horizontal,
                            enabled = active && expandedAlbumKey == null && expansion < 0.01f,
                            flingBehavior = flingBehavior,
                            interactionSource = dragInteraction,
                        )
                        .padding(top = sceneTopPadding)
                        .then(coverPicking),
                ) {
                    // Render the actual cover stack, so transformed side covers are never
                    // recycled or clipped according to an unrelated pager slot.
                    val visiblePages = (maxOf(0, center - 3)..minOf(albums.lastIndex, center + 3)).toSet() +
                        listOfNotNull(expandedIndex.takeIf { expansion > 0f && it >= 0 })
                    visiblePages.forEach { page ->
                        val album = albums[page]
                        key(album.key) {
                            val song = album.songs.firstOrNull { it.cover.isNotBlank() || it.picId.isNotBlank() }
                                ?: album.songs.firstOrNull()
                            val cover = remember(album.cover, song, coverRevision) {
                                album.cover.ifBlank {
                                    song?.let { StreamApi.coverUrl(it, CoverSize.MEDIUM.request) }.orEmpty()
                                }.ifBlank { null }
                            }
                            val artwork = rememberShelfArtwork(cover, active)
                            val spineColor = rememberAlbumShelfSpineColor(artwork, dark)
                            val materialDistance = {
                                (page - position.floatValue) *
                                    (if (page == expandedIndex) 1f - expansion else 1f)
                            }
                            val transform = remember { AlbumShelfTransform() }
                            Column(
                                modifier = Modifier.align(Alignment.TopCenter).width(coverSize)
                                    .zIndex(if (expansion > 0f && page == expandedIndex) 1f else -abs(page - center).toFloat())
                                    .graphicsLayer {
                                        transform.update(page - position.floatValue, size.width,
                                            page == expandedIndex, expansion, expandedOffset, edgeTranslation)
                                        scaleX = transform.scaleX
                                        scaleY = transform.scaleY
                                        rotationY = transform.rotationY
                                        translationX = transform.translationX
                                        translationY = transform.translationY
                                        cameraDistance = transform.cameraDistance
                                        transformOrigin = TransformOrigin(0.5f, transform.pivotY / size.height)
                                        alpha = transform.alpha
                                        shadowElevation = 0f
                                        clip = false
                                    },
                            ) {
                                Box(Modifier.size(coverSize).albumShelfSleeve(
                                    corner = AlbumShelfCoverCorner,
                                    spineColor = spineColor,
                                    dark = dark,
                                    distance = materialDistance,
                                )) {
                                    Card(
                                        cornerRadius = AlbumShelfCoverCorner,
                                        insideMargin = PaddingValues(0.dp),
                                        colors = cardGlassColors(),
                                        modifier = Modifier.fillMaxSize().musicContainerSource(
                                            destination = MusicContainerDestination.Album(
                                                album.name, album.artist, album.albumId, album.pluginId,
                                                album.albumMid, collectedAlbum = album, cover = cover.orEmpty(),
                                            ),
                                            sourceKey = "shelf:${album.key}", cornerRadius = AlbumShelfCoverCorner,
                                            previewCover = cover,
                                            enabled = !immersive, shape = coverShape,
                                        ).graphicsLayer {
                                            shape = coverShape
                                            shadowElevation = 3.5.dp.toPx()
                                            ambientShadowColor = Color.Black.copy(alpha = 0.14f)
                                            spotShadowColor = Color.Black.copy(alpha = 0.20f)
                                            clip = false
                                        }.then(if (immersive) Modifier.semantics {
                                            onClick(label = "展开专辑") { openAlbum(page); true }
                                        } else Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            enabled = active && (expandedAlbumKey == null || album.key == expandedAlbumKey),
                                        ) {
                                            if (active && !scrollState.isScrollInProgress) {
                                                if (center == page) onOpen(album)
                                                else scrollToAlbum(page)
                                            }
                                        }),
                                    ) {
                                        NetCover(cover, modifier = Modifier.fillMaxSize().albumShelfFaceLighting(
                                            corner = AlbumShelfCoverCorner,
                                            distance = materialDistance,
                                        ), corner = AlbumShelfCoverCorner,
                                            contentDescription = album.name, maxSize = CoverSize.MEDIUM.decode,
                                            pinned = true, active = active)
                                    }
                                }
                                Spacer(Modifier.height(reflectionGap))
                                ShelfArtworkReflection(artwork, reflectionHeight, dark)
                            }
                        }
                    }
                }
                Column(
                    (if (immersive) Modifier.width(coverSize + 48.dp) else Modifier.fillMaxWidth())
                        .align(Alignment.TopCenter).padding(horizontal = 26.dp)
                        .graphicsLayer { translationX = expandedOffset * expansion },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(sceneTopPadding + coverSize + reflectionGap + reflectionHeight + 10.dp))
                    if (nowPlaying != null) {
                        Row(Modifier.height(44.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically) {
                            AlbumShelfPlayingIcon(playing = playback?.second == true && active)
                            Text(nowPlaying.name, Modifier.weight(1f, fill = false),
                                color = MiuixTheme.colorScheme.onSurface, fontSize = 15.sp, lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Text(selected.artist, color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            fontSize = if (immersive) 12.5.sp else 13.sp, lineHeight = 18.sp, minLines = 1,
                            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(selected.name, color = MiuixTheme.colorScheme.onSurface,
                            fontSize = if (immersive) 15.sp else 16.sp, lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold, minLines = 1,
                            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(if (immersive) 8.dp else 20.dp))
        }
    }
}

@Composable
private fun rememberShelfArtwork(cover: String?, active: Boolean): ImageBitmap? {
    var artwork by remember(cover) {
        mutableStateOf(cover?.let { CoverLoader.cached(it, CoverSize.MEDIUM.decode, pinned = true) })
    }
    LaunchedEffect(cover, active) {
        if (!active || artwork != null) return@LaunchedEffect
        val url = cover ?: return@LaunchedEffect
        try {
            artwork = CoverLoader.pin(url, CoverSize.MEDIUM.decode)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the reflection clear while artwork is unavailable.
        }
    }
    return artwork
}

@Composable
private fun ShelfArtworkReflection(artwork: ImageBitmap?, height: Dp, dark: Boolean) {
    val artworkAlpha by animateFloatAsState(
        targetValue = if (artwork == null) 0f else 1f,
        animationSpec = tween(350),
        label = "shelfReflectionArtwork",
    )
    Canvas(Modifier.fillMaxWidth().height(height).graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        shape = RoundedCornerShape(topStart = AlbumShelfCoverCorner, topEnd = AlbumShelfCoverCorner)
        clip = true
    }) {
        val bitmap = artwork ?: return@Canvas
        val sourceEdge = min(bitmap.width, bitmap.height)
        val edge = size.width.roundToInt().coerceAtLeast(1)
        withTransform({
            translate(top = size.width)
            scale(scaleX = 1f, scaleY = -1f, pivot = Offset.Zero)
        }) {
            drawImage(
                image = bitmap,
                srcOffset = IntOffset((bitmap.width - sourceEdge) / 2, (bitmap.height - sourceEdge) / 2),
                srcSize = IntSize(sourceEdge, sourceEdge),
                dstSize = IntSize(edge, edge),
                alpha = artworkAlpha,
            )
        }
        if (dark) {
            // Lift dark artwork only; do not paint a bright rectangle behind the reflection.
            drawRect(Color.White.copy(alpha = 0.05f), blendMode = BlendMode.SrcAtop)
        }
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.72f else 0.42f),
                0.45f to Color.White.copy(alpha = if (dark) 0.28f else 0.16f),
                0.8f to Color.White.copy(alpha = if (dark) 0.05f else 0.03f),
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
}

@Composable
internal fun LibraryRecentCard(song: Song, onClick: () -> Unit, onMore: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interaction)
    val shape = rememberSquircleShape(20.dp)
    val cover = remember(song) { StreamApi.coverUrl(song, CoverSize.MEDIUM.request).ifBlank { null } }
    Card(
        cornerRadius = 20.dp, insideMargin = PaddingValues(8.dp), colors = cardGlassColors(),
        modifier = Modifier.fillMaxWidth().chipBounce(bounce).cardGlass(shape).clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Column {
            NetCover(cover, modifier = Modifier.fillMaxWidth().height(140.dp), corner = 12.dp,
                contentDescription = song.name, maxSize = CoverSize.MEDIUM.decode)
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(song.name, modifier = Modifier.weight(1f), color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(MiuixIcons.Symbol.More.toImageVector(), contentDescription = "更多歌曲操作",
                    modifier = Modifier.size(28.dp).clip(rememberSquircleShape(8.dp)).clickable(onClick = onMore).padding(4.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions)
            }
            Text(song.artistText, modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 6.dp),
                color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
