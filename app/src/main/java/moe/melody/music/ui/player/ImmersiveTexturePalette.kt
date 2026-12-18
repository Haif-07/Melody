package moe.melody.music.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

data class ImmersiveTexturePalette(
    val edge: Color,
    val surface: Color,
    val left: Color,
    val right: Color,
)

internal object ImmersiveTexturePaletteExtractor {
    fun fromPixels(pixels: IntArray, width: Int, height: Int): ImmersiveTexturePalette? {
        val edge = sample(pixels, width, height, 0f, 1f, 0.84f, 1f) ?: return null
        val center = sample(pixels, width, height, 0.30f, 0.70f, 0.78f, 1f) ?: edge
        val left = sample(pixels, width, height, 0.04f, 0.48f, 0.52f, 0.88f) ?: edge
        val right = sample(pixels, width, height, 0.60f, 0.98f, 0.48f, 0.88f) ?: edge
        return ImmersiveTexturePalette(
            edge = edge,
            surface = matte(lerp(center, edge, 0.10f)),
            left = matte(left),
            right = matte(right),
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
}
