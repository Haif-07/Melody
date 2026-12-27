/*
 * CoverFlow ported from Classipod, Copyright (c) 2025, Aditya R.
 * This product includes software developed by Aditya R.
 * Original source, BSD-4-Clause license and port notes: third_party/classipod/.
 */
package moe.melody.music.ui.screens

import android.graphics.Matrix
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.CoverOverrideStore
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
import moe.melody.music.music.SavedAlbum
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource
import top.yukonga.miuix.kmp.theme.MiuixTheme

// CoverFlowMotion: mass 1, stiffness 225, damping 30; 400 ms easeOutSine.
private val ClassipodSnap = spring<Float>(dampingRatio = 1f, stiffness = 225f)
private val ClassipodPageMotion = tween<Float>(400, easing = Easing {
    sin(it * PI * 0.5).toFloat()
})

private const val ClassipodSideScale = 0.78f
private const val ClassipodSideAngle = 0.95f
private const val ClassipodPerspective = 0.35f
private const val ClassipodSideSpread = 0.085f
private const val ClassipodFrontSpread = 0.25f
private const val ClassipodFrontOverlap = 0.02f
private const val ClassipodExtraSideSpacing = 0.02f
private val ClassipodCoverCorner = 3.dp
internal const val ClassipodReflectionRatio = 0.25f

/** Rotate only the display order, keeping the chosen album in the middle. */
internal fun centeredShelfAlbums(albums: List<SavedAlbum>, selectedKey: String?): List<SavedAlbum> {
    val selectedIndex = albums.indexOfFirst { it.key == selectedKey }
    if (selectedIndex < 0) return albums
    val start = Math.floorMod(selectedIndex - albums.size / 2, albums.size)
    return albums.drop(start) + albums.take(start)
}

/** Extend Classipod's side spacing beyond its original three-cover window. */
private fun classipodOffset(position: Float, layoutWidth: Float, sideSpacing: Float): Float {
    val distance = abs(position)
    return sign(position) *
        (layoutWidth * ClassipodFrontSpread * distance.coerceIn(0f, 1f) +
            sideSpacing * (distance - 1f).coerceAtLeast(0f))
}

/** Place the nearest side cover slightly underneath the front face. */
private fun classipodLayoutWidth(coverWidth: Float): Float {
    val innerHalf = ClassipodSideScale * cos(ClassipodSideAngle) * coverWidth * 0.5f /
        (1f + ClassipodPerspective * sin(ClassipodSideAngle) * 0.5f)
    return (coverWidth * 0.5f + innerHalf - coverWidth * ClassipodFrontOverlap) / ClassipodFrontSpread
}

@Composable
internal fun ClassipodCoverFlow(
    albums: List<SavedAlbum>,
    onOpen: (SavedAlbum) -> Unit,
    expandedAlbumKey: String?,
    onFocusedAlbumChange: (SavedAlbum) -> Unit,
    initialAlbumKey: String?,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    coverCorner: Dp = ClassipodCoverCorner,
    coverSizeOverride: Dp? = null,
    immersive: Boolean = true,
) {
    if (albums.isEmpty()) return
    val initialIndex = albums.indexOfFirst { it.key == initialAlbumKey }.coerceAtLeast(0)
    val position = rememberSaveable { mutableFloatStateOf(initialIndex.toFloat()) }
    var focusedKey by rememberSaveable { mutableStateOf(albums[initialIndex].key) }
    var appliedInitialKey by rememberSaveable { mutableStateOf(initialAlbumKey) }
    val albumKeys = remember(albums) { albums.map { it.key } }
    val center by remember(position, albums.size) {
        derivedStateOf { position.floatValue.roundToInt().coerceIn(albums.indices) }
    }
    var retainedExpandedKey by remember { mutableStateOf(expandedAlbumKey) }
    LaunchedEffect(expandedAlbumKey) {
        if (expandedAlbumKey != null) retainedExpandedKey = expandedAlbumKey
    }
    val expansion by animateFloatAsState(
        if (expandedAlbumKey != null) 1f else 0f,
        animationSpec = ClassipodSnap,
        label = "classipodAlbumExpansion",
    )
    val expandedIndex = albums.indexOfFirst { it.key == (expandedAlbumKey ?: retainedExpandedKey) }
    val selected = albums[if (expandedAlbumKey != null && expandedIndex >= 0) expandedIndex else center]
    val focusedCallback by rememberUpdatedState(onFocusedAlbumChange)
    LaunchedEffect(selected) { focusedCallback(selected) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coverRevision = CoverOverrideStore.revision.intValue
    val currentOnOpen by rememberUpdatedState(onOpen)
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        if (maxWidth <= 0.dp || maxHeight <= 0.dp) return@BoxWithConstraints
        // Keep the front face and its caption inside the landscape viewport.
        val coverSize = coverSizeOverride ?: classipodLandscapeCoverSize(maxWidth, maxHeight)
        val reflectionHeight = coverSize * ClassipodReflectionRatio
        val belowCoverHeight = if (immersive) maxOf(reflectionHeight, albumShelfCaptionHeight())
            else reflectionHeight
        val viewportWidth = with(density) { maxWidth.toPx() }
        val pageSpacing = (viewportWidth * 0.14f).coerceAtLeast(1f)
        val coverWidth = with(density) { coverSize.toPx().coerceAtLeast(1f) }
        val layoutWidth = classipodLayoutWidth(coverWidth)
        // Increase only the steps between subsequent side covers.
        val sideSpacing = layoutWidth * ClassipodSideSpread + coverWidth * ClassipodExtraSideSpacing
        val visibleRange = (ceil((viewportWidth * 0.5f - layoutWidth * ClassipodFrontSpread) /
            sideSpacing).toInt() + 2).coerceAtLeast(3)
        val expandedOffset = viewportWidth * ClassipodExpandedOffsetFraction
        val lastPosition = albums.lastIndex.toFloat()
        val scrollState = rememberScrollableState { delta ->
            val previous = position.floatValue
            position.floatValue = (previous - delta / pageSpacing).coerceIn(0f, lastPosition)
            (previous - position.floatValue) * pageSpacing
        }
        val velocityThreshold = with(density) { 50.dp.toPx() }
        val snapLayout = remember(albumKeys, pageSpacing, velocityThreshold) {
            object : SnapLayoutInfoProvider {
                override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f

                override fun calculateSnapOffset(velocity: Float): Float {
                    // PageScrollPhysics: velocity biases the current page by half a page.
                    val current = position.floatValue
                    val target = (current - when {
                        velocity > velocityThreshold -> 0.5f
                        velocity < -velocityThreshold -> -0.5f
                        else -> 0f
                    }).roundToInt().coerceIn(albums.indices)
                    return (current - target) * pageSpacing
                }
            }
        }
        val decay = rememberSplineBasedDecay<Float>()
        val flingBehavior = remember(snapLayout, decay) {
            snapFlingBehavior(snapLayout, decay, ClassipodSnap)
        }
        LaunchedEffect(albumKeys, initialAlbumKey, pageSpacing) {
            scrollState.stopScroll()
            val targetKey = if (initialAlbumKey != appliedInitialKey) initialAlbumKey else focusedKey
            val restored = albumKeys.indexOf(targetKey)
            position.floatValue = if (restored >= 0) restored.toFloat()
                else position.floatValue.coerceIn(0f, lastPosition)
            appliedInitialKey = initialAlbumKey
            snapshotFlow { position.floatValue.roundToInt().coerceIn(albums.indices) }
                .distinctUntilChanged().collect { focusedKey = albumKeys[it] }
        }
        // Snap canceled gestures and remove the animation's subpixel remainder.
        LaunchedEffect(scrollState, pageSpacing, albumKeys, active) {
            if (!active) return@LaunchedEffect
            var correction: Job? = null
            snapshotFlow { scrollState.isScrollInProgress }.collect { scrolling ->
                if (!scrolling && correction?.isActive != true) {
                    correction = launch {
                        if (scrollState.isScrollInProgress) return@launch
                        val target = position.floatValue.roundToInt().coerceIn(albums.indices)
                        val offset = (position.floatValue - target) * pageSpacing
                        if (abs(offset) > 0.5f) scrollState.animateScrollBy(offset, ClassipodSnap)
                        position.floatValue = target.toFloat()
                    }
                }
            }
        }
        LaunchedEffect(active) {
            if (!active) {
                scrollState.stopScroll()
                position.floatValue = center.toFloat()
            }
        }
        LaunchedEffect(albumKeys, active) {
            var previous = center
            snapshotFlow { position.floatValue.roundToInt().coerceIn(albums.indices) }
                .distinctUntilChanged().collect { next ->
                    if (active && next != previous && scrollState.isScrollInProgress) {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    previous = next
                }
        }
        val scrollToAlbum: (Int) -> Unit = { index ->
            scope.launch {
                scrollState.animateScrollBy(
                    (position.floatValue - index) * pageSpacing, ClassipodPageMotion,
                )
                position.floatValue = index.toFloat()
            }
        }
        val canInteract = active &&
            (if (expandedAlbumKey == null) expansion <= 0.01f else expansion >= 0.99f)
        val currentCanInteract by rememberUpdatedState(canInteract)
        val currentExpansion by rememberUpdatedState(expansion)
        val currentExpandedIndex by rememberUpdatedState(expandedIndex)
        val currentScrollToAlbum by rememberUpdatedState(scrollToAlbum)
        val openAlbum: (Int) -> Unit = { index ->
            if (canInteract && !scrollState.isScrollInProgress) {
                if (expandedAlbumKey != null || index == center) currentOnOpen(albums[index])
                else scrollToAlbum(index)
            }
        }
        val currentOpenAlbum by rememberUpdatedState(openAlbum)
        Box(Modifier.fillMaxSize()
            .semantics {
                stateDescription = "第 ${center + 1} 张专辑，共 ${albums.size} 张"
                onClick(if (immersive) "展开专辑" else "打开专辑") { currentOpenAlbum(center); true }
                if (expandedAlbumKey == null) customActions = listOf(
                    CustomAccessibilityAction("上一张专辑") {
                        if (!active || center == 0) false else { currentScrollToAlbum(center - 1); true }
                    },
                    CustomAccessibilityAction("下一张专辑") {
                        if (!active || center == albums.lastIndex) false else { currentScrollToAlbum(center + 1); true }
                    },
                )
            }
            .scrollable(scrollState, Orientation.Horizontal,
                enabled = active && expandedAlbumKey == null && expansion <= 0.01f,
                flingBehavior = flingBehavior)
            .pointerInput(albumKeys, viewportWidth, layoutWidth, sideSpacing, coverWidth, visibleRange, expandedAlbumKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var canceled = !currentCanInteract || scrollState.isScrollInProgress
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed || event.changes.size > 1 ||
                            (change.position - down.position).getDistance() > viewConfiguration.touchSlop) canceled = true
                        if (!change.pressed) {
                            if (!canceled && currentCanInteract && !scrollState.isScrollInProgress) {
                                val x = change.position.x - size.width * 0.5f
                                val currentPage = position.floatValue
                                val selectedIndex = currentPage.roundToInt().coerceIn(albums.indices)
                                val expanded = currentExpandedIndex
                                val index = if (expandedAlbumKey != null) {
                                    expanded.takeIf { it >= 0 &&
                                        abs(x - expandedOffset * currentExpansion) <= coverWidth * 0.5f }
                                } else if (abs(x) <= coverWidth * 0.5f) selectedIndex
                                else classipodVisibleIndices(currentPage, albums.lastIndex, visibleRange).minByOrNull {
                                    abs(classipodOffset(it - currentPage, layoutWidth, sideSpacing) - x)
                                }
                                if (index != null) {
                                    change.consume()
                                    currentOpenAlbum(index)
                                }
                            }
                            break
                        }
                    }
                }
            }) {
            val currentPage = position.floatValue
            val indices = classipodVisibleIndices(currentPage, albums.lastIndex, visibleRange) +
                listOfNotNull(expandedIndex.takeIf { expansion > 0f && it >= 0 })
            indices.distinct().forEach { index ->
                val album = albums[index]
                key(album.key) {
                    val cover = remember(album, coverRevision) {
                        val song = album.songs.firstOrNull { it.cover.isNotBlank() || it.picId.isNotBlank() }
                            ?: album.songs.firstOrNull()
                        album.cover.ifBlank {
                            song?.let { StreamApi.coverUrl(it, CoverSize.MEDIUM.request) }.orEmpty()
                        }.ifBlank { null }
                    }
                    val artwork = rememberClassipodArtwork(cover, active)
                    val expanded = index == expandedIndex
                    // Keep the front face in its original vertical position during expansion.
                    val centerOffset = if (immersive) {
                        belowCoverHeight * 0.5f - ClassipodLandscapeCoverLift
                    } else 0.dp
                    val coverShape = remember(coverCorner) { RoundedCornerShape(coverCorner) }
                    val coverModifier = if (immersive) Modifier else Modifier.musicContainerSource(
                        destination = MusicContainerDestination.Album(
                            album.name, album.artist, album.albumId, album.pluginId,
                            album.albumMid, collectedAlbum = album, cover = cover.orEmpty(),
                        ),
                        sourceKey = "shelf:${album.key}", cornerRadius = coverCorner,
                        // Retain the source while its destination covers the library.
                        previewCover = cover, shape = coverShape,
                    )
                    Column(Modifier.align(Alignment.Center).offset(y = centerOffset).width(coverSize)
                        .zIndex(if (index == expandedIndex && expansion > 0f) 1f
                            else -abs(index - currentPage))
                        .classipodTransform(
                            layoutWidth = layoutWidth,
                            sideSpacing = sideSpacing,
                            visibleRange = visibleRange,
                            distance = { index - position.floatValue },
                            expansion = { expansion },
                            selected = index == expandedIndex,
                            expandedOffset = expandedOffset,
                        )) {
                        NetCover(cover, Modifier.size(coverSize).then(coverModifier), corner = coverCorner,
                            contentDescription = album.name, maxSize = CoverSize.MEDIUM.decode,
                            pinned = true, active = active)
                        Box(Modifier.fillMaxWidth().height(belowCoverHeight)) {
                            if (!expanded || expansion < 1f) {
                                ClassipodReflection(artwork, reflectionHeight, coverCorner,
                                    modifier = Modifier.graphicsLayer {
                                        alpha = if (expanded) 1f - expansion else 1f
                                    })
                            }
                            if (immersive && (index == center || (expanded && expansion > 0f))) {
                                AlbumShelfCaption(
                                    album = album,
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(top = AlbumShelfCaptionTopInset, start = 8.dp, end = 8.dp)
                                        .graphicsLayer {
                                            val front = (1f - abs(index - position.floatValue) * 2f)
                                                .coerceIn(0f, 1f)
                                            alpha = if (expanded) front + (1f - front) * expansion else front
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun classipodVisibleIndices(currentPage: Float, lastIndex: Int, range: Int): List<Int> =
    (maxOf(0, floor(currentPage).toInt() - range)..minOf(lastIndex, ceil(currentPage).toInt() + range))
        .filter { abs(it - currentPage) < range + 1f }

/**
 * Flatten Flutter's centered Matrix4 (perspective * scale * rotateY) onto the
 * artwork plane. A Canvas homography keeps the source's transform order and
 * applies the same perspective to the cover and its reflection.
 */
private fun Modifier.classipodTransform(
    layoutWidth: Float,
    sideSpacing: Float,
    visibleRange: Int,
    distance: () -> Float,
    expansion: () -> Float,
    selected: Boolean,
    expandedOffset: Float,
): Modifier = drawWithCache {
    val matrix = Matrix()
    val values = FloatArray(9)
    val opacityPaint = android.graphics.Paint()
    onDrawWithContent {
        val relative = distance()
        val amount = expansion()
        val selection = if (selected) amount else 0f
        val scale = 1f - (1f - ClassipodSideScale) * abs(relative).coerceIn(0f, 1f) * (1f - selection)
        val angle = relative.coerceIn(-1f, 1f) * ClassipodSideAngle * (1f - selection)
        val perspective = -ClassipodPerspective / size.width.coerceAtLeast(1f) * sin(angle)
        val projectedX = scale * cos(angle)
        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f
        val sourceOffset = classipodOffset(relative, layoutWidth, sideSpacing)
        val offset = sourceOffset + (expandedOffset - sourceOffset) * selection
        val opacity = (visibleRange + 1f - abs(relative)).coerceIn(0f, 1f) *
            (if (selected) 1f else 1f - amount)
        values[0] = projectedX + (centerX + offset) * perspective
        values[1] = 0f
        values[2] = (centerX + offset) * (1f - centerX * perspective) - projectedX * centerX
        values[3] = centerY * perspective
        values[4] = scale
        values[5] = centerY * (1f - scale - centerX * perspective)
        values[6] = perspective
        values[7] = 0f
        values[8] = 1f - centerX * perspective
        matrix.setValues(values)
        val canvas = drawContext.canvas
        canvas.save()
        canvas.nativeCanvas.concat(matrix)
        if (opacity < 1f) {
            opacityPaint.alpha = (opacity * 255f).roundToInt()
            canvas.nativeCanvas.saveLayer(0f, 0f, size.width, size.height, opacityPaint)
            drawContent()
            canvas.restore()
        } else drawContent()
        canvas.restore()
    }
}

@Composable
private fun rememberClassipodArtwork(cover: String?, active: Boolean): ImageBitmap? {
    var artwork by remember(cover) {
        mutableStateOf(cover?.let { CoverLoader.cached(it, CoverSize.MEDIUM.decode, pinned = true) })
    }
    LaunchedEffect(cover, active) {
        if (!active || artwork != null || cover == null) return@LaunchedEffect
        try { artwork = CoverLoader.pin(cover, CoverSize.MEDIUM.decode) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { /* The cover placeholder remains visible. */ }
    }
    return artwork
}

@Composable
private fun ClassipodReflection(artwork: ImageBitmap?, height: Dp, corner: Dp, modifier: Modifier = Modifier) {
    val dark = MiuixTheme.colorScheme.onSurface.luminance() > 0.5f
    val artworkAlpha by animateFloatAsState(if (artwork == null) 0f else 1f,
        animationSpec = tween(300, easing = CubicBezierEasing(0.42f, 0f, 1f, 1f)),
        label = "classipodReflectionArtwork")
    val shape = remember(corner) { RoundedCornerShape(topStart = corner, topEnd = corner) }
    Canvas(modifier.fillMaxWidth().height(height).graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        this.shape = shape
        clip = true
    }) {
        val bitmap = artwork ?: return@Canvas
        val sourceEdge = min(bitmap.width, bitmap.height)
        val edge = size.width.roundToInt().coerceAtLeast(1)
        withTransform({
            translate(top = size.width)
            scale(scaleX = 1f, scaleY = -1f, pivot = Offset.Zero)
        }) {
            drawImage(bitmap,
                srcOffset = IntOffset((bitmap.width - sourceEdge) / 2, (bitmap.height - sourceEdge) / 2),
                srcSize = IntSize(sourceEdge, sourceEdge), dstSize = IntSize(edge, edge), alpha = artworkAlpha)
        }
        // Preserve AlbumReflectiveArt's overlay alpha while blending into the
        // custom background: light 0x66 -> 0xFF, dark 0x73 -> 0xCC.
        drawRect(Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 1f - 0x73 / 255f else 0.6f),
            1f to Color.White.copy(alpha = if (dark) 1f - 0xCC / 255f else 0f)),
            blendMode = BlendMode.DstIn)
    }
}
