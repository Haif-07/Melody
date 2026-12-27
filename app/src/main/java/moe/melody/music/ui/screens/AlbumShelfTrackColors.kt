package moe.melody.music.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils

internal data class AlbumShelfPlayingColors(val foreground: Color, val outline: Color)

/** One fixed colour per album; the edge keeps it readable across the entire gradient. */
internal fun albumShelfPlayingColors(dominant: Color): AlbumShelfPlayingColors {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(dominant.toArgb(), hsl)
    hsl[2] = 0.76f
    val foreground = Color(ColorUtils.HSLToColor(hsl))
    hsl[2] = 0.10f
    val outline = Color(ColorUtils.HSLToColor(hsl)).copy(alpha = 0.82f)
    return AlbumShelfPlayingColors(foreground, outline)
}
