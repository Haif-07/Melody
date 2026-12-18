package moe.melody.music.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.melody.music.ui.theme.extractArtworkColor
import kotlin.math.abs
import kotlin.math.sign

@Composable
internal fun rememberAlbumShelfSpineColor(artwork: ImageBitmap?, dark: Boolean): Color {
    val fallback = if (dark) Color(0xFF47474E) else Color(0xFFBCBDC2)
    var color by remember(artwork, fallback) { mutableStateOf(fallback) }
    LaunchedEffect(artwork, fallback) {
        val bitmap = artwork ?: return@LaunchedEffect
        color = withContext(Dispatchers.Default) {
            runCatching { bitmap.asAndroidBitmap().extractArtworkColor() }.getOrNull()
        } ?: fallback
    }
    return color
}

/** Decoration remains outside the front face's layout and touch bounds. */
internal fun Modifier.albumShelfSleeve(
    corner: Dp,
    spineColor: Color,
    dark: Boolean,
    distance: () -> Float,
): Modifier = drawWithCache {
    val radius = CornerRadius(corner.toPx())
    val thickness = 1.35.dp.toPx()
    val lowerEdge = 0.35.dp.toPx()
    val spine = if (dark) lerp(spineColor, Color.Black, 0.18f)
        else lerp(spineColor, Color.White, 0.14f)
    val spineLight = lerp(spine, Color.White, 0.12f)
    val spineBrush = Brush.verticalGradient(
        0f to spineLight,
        0.20f to spine,
        1f to lerp(spine, Color.Black, 0.10f),
        endY = size.height,
    )
    val groundCenter = Offset(size.width * 0.5f, size.height + 2.dp.toPx())
    val groundRadius = size.width * 0.48f
    val ground = Brush.radialGradient(
        0f to Color.Black.copy(alpha = if (dark) 0.30f else 0.15f),
        0.50f to Color.Black.copy(alpha = if (dark) 0.12f else 0.05f),
        1f to Color.Transparent,
        center = groundCenter,
        radius = groundRadius,
    )
    val groundScale = (9.dp.toPx() / size.width).coerceIn(0.02f, 0.12f)
    onDrawBehind {
        val offset = distance().coerceIn(-1f, 1f)
        scale(scaleX = 1f, scaleY = groundScale, pivot = groundCenter) {
            drawCircle(ground, radius = groundRadius, center = groundCenter)
        }
        drawRoundRect(
            brush = spineBrush,
            topLeft = Offset(sign(offset) * thickness * abs(offset), lowerEdge),
            size = Size(size.width, size.height),
            cornerRadius = radius,
        )
    }
}

internal fun Modifier.albumShelfFaceLighting(
    corner: Dp,
    distance: () -> Float,
): Modifier = drawWithCache {
    val radius = CornerRadius(corner.toPx())
    val rim = Stroke(0.45.dp.toPx())
    val topLight = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.16f),
        0.26f to Color.White.copy(alpha = 0.04f),
        0.65f to Color.Transparent,
        1f to Color.Transparent,
        endY = size.height,
    )
    val bottomShade = Brush.verticalGradient(
        0f to Color.Transparent,
        0.72f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.14f),
        endY = size.height,
    )
    val leftLight = Brush.horizontalGradient(
        0f to Color.White.copy(alpha = 0.06f),
        0.26f to Color.Transparent,
        1f to Color.Transparent,
        endX = size.width,
    )
    val rightShade = Brush.horizontalGradient(
        0f to Color.Transparent,
        0.65f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.06f),
        endX = size.width,
    )
    onDrawWithContent {
        drawContent()
        val offset = distance().coerceIn(-1f, 1f)
        val depth = abs(offset)
        drawRoundRect(Color.Black.copy(alpha = depth * 0.04f), cornerRadius = radius)
        drawRoundRect(leftLight, cornerRadius = radius, alpha = 0.25f + depth * 0.75f)
        drawRoundRect(rightShade, cornerRadius = radius, alpha = 0.30f + depth * 0.70f)
        drawRoundRect(topLight, cornerRadius = radius, style = rim)
        drawRoundRect(bottomShade, cornerRadius = radius, style = rim)
    }
}
