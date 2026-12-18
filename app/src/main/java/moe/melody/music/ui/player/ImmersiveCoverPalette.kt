package moe.melody.music.ui.player

import androidx.compose.ui.graphics.Color
import kotlin.math.min
import kotlin.math.roundToInt

data class ImmersiveCoverPalette(
    val top: Color,
    val bottom: Color,
    val edgeTop: Color = top,
    val edgeBottom: Color = bottom,
    val texture: ImmersiveTexturePalette? = null,
)

internal object ImmersiveCoverPaletteExtractor {
    fun fromPixels(pixels: IntArray, width: Int, height: Int): ImmersiveCoverPalette? {
        if (width <= 0 || height <= 0 || pixels.size.toLong() < width.toLong() * height) return null
        val top = edgeColor(pixels, width, height, bottom = false)
        val bottom = edgeColor(pixels, width, height, bottom = true)
        if (top == null && bottom == null) return null
        return ImmersiveCoverPalette(
            top = Color(soften(top ?: bottom!!)),
            bottom = Color(soften(bottom ?: top!!)),
            edgeTop = Color(top ?: bottom!!),
            edgeBottom = Color(bottom ?: top!!),
            texture = ImmersiveTexturePaletteExtractor.fromPixels(pixels, width, height),
        )
    }

    private fun edgeColor(pixels: IntArray, width: Int, height: Int, bottom: Boolean): Int? {
        val columns = min(width, 64)
        val rows = min(height, 24)
        val red = IntArray(columns * rows)
        val green = IntArray(red.size)
        val blue = IntArray(red.size)
        var count = 0
        val band = if (bottom) 0.16f else 0.12f
        for (row in 0 until rows) {
            val fraction = (row + 0.5f) / rows
            val yFraction = if (bottom) 1f - fraction * band else fraction * band
            val y = (yFraction * height).toInt().coerceIn(0, height - 1)
            for (column in 0 until columns) {
                val x = ((column + 0.5f) * width / columns).toInt().coerceIn(0, width - 1)
                val pixel = pixels[y * width + x]
                if (pixel ushr 24 < 128) continue
                red[count] = (pixel ushr 16) and 255
                green[count] = (pixel ushr 8) and 255
                blue[count] = pixel and 255
                count++
            }
        }
        if (count == 0) return null
        // Blend the actual edge colours. White, pastels and dark areas all have equal standing;
        // trim both extremes equally so small lettering and outlines do not dominate the band.
        return argb(edgeMean(red, count), edgeMean(green, count), edgeMean(blue, count))
    }

    private fun edgeMean(channel: IntArray, count: Int): Int {
        channel.sort(0, count)
        val trim = count / 6
        var sum = 0L
        for (index in trim until count - trim) sum += channel[index]
        return (sum.toDouble() / (count - trim * 2)).roundToInt()
    }

    private fun soften(color: Int): Int {
        val r = (color ushr 16) and 255
        val g = (color ushr 8) and 255
        val b = color and 255
        val brightness = (r * 0.2126f + g * 0.7152f + b * 0.0722f) / 255f
        // Retain hue, saturation and the cover's light/dark character. Only very bright edges
        // need a stronger veil for white text; a white sky remains a light neutral background.
        val scale = min(0.92f, 0.70f / brightness.coerceAtLeast(0.001f))
        return argb((r * scale).roundToInt(), (g * scale).roundToInt(), (b * scale).roundToInt())
    }

    private fun argb(r: Int, g: Int, b: Int): Int =
        (255 shl 24) or (r shl 16) or (g shl 8) or b
}
