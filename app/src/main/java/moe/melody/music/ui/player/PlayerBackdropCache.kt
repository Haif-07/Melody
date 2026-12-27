package moe.melody.music.ui.player

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.WeakHashMap
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class PlayerBackdropImages(
    val background: ImageBitmap,
    val bleed: ImageBitmap,
)

// Follow upstream's small, preblurred artwork approach; retain the original colours and aspect ratio.
internal object PlayerBackdropCache {
    private const val SampleSizePx = 128
    private val cache = WeakHashMap<Bitmap, PlayerBackdropImages>()
    private val preparationMutex = Mutex()

    fun clear() = synchronized(cache) { cache.clear() }

    fun peek(image: ImageBitmap?): PlayerBackdropImages? =
        image?.asAndroidBitmap()?.let { source -> synchronized(cache) { cache[source] } }

    suspend fun prepare(image: ImageBitmap): PlayerBackdropImages = withContext(Dispatchers.Default) {
        preparationMutex.withLock {
            peek(image)?.let { return@withLock it }
            val source = image.asAndroidBitmap()
            val readable = if (source.config == Bitmap.Config.HARDWARE) {
                requireNotNull(source.copy(Bitmap.Config.ARGB_8888, false))
            } else source
            val scale = SampleSizePx.toFloat() / maxOf(readable.width, readable.height)
            val sampled = Bitmap.createBitmap(
                (readable.width * scale).toInt().coerceAtLeast(1),
                (readable.height * scale).toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888,
            )
            try {
                Canvas(sampled).drawBitmap(
                    readable,
                    Rect(0, 0, readable.width, readable.height),
                    RectF(0f, 0f, sampled.width.toFloat(), sampled.height.toFloat()),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
                val images = PlayerBackdropImages(
                    background = blurCoverBitmap(sampled, 25).asImageBitmap(),
                    bleed = blurCoverBitmap(sampled, 18).asImageBitmap(),
                )
                synchronized(cache) { cache[source] = images }
                images
            } finally {
                sampled.recycle()
                if (readable !== source) readable.recycle()
            }
        }
    }
}

@Composable
internal fun rememberPlayerBackdrop(image: ImageBitmap?): PlayerBackdropImages? {
    var images by remember(image) { mutableStateOf(PlayerBackdropCache.peek(image)) }
    LaunchedEffect(image) {
        if (image != null && images == null) images = PlayerBackdropCache.prepare(image)
    }
    return images
}

private fun blurCoverBitmap(source: Bitmap, radius: Int): Bitmap {
    val width = source.width
    val height = source.height
    val pixels = IntArray(width * height)
    source.getPixels(pixels, 0, width, 0, 0, width, height)
    val horizontalPixels = IntArray(pixels.size)
    var channelAverages = ByteArray(0)
    createBlurBoxSizes(radius).forEach { boxSize ->
        val boxRadius = boxSize / 2
        val averageCount = 255 * boxSize + 1
        if (channelAverages.size != averageCount) {
            channelAverages = ByteArray(averageCount) { sum -> (sum / boxSize).toByte() }
        }
        boxBlurHorizontal(pixels, horizontalPixels, width, height, boxRadius, channelAverages)
        boxBlurVertical(horizontalPixels, pixels, width, height, boxRadius, channelAverages)
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun createBlurBoxSizes(radius: Int): IntArray {
    val boundedRadius = radius.coerceIn(1, 25)
    val sigma = 0.4f * boundedRadius + 0.6f
    val passCount = 3
    val idealWidth = sqrt((12f * sigma * sigma / passCount) + 1f)
    var lowerWidth = floor(idealWidth).toInt()
    if (lowerWidth % 2 == 0) lowerWidth -= 1
    val upperWidth = lowerWidth + 2
    val lowerPassCount = round(
        (12f * sigma * sigma - passCount * lowerWidth * lowerWidth -
            4f * passCount * lowerWidth - 3f * passCount) / (-4f * lowerWidth - 4f),
    ).toInt().coerceIn(0, passCount)
    return IntArray(passCount) { index -> if (index < lowerPassCount) lowerWidth else upperWidth }
}

private fun boxBlurHorizontal(
    source: IntArray,
    destination: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    channelAverages: ByteArray,
) {
    for (y in 0 until height) {
        val rowOffset = y * width
        var alpha = 0
        var red = 0
        var green = 0
        var blue = 0
        for (offset in -radius..radius) {
            val color = source[rowOffset + offset.coerceIn(0, width - 1)]
            alpha += color ushr 24 and 0xff
            red += color ushr 16 and 0xff
            green += color ushr 8 and 0xff
            blue += color and 0xff
        }
        for (x in 0 until width) {
            destination[rowOffset + x] = packAveragedArgb(alpha, red, green, blue, channelAverages)
            val removed = source[rowOffset + (x - radius).coerceIn(0, width - 1)]
            val added = source[rowOffset + (x + radius + 1).coerceIn(0, width - 1)]
            alpha += (added ushr 24 and 0xff) - (removed ushr 24 and 0xff)
            red += (added ushr 16 and 0xff) - (removed ushr 16 and 0xff)
            green += (added ushr 8 and 0xff) - (removed ushr 8 and 0xff)
            blue += (added and 0xff) - (removed and 0xff)
        }
    }
}

private fun boxBlurVertical(
    source: IntArray,
    destination: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    channelAverages: ByteArray,
) {
    for (x in 0 until width) {
        var alpha = 0
        var red = 0
        var green = 0
        var blue = 0
        for (offset in -radius..radius) {
            val color = source[offset.coerceIn(0, height - 1) * width + x]
            alpha += color ushr 24 and 0xff
            red += color ushr 16 and 0xff
            green += color ushr 8 and 0xff
            blue += color and 0xff
        }
        for (y in 0 until height) {
            destination[y * width + x] = packAveragedArgb(alpha, red, green, blue, channelAverages)
            val removed = source[(y - radius).coerceIn(0, height - 1) * width + x]
            val added = source[(y + radius + 1).coerceIn(0, height - 1) * width + x]
            alpha += (added ushr 24 and 0xff) - (removed ushr 24 and 0xff)
            red += (added ushr 16 and 0xff) - (removed ushr 16 and 0xff)
            green += (added ushr 8 and 0xff) - (removed ushr 8 and 0xff)
            blue += (added and 0xff) - (removed and 0xff)
        }
    }
}

private fun packAveragedArgb(
    alpha: Int,
    red: Int,
    green: Int,
    blue: Int,
    channelAverages: ByteArray,
): Int =
    (channelAverages[alpha].toInt() shl 24) or
        ((channelAverages[red].toInt() and 0xff) shl 16) or
        ((channelAverages[green].toInt() and 0xff) shl 8) or
        (channelAverages[blue].toInt() and 0xff)
