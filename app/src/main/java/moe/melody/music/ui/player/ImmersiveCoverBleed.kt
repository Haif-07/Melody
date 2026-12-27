package moe.melody.music.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
internal fun ImmersiveCoverBleed(
    bitmap: ImageBitmap?,
    referenceBounds: () -> Rect,
    bounds: () -> Rect,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
) {
    val image = bitmap ?: return

    val contentFade = remember(image) { Animatable(0.72f) }
    LaunchedEffect(image) {
        contentFade.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
    }

    val density = LocalDensity.current
    val blurPx = with(density) { BleedBlurRadius.toPx() }
    val blur = remember(blurPx) { BlurEffect(blurPx, blurPx, TileMode.Clamp) }

    Box(
        modifier = modifier

            .fillMaxWidth()
            .height(BleedBandHeight)
            .graphicsLayer {
                val rect = bounds()
                val reference = referenceBounds()
                val a = alpha()
                val sx = rect.width / reference.width.coerceAtLeast(1f)
                val sy = rect.height / reference.height.coerceAtLeast(1f)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = sx
                scaleY = sy
                translationX = rect.center.x - reference.center.x * sx
                translationY = rect.bottom - rect.height * ImmersiveCoverFeather * BleedAnchor
                this.alpha = a * contentFade.value * 0.32f
                compositingStrategy = CompositingStrategy.Offscreen

                renderEffect = blur
            }
            .drawWithCache {
                val imageSize = IntSize(image.width, image.height)
                val band = size.height.coerceAtLeast(1f)
                var maskHeight = Float.NaN
                var mask: Brush? = null
                onDrawBehind {
                    // Draw at the page's resting size. Expansion transforms the cached blurred layer.
                    val rect = referenceBounds()
                    val featherStart = rect.height * ImmersiveCoverFeather
                    val top = rect.bottom - featherStart * BleedAnchor

                    val scale = max(rect.width / image.width, rect.height / image.height)
                    val drawWidth = image.width * scale
                    val drawHeight = image.height * scale
                    drawImage(
                        image = image,
                        srcOffset = IntOffset.Zero,
                        srcSize = imageSize,
                        dstOffset = IntOffset(
                            (rect.center.x - drawWidth / 2f).roundToInt(),
                            (rect.center.y - drawHeight / 2f - top).roundToInt(),
                        ),
                        dstSize = IntSize(drawWidth.roundToInt(), drawHeight.roundToInt()),
                        filterQuality = FilterQuality.Low,
                    )

                    if (maskHeight != rect.height) {
                        val fadeInEnd = (featherStart * (BleedAnchor - 1f)).coerceAtLeast(1f)
                        // Finish at the cover's lower edge so its colours do not wash over the controls.
                        val skirt = featherStart.coerceAtLeast(1f)
                        val stops = Array(TailStopCount) { index ->
                            val t = index / (TailStopCount - 1f)
                            val y = t * band
                            val rise = smoothstep((y / fadeInEnd).coerceIn(0f, 1f))
                            val fall = if (y <= fadeInEnd) {
                                0f
                            } else {
                                smoothstep(((y - fadeInEnd) / skirt).coerceIn(0f, 1f))
                            }
                            t to Color.Black.copy(alpha = (rise * (1f - fall)).coerceIn(0f, 1f))
                        }
                        mask = Brush.verticalGradient(*stops, endY = band)
                        maskHeight = rect.height
                    }
                    drawRect(
                        brush = checkNotNull(mask),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    )
}

internal const val ImmersiveCoverFeather = 0.18f

private const val TailStopCount = 13

private const val BleedAnchor = 1.35f

internal fun smoothstep(t: Float): Float = t * t * (3f - 2f * t)

private val BleedBandHeight = 160.dp

private val BleedBlurRadius = 24.dp

internal fun immersiveFeatherBrush(
    feather: Float,
    startY: Float = 0f,
    endY: Float = Float.POSITIVE_INFINITY,
    featherTop: Boolean = true,
): Brush {
    val edge = feather.coerceIn(0f, 0.5f)
    val topEdge = (edge * 1.35f).coerceAtMost(0.5f)
    if (edge <= 0.001f) {
        return Brush.verticalGradient(
            0f to Color.Black,
            1f to Color.Black,
            startY = startY,
            endY = endY,
        )
    }
    val stops = ArrayList<Pair<Float, Color>>(TailStopCount * 2)
    if (featherTop) {
        for (index in 0 until TailStopCount) {
            val t = index / (TailStopCount - 1f)
            stops += (topEdge * t) to Color.Black.copy(alpha = smoothstep(t))
        }
    } else {
        stops += 0f to Color.Black
    }
    for (index in 0 until TailStopCount) {
        val t = index / (TailStopCount - 1f)
        stops += ((1f - edge) + edge * t) to Color.Black.copy(alpha = 1f - smoothstep(t))
    }
    return Brush.verticalGradient(*stops.toTypedArray(), startY = startY, endY = endY)
}
