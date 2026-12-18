package moe.melody.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.music.LyricLine
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.PlaybackController
import top.yukonga.miuix.kmp.basic.Text

private val LyricsInnerPadding = 8.dp
private val LyricsKeepAliveZone = 100.dp

private const val FOLLOW_RESUME_DELAY_MS = 5_000L
private const val LYRIC_RETURN_SCROLL_MS = 640
private const val LYRIC_RETURN_SCROLL_TIMEOUT_MS = 1_200L

private fun lyricLineRenderPositionMs(
    lineIndex: Int,
    displayedPositionMs: Float,
    outgoingSeekLineIndex: Int,
    outgoingSeekPositionMs: Float,
): Float = if (lineIndex == outgoingSeekLineIndex) outgoingSeekPositionMs else displayedPositionMs

private fun lyricOutgoingSeekCanClear(
    lineIndex: Int,
    outgoingSeekLineIndex: Int,
    currentLineIndex: Int,
    settledAlpha: Float,
): Boolean = lineIndex == outgoingSeekLineIndex &&
    currentLineIndex != lineIndex &&
    settledAlpha <= LyricRowRestingAlpha + 0.002f

@Composable
fun HyperLyricsView(
    lines: List<LyricLine>,
    currentIndex: Int,
    showTranslation: Boolean,
    centered: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    horizontalInset: Dp? = null,
    bottomReserve: Dp = 0.dp,
    viewportTopInset: Dp = 0.dp,
    viewportBottomInset: Dp = 0.dp,
    viewportImmersiveAlpha: State<Float>? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val settings by MusicLibrary.settings.collectAsState()
    val playback by rememberLyricPlaybackMetadata()
    val isPlaying = playback.isPlaying
    val durationMs = playback.durationMs
    val baseFontSize = settings.lyricFontSize

    val displayLines = rememberLyricDisplayLines(lines, durationMs, settings.estimatePlainLyricHighlight)
    val hasWordLyrics = remember(displayLines) { displayLines.any { it.words.isNotEmpty() } }
    var pendingSeekKey by remember(lines) { mutableIntStateOf(0) }
    var pendingSeekMs by remember(lines) { mutableStateOf(0L) }
    val latestPendingSeekKey = rememberUpdatedState(pendingSeekKey)
    val latestPendingSeekMs = rememberUpdatedState(pendingSeekMs)
    val pendingSeekPosition = remember(lines) {
        derivedStateOf { if (pendingSeekKey > 0) pendingSeekMs else null }
    }
    val wordClock = rememberLyricPlaybackPosition(playback, hasWordLyrics, pendingSeekPosition)
    fun displayedWordPositionMs(): Float =
        if (latestPendingSeekKey.value > 0) latestPendingSeekMs.value.toFloat()
        else wordClock.floatValue

    LaunchedEffect(pendingSeekKey) {
        if (pendingSeekKey == 0) return@LaunchedEffect
        val target = pendingSeekMs
        PlaybackController.state.first { (it.positionMs - target).let { d -> d in -250L..250L } }
        withFrameMillis { }
        pendingSeekKey = 0
    }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = currentIndex.coerceIn(0, lines.lastIndex.coerceAtLeast(0)),
    )

    val motion = remember(lines) { LyricRowMotion() }
    val translationMotion = remember(lines) { LyricTranslationMotion(showTranslation) }
    LaunchedEffect(lines, showTranslation) {
        if (lines.any { it.translation.isNotBlank() || it.roman.isNotBlank() }) {
            translationMotion.transitionTo(showTranslation)
        }
    }

    var isUserBrowsing by remember(lines) { mutableStateOf(false) }
    var positioned by remember(lines) { mutableStateOf(false) }
    var followResumeKey by remember(lines) { mutableStateOf(0) }

    var lastFocusIndex by remember(lines) { mutableIntStateOf(currentIndex) }

    var outgoingSeekPositions by remember(lines) { mutableStateOf(emptyMap<Int, Float>()) }

    var retainedTravelPx by remember(lines) { mutableFloatStateOf(0f) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val keepAliveZonePx = with(density) { LyricsKeepAliveZone.roundToPx() }
    val topInsetPx = with(density) { viewportTopInset.toPx() }
    val visibleHeightPx = (viewportHeightPx - topInsetPx -
        with(density) { viewportBottomInset.toPx() }).coerceAtLeast(0f)
    val followTopPx = topInsetPx + minOf(with(density) { 40.dp.toPx() }, visibleHeightPx * 0.18f)
    val followCenterOffsetPx = followTopPx - viewportHeightPx / 2f
    val trailingSpacePx = (-followCenterOffsetPx).coerceAtLeast(0f).roundToInt()

    val revealAlpha = remember(lines) { Animatable(0f) }
    LaunchedEffect(lines) {
        revealAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
    }
    val browsingState = rememberUpdatedState(isUserBrowsing)
    val scrollInCode = remember { mutableStateOf(false) }
    val isManualScrolling by remember {
        derivedStateOf { listState.isScrollInProgress && !scrollInCode.value }
    }

    val lifecycleOwner = LocalContext.current as? androidx.lifecycle.LifecycleOwner
    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }
    var appliedResumeTick by remember { mutableIntStateOf(0) }

    val browsingModifier = Modifier.pointerInput(lines) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            var movement = Offset.Zero
            var browsingStarted = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.changedToUpIgnoreConsumed()) break
                movement += change.position - change.previousPosition
                if (!browsingStarted) {
                    if (abs(movement.x) > viewConfiguration.touchSlop &&
                        abs(movement.x) >= abs(movement.y)
                    ) break
                    if (abs(movement.y) > viewConfiguration.touchSlop &&
                        abs(movement.y) > abs(movement.x)
                    ) {
                        browsingStarted = true
                        isUserBrowsing = true
                    }
                }
            }
        }
    }

    LaunchedEffect(isManualScrolling, isUserBrowsing, isPlaying) {
        if (!isPlaying || isManualScrolling || !isUserBrowsing) return@LaunchedEffect
        delay(FOLLOW_RESUME_DELAY_MS)
        if (!isManualScrolling && isUserBrowsing) {
            isUserBrowsing = false
            followResumeKey++
        }
    }

    LaunchedEffect(currentIndex, lines, followResumeKey, resumeTick, viewportHeightPx, followTopPx) {
        if (currentIndex !in lines.indices || viewportHeightPx == 0) return@LaunchedEffect
        val instantReanchor = resumeTick != appliedResumeTick
        appliedResumeTick = resumeTick
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        if (isManualScrolling) {
            snapshotFlow { isManualScrolling }.first { !it }
        }
        if (browsingState.value && !instantReanchor) {
            val consumed = listState.dispatchRawDelta(-motion.offset(lastFocusIndex))
            motion.absorbScroll(consumed)
            retainedTravelPx = maxOf(
                retainedTravelPx,
                motion.retainedTravel(LYRIC_CENTERING_BASE_STIFFNESS),
            )
            positioned = true
            return@LaunchedEffect
        }

        var animateCentering = false
        var centeringSpringStiffness = LYRIC_CENTERING_BASE_STIFFNESS
        var visibleRowOrder = emptyList<Int>()
        var placementCommitted = false

        if (instantReanchor) {
            retainedTravelPx = 0f
            isUserBrowsing = false
            if (positioned && revealAlpha.value < 1f) revealAlpha.snapTo(1f)
        } else if (listState.layoutInfo.visibleItemsInfo.none { it.index == currentIndex }) {
            scrollInCode.value = true
            try {
                withTimeoutOrNull(LYRIC_RETURN_SCROLL_TIMEOUT_MS) {
                    listState.animateScrollToItem(currentIndex.coerceAtMost(lines.lastIndex))
                    val info = listState.layoutInfo
                    val item = info.visibleItemsInfo.firstOrNull { it.index == currentIndex }
                    if (item != null) {
                        val d = lyricCenterScrollDelta(
                            itemOffset = item.offset,
                            anchorFromItemTopPx = 0f,
                            viewportStartOffset = info.viewportStartOffset,
                            viewportEndOffset = info.viewportEndOffset,
                            centerOffsetPx = followCenterOffsetPx,
                        )
                        if (abs(d) > 0.5f) {
                            listState.animateScrollBy(
                                d,
                                tween(LYRIC_RETURN_SCROLL_MS, easing = FastOutSlowInEasing),
                            )
                        }
                    }
                }
            } finally {
                scrollInCode.value = false
            }
        }
        try {
            scrollInCode.value = true

            val layoutInfo = listState.layoutInfo
            val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == currentIndex }
            animateCentering = positioned && !instantReanchor
            val gapMs = lines.getOrNull(currentIndex + 1)?.timeMs?.minus(lines[currentIndex].timeMs)
            centeringSpringStiffness = lyricCenteringSpringStiffness(gapMs)
            val estimatedItemSize = layoutInfo.visibleItemsInfo
                .map { it.size }
                .average()
                .takeIf { !it.isNaN() }
                ?.roundToInt()
                ?: with(density) { 64.dp.roundToPx() }
            val itemSize = targetItem?.size ?: estimatedItemSize
            val anchor = 0f
            val measuredScrollDelta = targetItem?.let { visibleTarget ->
                lyricCenterScrollDelta(
                    itemOffset = visibleTarget.offset,
                    anchorFromItemTopPx = anchor,
                    viewportStartOffset = layoutInfo.viewportStartOffset,
                    viewportEndOffset = layoutInfo.viewportEndOffset,
                    centerOffsetPx = followCenterOffsetPx,
                )
            }
            val offscreenCenteringTravelPx = lyricOffscreenTranslationDistance(
                viewportStartOffset = 0,
                viewportEndOffset = viewportHeightPx + keepAliveZonePx * 2,
                itemSize = itemSize,
            )
            val previousTranslation = motion.offset(currentIndex)
            val requestedTranslation = if (animateCentering) {
                val translationStart = lyricProgrammaticTranslationStart(
                    currentTranslationY = previousTranslation,
                    measuredScrollDelta = measuredScrollDelta,
                    targetRenderIndex = currentIndex,
                    previousRenderIndex = lastFocusIndex,
                    offscreenTravelPx = offscreenCenteringTravelPx,
                )

                retainedTravelPx = maxOf(
                    retainedTravelPx,
                    motion.retainedTravel(centeringSpringStiffness) +
                        abs(translationStart - previousTranslation),
                    lyricRetainedTravelPx(
                        translationStartPx = translationStart,
                        velocityPxPerSecond = motion.velocity(currentIndex),
                        stiffness = centeringSpringStiffness,
                    ),
                )
                translationStart
            } else {
                retainedTravelPx = 0f
                0f
            }
            val reservePx = keepAliveZonePx + retainedTravelPx.roundToInt()

            withTimeoutOrNull(1_000L) {
                snapshotFlow { listState.layoutInfo }.first { measured ->
                    lyricRetentionIsMeasured(
                        viewportHeightPx = viewportHeightPx,
                        reservePx = reservePx,
                        measuredHeightPx = measured.viewportSize.height,
                        beforePaddingPx = measured.beforeContentPadding,
                        afterPaddingPx = measured.afterContentPadding,
                        afterPaddingExtraPx = trailingSpacePx,
                    )
                }
            }

            val readyLayout = listState.layoutInfo
            val readyTarget = readyLayout.visibleItemsInfo.firstOrNull { it.index == currentIndex }
            val previousVisualOffsets = readyLayout.visibleItemsInfo.associate { item ->
                item.index to item.offset + motion.offset(item.index)
            }
            val viewportStart = readyLayout.viewportStartOffset + reservePx
            visibleRowOrder = lyricVisibleRowOrder(
                rows = readyLayout.visibleItemsInfo.map { item ->
                    LyricVisualRow(
                        index = item.index,
                        top = previousVisualOffsets.getValue(item.index),
                        height = item.size,
                    )
                },
                viewportStart = viewportStart.toFloat(),
                viewportEnd = viewportStart + viewportHeightPx.toFloat(),
            )
            val placementTranslation = motion.offset(currentIndex)
            val placementVelocity = motion.velocity(currentIndex)

            listState.scrollToItem(
                index = currentIndex,
                scrollOffset = lyricTargetScrollOffset(
                    anchorFromItemTopPx = anchor,
                    viewportStartOffset = readyLayout.viewportStartOffset,
                    viewportEndOffset = readyLayout.viewportEndOffset,
                    centerOffsetPx = followCenterOffsetPx,
                ),
            )

            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == currentIndex }?.let { centeredItem ->
                val centeredLayoutInfo = listState.layoutInfo
                val correction = lyricCenterScrollDelta(
                    itemOffset = centeredItem.offset,
                    anchorFromItemTopPx = 0f,
                    viewportStartOffset = centeredLayoutInfo.viewportStartOffset,
                    viewportEndOffset = centeredLayoutInfo.viewportEndOffset,
                    centerOffsetPx = followCenterOffsetPx,
                )
                if (abs(correction) > 0.5f) {
                    listState.scrollToItem(
                        index = currentIndex,
                        scrollOffset = lyricTargetScrollOffset(
                            anchorFromItemTopPx = 0f,
                            viewportStartOffset = centeredLayoutInfo.viewportStartOffset,
                            viewportEndOffset = centeredLayoutInfo.viewportEndOffset,
                            centerOffsetPx = followCenterOffsetPx,
                        ),
                    )
                }
            }
            val placedOffsets = listState.layoutInfo.visibleItemsInfo
                .associate { item -> item.index to item.offset }
            motion.place(
                previousVisualOffsets = previousVisualOffsets,
                placedOffsets = placedOffsets,
                fallbackTranslation = lyricActualPlacementTranslation(
                    previousTranslationPx = placementTranslation,
                    previousTargetOffsetPx = readyTarget?.offset,
                    placedTargetOffsetPx = placedOffsets[currentIndex],
                    offscreenTranslationPx = requestedTranslation,
                ),
                fallbackVelocity = placementVelocity,
                animate = animateCentering,
            )
            placementCommitted = true
        } finally {
            scrollInCode.value = false
        }
        if (!placementCommitted) return@LaunchedEffect
        positioned = true
        lastFocusIndex = currentIndex
        if (animateCentering) {
            motion.settle(centeringSpringStiffness, visibleRowOrder, cascade = true)
            retainedTravelPx = 0f
        }
    }

    val blurEnabled = isPlaying && settings.advancedMaterial && !isUserBrowsing

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewportHeightPx = it.height }
            .then(browsingModifier),
    ) {
        val listContentPadding = remember(
            density,
            horizontalInset,
            centered,
            maxWidth,
            trailingSpacePx,
        ) {
            val sideInset = horizontalInset
                ?: if (centered) LyricsInnerPadding else maxWidth * (1f - CoverSizeFraction) / 2f
            object : PaddingValues {
                override fun calculateLeftPadding(layoutDirection: LayoutDirection) = sideInset
                override fun calculateRightPadding(layoutDirection: LayoutDirection) = sideInset
                override fun calculateTopPadding() = verticalPadding()
                override fun calculateBottomPadding() = verticalPadding() + with(density) { trailingSpacePx.toDp() }

                private fun verticalPadding() = with(density) {
                    (viewportHeightPx / 2f + keepAliveZonePx + retainedTravelPx.roundToInt()).toDp()
                }
            }
        }

        if (lines.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "暂无歌词",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val fallbackImmersive = remember { mutableFloatStateOf(0f) }
            val immersiveAlpha = viewportImmersiveAlpha ?: fallbackImmersive
            val viewportTapAllowed = remember { mutableStateOf(true) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = revealAlpha.value }
                    .then(
                        Modifier.portraitLyricViewport(
                            topInset = viewportTopInset,
                            bottomInset = viewportBottomInset,
                            immersiveAlpha = immersiveAlpha,
                        ),
                    )
                    .lyricViewportHitGuard(
                        topInset = viewportTopInset,
                        bottomInset = viewportBottomInset,
                        immersiveAlpha = immersiveAlpha,
                        allowed = viewportTapAllowed,
                    ),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = -topInsetPx * immersiveAlpha.value
                        }
                        .lyricRetentionLayout { keepAliveZonePx + retainedTravelPx.roundToInt() },
                    contentPadding = listContentPadding,
                    horizontalAlignment = if (centered) {
                        Alignment.CenterHorizontally
                    } else {
                        Alignment.Start
                    },
                ) {
                    items(
                        count = lines.size,
                        key = { i -> "${lines[i].timeMs}_$i" },
                        contentType = { "lyric" },
                    ) { i ->
                        val preservesOutgoingSeekProgress = i != currentIndex && i in outgoingSeekPositions
                        LyricRow(
                            line = displayLines[i],
                            distance = abs(i - currentIndex),
                            isCurrent = i == currentIndex,
                            translationMotion = translationMotion,
                            centered = centered,
                            baseFontSize = baseFontSize,
                            baseFontWeight = settings.lyricFontWeight,
                            showRoman = settings.showLyricRoman,
                            romanMode = settings.lyricRomanMode,
                            density = density,
                            layoutDirection = layoutDirection,
                            blurEnabled = blurEnabled,
                            shift = { motion.offset(i) },
                            wordByWord = hasWordLyrics,
                            wordPosition = {
                                lyricLineRenderPositionMs(
                                    lineIndex = i,
                                    displayedPositionMs = displayedWordPositionMs(),
                                    outgoingSeekLineIndex = if (preservesOutgoingSeekProgress) i else -1,
                                    outgoingSeekPositionMs = outgoingSeekPositions[i] ?: 0f,
                                )
                            },
                            seekEnabled = { viewportTapAllowed.value },
                            onSeek = { time ->
                                val leavingTime = displayedWordPositionMs()
                                outgoingSeekPositions = (outgoingSeekPositions +
                                    (currentIndex to leavingTime)) - i
                                isUserBrowsing = false
                                pendingSeekMs = time
                                pendingSeekKey += 1
                                wordClock.floatValue = time.toFloat()
                                onSeek(time)
                            },
                            onAlphaSettled = { settledAlpha ->
                                if (
                                    lyricOutgoingSeekCanClear(
                                        lineIndex = i,
                                        outgoingSeekLineIndex = if (i in outgoingSeekPositions) i else -1,
                                        currentLineIndex = currentIndex,
                                        settledAlpha = settledAlpha,
                                    )
                                ) {
                                    outgoingSeekPositions = outgoingSeekPositions - i
                                }
                            },
                            onDismiss = onDismiss,
                        )
                    }
                }
            }
        }
    }
}
