package moe.melody.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

internal fun artworkCardSurface(dominant: Color): Color {
    val dark = dominant.luminance() < 0.38f
    return lerp(dominant, if (dark) Color.Black else Color.White, if (dark) 0.28f else 0.36f)
}

internal fun artworkCardFallback(primary: Color): Color =
    if (primary.luminance() > 0.60f) Color(0xFF52627C) else primary

/** Sample the upper-left artwork behind the top bar, including black/white pixels. */
internal fun Bitmap.extractTopBarBackgroundColor(): Color? {
    if (width <= 0 || height <= 0) return null
    var red = 0L
    var green = 0L
    var blue = 0L
    var count = 0
    for (row in 0 until 8) {
        val y = ((row + 0.5f) * height * 0.20f / 8).toInt().coerceIn(0, height - 1)
        for (column in 0 until 8) {
            val x = ((column + 0.5f) * width * 0.25f / 8).toInt().coerceIn(0, width - 1)
            val pixel = getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) < 128) continue
            red += android.graphics.Color.red(pixel)
            green += android.graphics.Color.green(pixel)
            blue += android.graphics.Color.blue(pixel)
            count++
        }
    }
    if (count == 0) return null
    return Color((red / count).toInt(), (green / count).toInt(), (blue / count).toInt())
}

internal fun Bitmap.extractArtworkColor(): Color? {
    if (width <= 0 || height <= 0) return null
    val stepX = (width / 32).coerceAtLeast(1)
    val stepY = (height / 32).coerceAtLeast(1)
    var redTotal = 0.0
    var greenTotal = 0.0
    var blueTotal = 0.0
    var weightTotal = 0.0
    var opaqueRedTotal = 0.0
    var opaqueGreenTotal = 0.0
    var opaqueBlueTotal = 0.0
    var opaquePixelCount = 0
    for (y in stepY / 2 until height step stepY) {
        for (x in stepX / 2 until width step stepX) {
            val pixel = getPixel(x, y)
            if (android.graphics.Color.alpha(pixel) < 128) continue
            val red = android.graphics.Color.red(pixel) / 255.0
            val green = android.graphics.Color.green(pixel) / 255.0
            val blue = android.graphics.Color.blue(pixel) / 255.0
            opaqueRedTotal += red
            opaqueGreenTotal += green
            opaqueBlueTotal += blue
            opaquePixelCount += 1
            val maximum = maxOf(red, green, blue)
            val minimum = minOf(red, green, blue)
            val luminance = red * 0.2126 + green * 0.7152 + blue * 0.0722
            if (luminance !in 0.05..0.95) continue
            val saturation = if (maximum == 0.0) 0.0 else (maximum - minimum) / maximum
            val weight = 0.25 + saturation * 1.75
            redTotal += red * weight
            greenTotal += green * weight
            blueTotal += blue * weight
            weightTotal += weight
        }
    }
    if (weightTotal == 0.0) {
        if (opaquePixelCount == 0) return null
        return Color(
            red = (opaqueRedTotal / opaquePixelCount).toFloat().coerceIn(0f, 1f),
            green = (opaqueGreenTotal / opaquePixelCount).toFloat().coerceIn(0f, 1f),
            blue = (opaqueBlueTotal / opaquePixelCount).toFloat().coerceIn(0f, 1f),
        )
    }
    return Color(
        red = (redTotal / weightTotal).toFloat().coerceIn(0f, 1f),
        green = (greenTotal / weightTotal).toFloat().coerceIn(0f, 1f),
        blue = (blueTotal / weightTotal).toFloat().coerceIn(0f, 1f),
    )
}
