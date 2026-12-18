package moe.melody.music.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private val TextureBackgroundFallback = Color(0xFF6E6E73)

@Composable
internal fun ImmersiveTextureBackground(palette: AlbumPalette?) {
    val texture = palette?.immersive?.texture
    val edgeTarget = texture?.edge ?: palette?.immersive?.edgeBottom ?: TextureBackgroundFallback
    val fade = tween<Color>(300, easing = FastOutSlowInEasing)
    val edge by animateColorAsState(
        targetValue = edgeTarget,
        animationSpec = fade,
        label = "textureBgEdge",
    )
    val surface by animateColorAsState(
        targetValue = texture?.surface ?: edgeTarget,
        animationSpec = fade,
        label = "textureBgSurface",
    )
    val left by animateColorAsState(
        targetValue = texture?.left ?: edgeTarget,
        animationSpec = fade,
        label = "textureBgLeft",
    )
    val right by animateColorAsState(
        targetValue = texture?.right ?: edgeTarget,
        animationSpec = fade,
        label = "textureBgRight",
    )
    val light = surface.luminance() > 0.36f
    val grain = remember {
        val random = Random(42)
        List(1200) { Offset(random.nextFloat(), random.nextFloat()) }
    }
    Box(Modifier.fillMaxSize().drawWithCache {
        val coverBottom = minOf(size.width, size.height * 0.60f)
        val seamStart = coverBottom * 0.82f / size.height
        val seamEnd = ((coverBottom + size.width * 0.58f) / size.height).coerceAtMost(1f)
        val base = Brush.verticalGradient(
            0f to edge,
            seamStart to edge,
            seamEnd to surface,
            1f to surface,
        )
        val leftWash = Brush.radialGradient(
            0f to left.copy(alpha = 0.76f),
            0.52f to left.copy(alpha = 0.38f),
            1f to Color.Transparent,
            center = Offset(size.width * 0.10f, coverBottom * 1.03f),
            radius = size.width * 0.64f,
        )
        val rightWash = Brush.radialGradient(
            0f to right.copy(alpha = 0.76f),
            0.52f to right.copy(alpha = 0.38f),
            1f to Color.Transparent,
            center = Offset(size.width * 0.90f, coverBottom * 1.03f),
            radius = size.width * 0.64f,
        )
        val grainColor = (if (light) Color.Black else Color.White).copy(alpha = 0.025f)
        val points = grain.map { point -> Offset(point.x * size.width, point.y * size.height) }
        val grainWidth = 0.9.dp.toPx()
        onDrawBehind {
            drawRect(base)
            drawRect(leftWash)
            drawRect(rightWash)
            // Round points preserve the grain diameter while batching the draw call.
            drawPoints(
                points = points,
                pointMode = PointMode.Points,
                color = grainColor,
                strokeWidth = grainWidth,
                cap = StrokeCap.Round,
            )
        }
    })
}
