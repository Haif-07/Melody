package moe.melody.music.ui.player

import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.PorterDuff
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.random.Random

private val TextureBackgroundFallback = Color(0xFF6E6E73)

@Composable
internal fun ImmersiveTextureBackground(palette: AlbumPalette?, contentTop: () -> Float = { 0f }) {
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
    val lightCorrection by animateFloatAsState(
        targetValue = texture?.lightCorrection ?: 0f,
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        label = "textureBgLightCorrection",
    )
    val light = surface.luminance() > 0.36f
    val grain = remember {
        val random = Random(42)
        List(1200) { Offset(random.nextFloat(), random.nextFloat()) }
    }
    Box(Modifier.fillMaxSize().drawWithCache {
        val coverBottom = minOf(size.width, size.height * 0.60f)
        // Preserve the accepted long blend for normal covers. A nearly white cover
        // reaches its gently shaded surface before the title without darkening every cover.
        val originalEndPx = (coverBottom + size.width * 0.58f).coerceAtMost(size.height)
        val originalStartPx = coverBottom * 0.82f
        val titleTop = contentTop().takeIf { it > 0f } ?: size.height * 0.52f
        val correctedEndPx = minOf(coverBottom + size.width * 0.18f, titleTop - size.width * 0.04f)
            .coerceIn(0f, size.height)
        val correctedStartPx = minOf(originalStartPx, correctedEndPx - size.width * 0.18f)
            .coerceAtLeast(0f)
        val seamStartPx = originalStartPx + (correctedStartPx - originalStartPx) * lightCorrection
        val seamEndPx = originalEndPx + (correctedEndPx - originalEndPx) * lightCorrection
        val seamStart = seamStartPx / size.height
        val seamEnd = seamEndPx / size.height
        val base = Brush.verticalGradient(
            0f to edge,
            seamStart to edge,
            seamEnd to surface,
            1f to surface,
        )
        // Extend the left/right edge as one continuous field, then fade it downwards.
        // Radial washes produced visible circular spotlights on high-contrast covers.
        val sideWash = ShaderBrush(
            ComposeShader(
                LinearGradient(
                    0f, 0f, size.width, 0f,
                    intArrayOf(left.copy(alpha = 0.56f).toArgb(), surface.copy(alpha = 0.18f).toArgb(),
                        right.copy(alpha = 0.56f).toArgb()),
                    floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
                ),
                LinearGradient(
                    0f, 0f, 0f, size.height,
                    intArrayOf(Color.White.toArgb(), Color.White.toArgb(),
                        Color.Transparent.toArgb(), Color.Transparent.toArgb()),
                    floatArrayOf(0f, seamStart, seamEnd, 1f), Shader.TileMode.CLAMP,
                ),
                PorterDuff.Mode.DST_IN,
            ),
        )
        val grainColor = (if (light) Color.Black else Color.White).copy(alpha = 0.025f)
        val points = grain.map { point -> Offset(point.x * size.width, point.y * size.height) }
        val grainWidth = 0.9.dp.toPx()
        onDrawBehind {
            drawRect(base)
            drawRect(sideWash)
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
