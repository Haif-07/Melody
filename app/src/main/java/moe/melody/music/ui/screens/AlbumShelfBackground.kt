package moe.melody.music.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.melody.music.ui.player.AlbumPaletteExtractor
import moe.melody.music.ui.player.ImmersiveCoverPaletteExtractor
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class AlbumShelfBackgroundColors(val top: Color, val bottom: Color) {
    fun wallAt(y: Float): Color = lerp(
        lerp(top, Color.Black, 0.10f),
        lerp(bottom, Color.Black, 0.28f),
        shelfSmoothstep(y),
    )

    fun glowAt(distance: Float): Color = top.copy(alpha = 0.28f * (1f - shelfSmoothstep(distance)))

    fun vignetteAt(x: Float): Color = Color.Black.copy(
        alpha = 0.16f * shelfSmoothstep(abs(x - 0.5f) * 2f),
    )
}

private fun shelfSmoothstep(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

private const val ShelfGradientStops = 65

@Composable
internal fun rememberAlbumShelfBackground(image: ImageBitmap?): AlbumShelfBackgroundColors {
    val fallback = MiuixTheme.colorScheme.surface
    var sampled by remember { mutableStateOf(AlbumShelfBackgroundColors(fallback, fallback)) }
    LaunchedEffect(image) {
        val artwork = image ?: return@LaunchedEffect
        val colors = withContext(Dispatchers.Default) { sampleAlbumShelfBackground(artwork) }
        if (colors != null) sampled = colors
    }
    val top by animateColorAsState(sampled.top, tween(450), label = "albumShelfBackgroundTop")
    val bottom by animateColorAsState(sampled.bottom, tween(450), label = "albumShelfBackgroundBottom")
    return AlbumShelfBackgroundColors(top, bottom)
}

/** Select a main colour from the whole visible square, then shape its gradient with the edges. */
private fun sampleAlbumShelfBackground(image: ImageBitmap): AlbumShelfBackgroundColors? {
    val original = image.asAndroidBitmap()
    val readable = if (original.config == Bitmap.Config.HARDWARE)
        original.copy(Bitmap.Config.ARGB_8888, false) ?: return null else original
    val edge = minOf(readable.width, readable.height)
    val square = Bitmap.createBitmap(readable, (readable.width - edge) / 2,
        (readable.height - edge) / 2, edge, edge)
    val sample = Bitmap.createScaledBitmap(square, 96, 96, true)
    return try {
        val pixels = IntArray(96 * 96)
        sample.getPixels(pixels, 0, 96, 0, 0, 96, 96)
        ImmersiveCoverPaletteExtractor.fromPixels(pixels, 96, 96)?.let {
            // The shared scorer ignores near-black pixels and balances coverage with saturation.
            // Use its sampled dominant colour, keeping white and pale colours eligible.
            val dominant = AlbumPaletteExtractor.paletteOf(sample)?.dominant
                ?: lerp(it.edgeTop, it.edgeBottom, 0.5f)
            val subject = shelfSubjectTone(dominant)
            AlbumShelfBackgroundColors(
                top = lerp(subject, it.edgeTop, 0.15f),
                bottom = lerp(subject, it.edgeBottom, 0.25f),
            )
        }
    } finally {
        if (sample !== square) sample.recycle()
        if (square !== readable) square.recycle()
        if (readable !== original) readable.recycle()
    }
}

private fun shelfSubjectTone(color: Color): Color {
    val brightness = color.red * 0.2126f + color.green * 0.7152f + color.blue * 0.0722f
    if (brightness <= 0.001f || brightness >= 0.22f) return color
    // Lift a dark sampled colour without changing its channel ratios or forcing saturation.
    val exposure = (0.22f / brightness).coerceAtMost(2f)
    return Color(
        red = (color.red * exposure).coerceAtMost(1f),
        green = (color.green * exposure).coerceAtMost(1f),
        blue = (color.blue * exposure).coerceAtMost(1f),
        alpha = color.alpha,
    )
}

@Composable
internal fun AlbumShelfBackground(colors: AlbumShelfBackgroundColors, modifier: Modifier = Modifier) {
    Box(modifier.drawWithCache {
        val wall = Brush.verticalGradient(
            *Array(ShelfGradientStops) { index ->
                val t = index / (ShelfGradientStops - 1f)
                t to colors.wallAt(t)
            },
            endY = size.height,
        )
        val glow = Brush.radialGradient(
            *Array(ShelfGradientStops) { index ->
                val t = index / (ShelfGradientStops - 1f)
                t to colors.glowAt(t)
            },
            center = Offset(size.width * 0.5f, size.height * 0.22f),
            radius = size.width.coerceAtLeast(1f) * 0.65f,
        )
        val vignette = Brush.horizontalGradient(
            *Array(ShelfGradientStops) { index ->
                val t = index / (ShelfGradientStops - 1f)
                t to colors.vignetteAt(t)
            },
            endX = size.width,
        )
        onDrawBehind {
            drawRect(wall)
            drawRect(glow)
            drawRect(vignette)
        }
    })
}
