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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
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
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.CoverOverrideStore
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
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
private const val AlbumShelfFrontSpread = 0.68f
private const val AlbumShelfSideSpread = 0.65f
private const val AlbumShelfSideAngle = 60f
private const val AlbumShelfSideScale = 0.70f
private const val AlbumShelfCameraDepth = 2.2f
// Android's Sk3DView converts each camera-distance unit to 72 points.
private const val AlbumShelfCameraUnit = 72f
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
) {
    if (albums.isEmpty()) return
    val position = rememberSaveable { mutableFloatStateOf((albums.size / 2).toFloat()) }
    var focusedAlbumKey by rememberSaveable { mutableStateOf(albums[albums.size / 2].key) }
    val albumKeys = remember(albums) { albums.map { it.key } }
    val scope = rememberCoroutineScope()
    val center by remember(albums.size) {
        derivedStateOf { position.floatValue.roundToInt().coerceIn(albums.indices) }
    }
    val selected = albums[center]
    val coverRevision = CoverOverrideStore.revision.intValue
    val dark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = contentStartInset, end = contentEndInset)) {
        val widthFraction = when {
            maxWidth >= 840.dp -> 0.18f
            maxWidth >= 600.dp -> 0.23f
            else -> 0.425f
        }
        val coverSize = minOf(maxCoverSize, maxWidth * (coverWidthFraction ?: widthFraction)) * 0.94f
        val density = LocalDensity.current
        val pageSpacingPx = with(density) { (coverSize.toPx() * AlbumShelfFrontSpread).coerceAtLeast(1f) }
        val snapVelocityThreshold = with(density) { 400.dp.toPx() }
        val maxFlingVelocity = with(density) { 1200.dp.toPx() }
        val reflectionHeight = coverSize * 0.20f
        val reflectionGap = coverSize * 0.025f
        val sceneTopPadding = 12.dp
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
        LaunchedEffect(albumKeys) {
            scrollState.stopScroll()
            val restored = albumKeys.indexOf(focusedAlbumKey)
            position.floatValue = if (restored >= 0) restored.toFloat()
            else position.floatValue.coerceIn(0f, lastPosition)
            snapshotFlow { position.floatValue.roundToInt().coerceIn(albums.indices) }
                .collect { focusedAlbumKey = albumKeys[it] }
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
                            enabled = active,
                            flingBehavior = flingBehavior,
                            interactionSource = dragInteraction,
                        )
                        .padding(top = sceneTopPadding),
                ) {
                    // Render the actual cover stack, so transformed side covers are never
                    // recycled or clipped according to an unrelated pager slot.
                    val visiblePages = maxOf(0, center - 3)..minOf(albums.lastIndex, center + 3)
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
                            Column(
                                modifier = Modifier.align(Alignment.TopCenter).width(coverSize)
                                    .zIndex(-abs(page - center).toFloat()).graphicsLayer {
                                        val distance = page - position.floatValue
                                        val depth = abs(distance)
                                        val focusDistance = depth.coerceAtMost(1f)
                                        val worldAngle = -distance.coerceIn(-1f, 1f) * AlbumShelfSideAngle
                                        val angleRadians = worldAngle * (PI / 180.0).toFloat()
                                        val scale = (1f - focusDistance * (1f - AlbumShelfSideScale)) /
                                            (1f + (depth - focusDistance) * 0.30f)
                                        val rowDistance = AlbumShelfFrontSpread * focusDistance +
                                            AlbumShelfSideSpread * (depth - focusDistance)
                                        val rowX = sign(distance) * rowDistance

                                        // Project every parallel side cover from the same
                                        // camera. A local camera followed by translation
                                        // makes the sides too narrow and almost flat.
                                        val rotatedX = scale * cos(angleRadians)
                                        val rotatedZ = scale * sin(angleRadians)
                                        val projectedX = rotatedX - rowX * rotatedZ / AlbumShelfCameraDepth
                                        scaleX = hypot(projectedX, rotatedZ)
                                        scaleY = scale
                                        rotationY = atan2(rotatedZ, projectedX) * (180.0 / PI).toFloat()
                                        translationX = rowX * size.width + edgeTranslation
                                        val verticalPivotShift = focusDistance * 0.035f / AlbumShelfSideScale * size.width
                                        translationY = verticalPivotShift
                                        cameraDistance = size.width * AlbumShelfCameraDepth / AlbumShelfCameraUnit
                                        // Anchor perspective to the artwork, so the mirrored
                                        // image continues its slanted bottom edge below it.
                                        transformOrigin = TransformOrigin(
                                            0.5f,
                                            (size.width * 0.5f - verticalPivotShift) / size.height,
                                        )
                                        alpha = 1f
                                        shadowElevation = 0f
                                        clip = false
                                    },
                            ) {
                                Card(
                                    cornerRadius = AlbumShelfCoverCorner,
                                    insideMargin = PaddingValues(0.dp),
                                    colors = cardGlassColors(),
                                    modifier = Modifier.size(coverSize).musicContainerSource(
                                        destination = MusicContainerDestination.Album(
                                            album.name, album.artist, album.albumId, album.pluginId,
                                            album.albumMid, collectedAlbum = album, cover = cover.orEmpty(),
                                        ),
                                        sourceKey = "shelf:${album.key}", cornerRadius = AlbumShelfCoverCorner,
                                        previewCover = cover,
                                    ).clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        if (active && !scrollState.isScrollInProgress) {
                                            if (center == page) onOpen(album)
                                            else scrollToAlbum(page)
                                        }
                                    },
                                ) {
                                    NetCover(cover, modifier = Modifier.fillMaxSize(), corner = AlbumShelfCoverCorner,
                                        contentDescription = album.name, maxSize = CoverSize.MEDIUM.decode,
                                        pinned = true, active = active)
                                }
                                Spacer(Modifier.height(reflectionGap))
                                ShelfArtworkReflection(artwork, reflectionHeight, dark)
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(sceneTopPadding + coverSize + reflectionGap + reflectionHeight + 10.dp))
                    Text(selected.artist, color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        fontSize = 13.sp, lineHeight = 18.sp, minLines = 1,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(selected.name, color = MiuixTheme.colorScheme.onSurface,
                        fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, minLines = 1,
                        textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(20.dp))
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
