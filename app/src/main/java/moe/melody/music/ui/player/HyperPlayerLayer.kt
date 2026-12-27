package moe.melody.music.ui.player
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.activity.compose.BackHandler
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.RoundedCorner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.min
import moe.melody.music.music.MusicLibrary
import moe.melody.music.ui.components.floatingBarGlass
import moe.melody.music.ui.components.floatingBarShadow
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.utils.rememberImmersiveCoverAllowed
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.material.GlassShape
import kotlin.math.roundToInt

private const val ScreenCornerCutoff = 0.999f

@Composable
fun HyperPlayerLayer(
    state: HyperPlayerState,
    modifier: Modifier = Modifier,

    contentBackdrop: LayerBackdrop? = null,
    glassBackdrop: Backdrop? = null,
    onOpenQueue: () -> Unit = {},
    onMore: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},

    queueExpand: () -> Float = { 1f },
) {
    BackHandler(enabled = state.isExpanded) {
        state.collapse()
    }

    val sheet = state.sheet
    val settings by MusicLibrary.settings.collectAsState()

    val immersiveCoverAllowed = rememberImmersiveCoverAllowed()
    val textureMode = settings.playerBackground == "texture"
    val fullCover = (settings.immersiveCover || textureMode) && immersiveCoverAllowed
    val mounted by remember { derivedStateOf { sheet.isMounted } }

    val spin = coverSpinEnabled(settings)

    val playing by remember { derivedStateOf { state.isPlaying } }
    CoverSpinDriver(
        enabled = spin,
        playing = playing,

        frozen = {
            val p = sheet.progress
            p > 0.002f && p < 0.998f
        },
    )

    if (!mounted) return

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val windowWidth = constraints.maxWidth
        val windowHeight = constraints.maxHeight
        val windowWidthPx = windowWidth.toFloat()
        val windowHeightPx = windowHeight.toFloat()

        SideEffect {
            sheet.windowWidth = windowWidthPx
            sheet.windowHeight = windowHeightPx
        }

        val transform = remember { SheetTransform() }
        val advancedMaterial = LocalAdvancedMaterialEnabled.current

        val bar = sheet.barBounds
        val barHeight = if (bar.height > 0f) with(density) { bar.height.toDp() } else MiniPlayerHeight
        val barWidth = if (bar.width > 0f) {
            with(density) { bar.width.toDp() }
        } else {
            with(density) { windowWidthPx.toDp() * MiniPlayerWidthFraction }
        }
        val barCornerPx = if (bar.height > 0f) minOf(bar.height, bar.width) / 2f else 0f

        val barArtworkCornerPx = if (settings.coverCircular) {
            barCornerPx
        } else {
            with(density) { CoverRoundedCorner.toPx() }
        }

        val glassVisible by remember { derivedStateOf { sheet.progress < PlayerSheetSpec.HandoffEnd } }
        val shadowVisible by remember { derivedStateOf { sheet.progress < 0.01f } }
        val miniContentVisible by remember { derivedStateOf { sheet.progress < PlayerSheetSpec.MiniContentEnd } }
        val artworkAreaReady by remember(fullCover) {
            derivedStateOf {
                val lyricsPageCollapsing = sheet.isCollapsing &&
                    (sheet.pageArtworkAnchored ||
                        (!fullCover && sheet.pageOnLyricsPage))

                !lyricsPageCollapsing &&
                    sheet.isTransitionActive &&
                    sheet.progress > 0.0005f &&
                    sheet.barArtworkBounds.width > 0f &&
                    sheet.pageArtworkBounds.width > 0f
            }
        }
        val artwork = if (artworkAreaReady) PlayerArtwork.peek(state.track.coverUrl)?.first else null

        val screenCornerPx = rememberDeviceCornerPx()
        val deviceCornerPx = if (rememberUsesScreenCorners()) screenCornerPx else 0f

        fun cornerPx(): Float {
            return playerContainerCorner(sheet.progress, barCornerPx, deviceCornerPx)
        }

        CompositionLocalProvider(
            LocalSheetTransform provides transform,
            LocalSharedArtwork provides (artwork != null),
        ) {
            Box(Modifier.fillMaxSize()) {
                if (glassVisible) {
                    PlayerGlassContainer(
                        sheet = sheet,
                        barCornerPx = barCornerPx,
                        deviceCornerPx = deviceCornerPx,
                        backdrop = glassBackdrop,
                        advancedMaterial = advancedMaterial,
                        shadowVisible = shadowVisible,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val path = Path()
                            onDrawWithContent {
                                val rect = sheet.containerRect(sheet.progress.coerceIn(0f, 1f))
                                val radius = CornerRadius(min(cornerPx(), rect.width / 2f))
                                path.rewind()
                                path.addRoundRect(
                                    RoundRect(
                                        left = rect.left,
                                        top = rect.top,
                                        right = rect.right,
                                        bottom = rect.bottom,
                                        topLeftCornerRadius = radius,
                                        topRightCornerRadius = radius,
                                        bottomRightCornerRadius = radius,
                                        bottomLeftCornerRadius = radius,
                                    )
                                )
                                clipPath(path) {
                                    this@onDrawWithContent.drawContent()
                                }
                            }
                        }
                        .graphicsLayer {
                            val p = sheet.progress.coerceIn(0f, 1f)
                            alpha = easeInCubic(
                                (p - PlayerSheetSpec.ContentAppearStart) /
                                    (PlayerSheetSpec.ContentAppearEnd - PlayerSheetSpec.ContentAppearStart),
                            )
                        }
                        .then(
                            if (contentBackdrop != null) {
                                Modifier.layerBackdrop(contentBackdrop)
                            } else {
                                Modifier
                            }
                        )
                        .playerSheetDrag(sheet),
                ) {
                    HyperPlayerPageContent(
                        state = state,
                        onOpenQueue = onOpenQueue,
                        onMore = onMore,
                        onOpenSleepTimer = onOpenSleepTimer,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (miniContentVisible) {
                    MiniPlayerBarContent(
                        state = state,
                        barHeight = barHeight,
                        modifier = Modifier
                            .offset { IntOffset(bar.left.roundToInt(), bar.top.roundToInt()) }
                            .width(barWidth)
                            .height(barHeight)
                            .graphicsLayer {
                                val p = sheet.progress.coerceIn(0f, 1f)
                                alpha = 1f - easeOutCubic(p / PlayerSheetSpec.MiniContentEnd)

                                translationY = sheet.containerRect(p).top - bar.top
                            },
                        coverAlpha = { if (artwork != null) 0f else 1f },
                        interactive = false,
                        onOpenQueue = onOpenQueue,
                        queueExpand = queueExpand,
                    )
                }

                if (artwork != null) {
                    FlyingArtwork(
                        sheet = sheet,
                        bitmap = artwork,
                        barCorner = barArtworkCornerPx,

                        feather = fullCover,
                        textureMode = textureMode,

                        spin = spin,
                    )
                }
            }
        }
    }
}

private fun playerContainerCorner(progress: Float, barCornerPx: Float, deviceCornerPx: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    return if (p >= ScreenCornerCutoff) 0f else lerpF(barCornerPx, deviceCornerPx, p)
}

@Composable
private fun PlayerGlassContainer(
    sheet: PlayerSheetState,
    barCornerPx: Float,
    deviceCornerPx: Float,
    backdrop: Backdrop?,
    advancedMaterial: Boolean,
    shadowVisible: Boolean,
) {
    // Keep animated glass-shape updates in this leaf instead of the full player layer.
    val density = LocalDensity.current
    val corner = with(density) {
        playerContainerCorner(sheet.progress, barCornerPx, deviceCornerPx).toDp()
    }
    val shape = remember(corner) {
        val radius = CornerSize(corner)
        GlassShape(radius, radius, radius, radius, smoothing = 0f)
    }
    Box(
        Modifier
            .offset {
                val rect = sheet.containerRect(sheet.progress.coerceIn(0f, 1f))
                IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
            }
            .layout { measurable, _ ->
                val rect = sheet.containerRect(sheet.progress.coerceIn(0f, 1f))
                val width = rect.width.roundToInt().coerceAtLeast(1)
                val height = rect.height.roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(0, 0) }
            }
            .then(if (shadowVisible) Modifier.floatingBarShadow() else Modifier)
            .clip(RoundedCornerShape(corner))
            .floatingBarGlass(backdrop = backdrop, shape = shape, enabled = advancedMaterial),
    )
}

@Composable
private fun rememberDeviceCornerPx(): Float {
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    return remember(view, configuration.screenWidthDp, configuration.screenHeightDp) {
        (view.rootWindowInsets
            ?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)
            ?.radius ?: 0).toFloat()
    }
}

@Composable
internal fun rememberUsesScreenCorners(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration.screenWidthDp, configuration.screenHeightDp) {
        val activity = context.findActivity() ?: return@remember false
        if (activity.isInMultiWindowMode || activity.isInPictureInPictureMode) return@remember false
        val windowManager = activity.windowManager
        val current = windowManager.currentWindowMetrics.bounds
        val maximum = windowManager.maximumWindowMetrics.bounds
        current.width() >= maximum.width() && current.height() >= maximum.height()
    }
}

private fun Context.findActivity(): Activity? {
    var target: Context? = this
    while (target != null) {
        if (target is Activity) return target
        target = (target as? ContextWrapper)?.baseContext
    }
    return null
}

@Composable
private fun FlyingArtwork(
    sheet: PlayerSheetState,
    bitmap: ImageBitmap,
    barCorner: Float,
    feather: Boolean,
    spin: Boolean,
    textureMode: Boolean = false,
) {
    val bar = sheet.barArtworkBounds
    if (bar.width <= 0f || bar.height <= 0f) return

    val anchored = sheet.pageArtworkAnchored && !sheet.isTransitionActive

    fun frame(): FlightFrame? {
        val progress = sheet.progress.coerceIn(0f, 1f)
        val target = sheet.pageArtworkBounds

        val centerX = if (anchored) {
            target.center.x
        } else {
            lerpF(bar.center.x, target.center.x, easeOutCubic(progress))
        }
        val vertical = lerpF(easeInCubic(progress), progress, 0.4f)
        val centerY = if (anchored) {
            target.center.y + sheet.contentDriftY(progress)
        } else {
            lerpF(bar.center.y, target.center.y, vertical)
        }
        val scale = if (target.width > 0f) {
            if (anchored) target.width / bar.width else lerpF(1f, target.width / bar.width, progress)
        } else {
            1f
        }
        val targetCorner = sheet.pageArtworkCorner.takeIf { it > 0f } ?: barCorner
        val corner = if (anchored) targetCorner else lerpF(barCorner, targetCorner, progress)
        val width = bar.width * scale
        val height = bar.height * scale
        if (width <= 0f || height <= 0f) return null
        return FlightFrame(
            left = centerX - width / 2f,
            top = centerY - height / 2f,
            width = width,
            height = height,
            corner = corner,
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val path = Path()
                val imageSize = IntSize(bitmap.width, bitmap.height)
                val referenceSize = IntSize(
                    bitmap.width,
                    (bitmap.width * bar.height / bar.width).roundToInt().coerceAtLeast(1),
                )
                val crop = max(referenceSize.width.toFloat() / bitmap.width,
                    referenceSize.height.toFloat() / bitmap.height)
                val drawWidth = bitmap.width * crop
                val drawHeight = bitmap.height * crop
                val imageOffset = IntOffset(
                    ((referenceSize.width - drawWidth) / 2f).roundToInt(),
                    ((referenceSize.height - drawHeight) / 2f).roundToInt(),
                )
                val drawSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt())
                val imageLayer = obtainGraphicsLayer()
                val featherLayer = obtainGraphicsLayer().apply {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                var cachedAngle = Float.NaN
                var cachedAmount = Float.NaN
                onDrawBehind {
                    val f = frame() ?: return@onDrawBehind
                    val radius = f.corner.coerceIn(0f, min(f.width, f.height) / 2f)
                    val rect = Rect(f.left, f.top, f.left + f.width, f.top + f.height)
                    path.rewind()
                    path.addRoundRect(
                        RoundRect(
                            left = rect.left,
                            top = rect.top,
                            right = rect.right,
                            bottom = rect.bottom,
                            topLeftCornerRadius = CornerRadius(radius),
                            topRightCornerRadius = CornerRadius(radius),
                            bottomRightCornerRadius = CornerRadius(radius),
                            bottomLeftCornerRadius = CornerRadius(radius),
                        )
                    )

                    val angle = if (spin) CoverSpinClock.angle else 0f
                    val imageChanged = cachedAngle != angle
                    if (imageChanged) {
                        imageLayer.record(density = this@drawWithCache, size = referenceSize) {
                            rotate(angle) {
                                drawImage(
                                    image = bitmap,
                                    srcOffset = IntOffset.Zero,
                                    srcSize = imageSize,
                                    dstOffset = imageOffset,
                                    dstSize = drawSize,
                                    filterQuality = FilterQuality.Low,
                                )
                            }
                        }
                        cachedAngle = angle
                    }
                    val p = sheet.progress.coerceIn(0f, 1f)
                    val amount = if (feather) {
                        ImmersiveCoverFeather * smoothstep(((p - 0.08f) / 0.24f).coerceIn(0f, 1f))
                    } else 0f
                    val masked = amount > 0.001f
                    // Flight bounds only transform these fixed-size layers. Once feathering settles,
                    // the image and its DstIn mask no longer need to be recorded on each frame.
                    if (masked && (cachedAmount != amount || imageChanged)) {
                        val brush = immersiveFeatherBrush(amount,
                            endY = referenceSize.height.toFloat(), featherTop = !textureMode)
                        featherLayer.record(density = this@drawWithCache, size = referenceSize) {
                            drawLayer(imageLayer)
                            if (!textureMode) {
                                drawRect(
                                    color = Color.Black.copy(alpha = 0.08f * amount / ImmersiveCoverFeather),
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                            drawRect(brush = brush, blendMode = BlendMode.DstIn)
                        }
                        cachedAmount = amount
                    }
                    clipPath(path) {
                        withTransform({
                            translate(f.left, f.top)
                            scale(f.width / referenceSize.width,
                                f.height / referenceSize.height, pivot = Offset.Zero)
                        }) {
                            drawLayer(if (masked) featherLayer else imageLayer)
                        }
                    }
                }
            },
    )
}

private data class FlightFrame(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val corner: Float,
)
