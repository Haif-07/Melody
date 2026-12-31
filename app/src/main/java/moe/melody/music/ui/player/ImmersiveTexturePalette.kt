package moe.melody.music.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

data class ImmersiveTexturePalette(
    val edge: Color,
    val surface: Color,
    val left: Color,
    val right: Color,
    val lightCorrection: Float = 0f,
)

internal object ImmersiveTexturePaletteExtractor {
    fun fromPixels(pixels: IntArray, width: Int, height: Int): ImmersiveTexturePalette? {
        val edge = sample(pixels, width, height, 0f, 1f, 0.84f, 1f) ?: return null
        val center = sample(pixels, width, height, 0.30f, 0.70f, 0.78f, 1f) ?: edge
        // Side colours must come from the same lower edge being extended, rather than
        // brighter artwork higher up that can turn into detached pools of colour.
        val left = sample(pixels, width, height, 0.04f, 0.48f, 0.84f, 1f) ?: edge
        val right = sample(pixels, width, height, 0.60f, 0.98f, 0.84f, 1f) ?: edge
        val surface = matte(lerp(center, edge, 0.10f))
        // Only washed-out, nearly white lower edges need extra depth. Keep normal
        // coloured covers on the original recipe, including their brighter side washes.
        val brightness = smoothstep(((surface.luminance() - 0.50f) / 0.30f).coerceIn(0f, 1f))
        val chroma = maxOf(surface.red, surface.green, surface.blue) -
            minOf(surface.red, surface.green, surface.blue)
        val neutral = 1f - smoothstep(((chroma - 0.08f) / 0.20f).coerceIn(0f, 1f))
        val correction = brightness * neutral
        return ImmersiveTexturePalette(
            edge = edge,
            surface = softenLightBackground(surface, correction),
            left = softenLightBackground(matte(left), correction),
            right = softenLightBackground(matte(right), correction),
            lightCorrection = correction,
        )
    }

    private fun sample(
        pixels: IntArray,
        width: Int,
        height: Int,
        left: Float,
        right: Float,
        top: Float,
        bottom: Float,
    ): Color? {
        // Sample the square actually shown by the full-width cover, including non-square art.
        val side = min(width, height)
        if (side <= 0) return null
        val cropLeft = (width - side) / 2
        val cropTop = (height - side) / 2
        val columns = 32
        val rows = 24
        val red = IntArray(columns * rows)
        val green = IntArray(red.size)
        val blue = IntArray(red.size)
        var count = 0
        for (row in 0 until rows) {
            val y = cropTop + ((top + (bottom - top) * (row + 0.5f) / rows) * side)
                .toInt().coerceIn(0, side - 1)
            for (column in 0 until columns) {
                val x = cropLeft + ((left + (right - left) * (column + 0.5f) / columns) * side)
                    .toInt().coerceIn(0, side - 1)
                val pixel = pixels[y * width + x]
                if (pixel ushr 24 < 128) continue
                red[count] = (pixel ushr 16) and 255
                green[count] = (pixel ushr 8) and 255
                blue[count] = pixel and 255
                count++
            }
        }
        if (count == 0) return null
        return Color(mean(red, count), mean(green, count), mean(blue, count))
    }

    private fun mean(channel: IntArray, count: Int): Int {
        channel.sort(0, count)
        val trim = count / 10
        var sum = 0L
        for (index in trim until count - trim) sum += channel[index]
        return (sum.toDouble() / (count - trim * 2)).roundToInt()
    }

    private fun matte(color: Color): Color {
        val brightness = color.red * 0.2126f + color.green * 0.7152f + color.blue * 0.0722f
        // Give midtones a little depth while retaining the actual hue, white and dark edges.
        val midtone = (1f - abs(brightness - 0.52f) / 0.43f).coerceIn(0f, 1f)
        val exposure = 1f - midtone * 0.18f
        return Color(color.red * exposure, color.green * exposure, color.blue * exposure)
    }

    private fun softenLightBackground(color: Color, correction: Float): Color {
        val maxLuminance = 0.18f
        if (correction <= 0f || color.luminance() <= maxLuminance) return color
        var low = 0f
        var high = 1f
        repeat(16) {
            val scale = (low + high) / 2f
            val candidate = Color(color.red * scale, color.green * scale, color.blue * scale)
            if (candidate.luminance() <= maxLuminance) low = scale else high = scale
        }
        return lerp(color, Color(color.red * low, color.green * low, color.blue * low), correction)
    }
}
