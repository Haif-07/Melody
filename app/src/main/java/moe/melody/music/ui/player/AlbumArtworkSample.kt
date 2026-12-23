package moe.melody.music.ui.player

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import moe.melody.music.ui.theme.extractArtworkColor

internal data class AlbumArtworkSample(val palette: AlbumPalette?, val fallbackColor: Color?)

/** Normalize only the sampling size; each image independently uses the existing algorithms. */
internal fun sampleAlbumArtwork(bitmap: Bitmap, excludeNearWhite: Boolean = false): AlbumArtworkSample {
    val readable = if (bitmap.config == Bitmap.Config.HARDWARE)
        bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    val sample = Bitmap.createScaledBitmap(readable, 96, 96, true)
    return try {
        AlbumArtworkSample(
            runCatching { AlbumPaletteExtractor.paletteOf(sample, excludeNearWhite = excludeNearWhite) }.getOrNull(),
            runCatching { sample.extractArtworkColor() }.getOrNull(),
        )
    } finally {
        if (sample !== readable) sample.recycle()
        if (readable !== bitmap) readable.recycle()
    }
}
