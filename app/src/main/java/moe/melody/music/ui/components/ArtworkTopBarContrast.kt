package moe.melody.music.ui.components

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import androidx.compose.ui.unit.dp

@Stable
internal class ArtworkBackdropState {
    var sourceKey by mutableStateOf<String?>(null)
    var image by mutableStateOf<ImageBitmap?>(null)
    var imageAlpha by mutableFloatStateOf(0f)
    var coverBounds by mutableStateOf(Rect.Zero)
    var pageBounds by mutableStateOf(Rect.Zero)
    var pageCoordinates: LayoutCoordinates? = null
    var coverCoordinates: LayoutCoordinates? = null

    fun currentPageBounds(): Rect = pageCoordinates?.takeIf { it.isAttached }?.let {
        Rect(0f, 0f, it.size.width.toFloat(), it.size.height.toFloat())
    } ?: pageBounds

    fun currentCoverBounds(): Rect {
        val page = pageCoordinates?.takeIf { it.isAttached }
        val cover = coverCoordinates?.takeIf { it.isAttached }
        return if (page != null && cover != null) page.artworkBoundsOf(cover) else coverBounds
    }

    fun buttonBounds(coordinates: LayoutCoordinates): Rect? =
        coordinates.takeIf { it.isAttached }?.let { button ->
            pageCoordinates?.takeIf { it.isAttached }?.artworkBoundsOf(button)
        }
}

// Sample every region in page coordinates. Window coordinates include the
// container's expansion transform and can put a button over the cover's bottom.
private fun LayoutCoordinates.artworkBoundsOf(other: LayoutCoordinates): Rect = Rect(
    localPositionOf(other, Offset.Zero),
    localPositionOf(other, Offset(other.size.width.toFloat(), other.size.height.toFloat())),
)

// Keep the original image aspect ratio even though the small sampling grid is square.
internal class ArtworkPixels(
    private val imageWidth: Int,
    private val imageHeight: Int,
    private val gridWidth: Int,
    private val gridHeight: Int,
    private val pixels: IntArray,
) {
    fun colorAt(x: Float, y: Float, bounds: Rect): Color {
        val scale = max(bounds.width / imageWidth, bounds.height / imageHeight)
        val sourceX = (x - bounds.left + (imageWidth * scale - bounds.width) / 2f) / scale
        val sourceY = (y - bounds.top + (imageHeight * scale - bounds.height) / 2f) / scale
        val gx = (sourceX / imageWidth * gridWidth).toInt().coerceIn(0, gridWidth - 1)
        val gy = (sourceY / imageHeight * gridHeight).toInt().coerceIn(0, gridHeight - 1)
        return Color(pixels[gy * gridWidth + gx])
    }

    companion object {
        fun from(image: ImageBitmap): ArtworkPixels {
            val original = image.asAndroidBitmap()
            val readable = if (original.config == Bitmap.Config.HARDWARE) {
                original.copy(Bitmap.Config.ARGB_8888, false)
            } else original
            val small = Bitmap.createScaledBitmap(readable, 96, 96, false)
            return try {
                val pixels = IntArray(96 * 96)
                small.getPixels(pixels, 0, 96, 0, 0, 96, 96)
                ArtworkPixels(original.width, original.height, 96, 96, pixels)
            } finally {
                if (small !== readable) small.recycle()
                if (readable !== original) readable.recycle()
            }
        }
    }
}

internal val LocalArtworkTopBarContrast = staticCompositionLocalOf<ArtworkTopBarContrast?> { null }
internal val LocalFixedTopBarButtonAppearance = staticCompositionLocalOf<ArtworkButtonAppearance?> { null }

internal data class ArtworkStatusBarStyle(val lightIcons: Boolean)

@Stable
internal class ArtworkTopBarContrast(
    private val backdrop: ArtworkBackdropState,
    private val pixels: State<ArtworkPixels?>,
    private val placeholder: State<Color>,
    private val imageDim: Float = 0f,
    private val canConfirm: State<Boolean> = mutableStateOf(true),
    private val surface: State<Color> = placeholder,
) {
    val sourceKey: String? get() = backdrop.sourceKey

    fun buttonBounds(coordinates: LayoutCoordinates): Rect? = backdrop.buttonBounds(coordinates)

    private fun imageColor(image: ArtworkPixels, x: Float, y: Float, bounds: Rect): Color =
        Color.Black.copy(alpha = imageDim.coerceIn(0f, 1f))
            .compositeOver(image.colorAt(x, y, bounds).compositeOver(placeholder.value))

    // Non-cover list pages retain their existing fixed wallpaper adaptation.
    // Cover-header detail pages use scrollingScores for a shared live appearance.
    fun statusBarStyle(height: Float): ArtworkStatusBarStyle? {
        if (!canConfirm.value) return null
        val image = pixels.value ?: return null
        val page = backdrop.currentPageBounds()
        val cover = backdrop.currentCoverBounds()
        if (page.width <= 0f || height <= 0f || cover.width <= 0f || cover.height <= 0f) return null
        val initialCover = Rect(cover.left, page.top, cover.right, page.top + cover.height)
        var luminance = 0f
        repeat(16) { column ->
            // Status icons occupy both sides; exclude the central camera/notch.
            val fraction = if (column < 8) (column + 0.5f) / 20f else 0.60f + (column - 8 + 0.5f) / 20f
            repeat(3) { row ->
                luminance += imageColor(image, page.left + page.width * fraction,
                    page.top + height * (row + 0.5f) / 3f, initialCover).luminance()
            }
        }
        return ArtworkStatusBarStyle(lightIcons = luminance / 48f <= 0.179f)
    }

    // Retained for the fixed wallpaper buttons on non-cover list pages.
    fun buttonAppearance(bounds: Rect): ArtworkButtonAppearance? {
        if (!canConfirm.value) return null
        val image = pixels.value ?: return null
        val cover = backdrop.currentCoverBounds()
        val page = backdrop.currentPageBounds()
        if (cover.width <= 0f || cover.height <= 0f || page.width <= 0f || bounds.width <= 0f || bounds.height <= 0f) return null
        val initialCover = Rect(cover.left, page.top, cover.right, page.top + cover.height)
        var luminance = 0f
        repeat(7) { column -> repeat(7) { row ->
            val x = bounds.left + bounds.width * (column + 0.5f) / 7f
            val y = bounds.top + bounds.height * (row + 0.5f) / 7f
            luminance += imageColor(image, x, y, initialCover).luminance()
        } }
        return ArtworkButtonAppearance(lightIcons = luminance / 49f <= 0.179f)
    }

    // The leading slot has a fixed position in miuix's collapsed row even when
    // its outer container is expanding or the large title is collapsing.
    fun navigationButtonAppearance(
        topInset: Float,
        leadingInset: Float,
        buttonSize: Float,
        rowHeight: Float,
        rightToLeft: Boolean = false,
    ): ArtworkButtonAppearance? {
        val page = backdrop.currentPageBounds()
        if (page.width <= 0f || buttonSize <= 0f || rowHeight < buttonSize) return null
        val left = if (rightToLeft) page.right - leadingInset - buttonSize else page.left + leadingInset
        val top = page.top + topInset + (rowHeight - buttonSize) / 2f
        return buttonAppearance(Rect(left, top, left + buttonSize, top + buttonSize))
    }

    fun scrollingScores(
        layout: ArtworkTopBarSampleLayout,
        scrollOffset: Float,
        bandStrength: Float,
        advancedMaterial: Boolean,
    ): ArtworkTopBarContrastScores? {
        if (!canConfirm.value) return null
        val page = backdrop.currentPageBounds()
        val measuredCover = backdrop.currentCoverBounds()
        if (page.width <= 0f || layout.buttonSize <= 0f) return null
        val cover = if (scrollOffset.isFinite() && measuredCover.width > 0f && measuredCover.height > 0f) {
            Rect(measuredCover.left, page.top - scrollOffset,
                measuredCover.right, page.top - scrollOffset + measuredCover.height)
        } else Rect.Zero
        val image = pixels.value
        val pageSurface = surface.value
        val imageAlpha = backdrop.imageAlpha.coerceIn(0f, 1f)
        val bandHeight = (layout.topInset + layout.rowHeight + layout.bandOverhang) * 1.2f

        fun backgroundAt(x: Float, y: Float): Color {
            var color = pageSurface
            if (cover.contains(Offset(x, y))) {
                color = placeholder.value
                if (image != null) {
                    val pixel = image.colorAt(x, y, cover)
                    color = pixel.copy(alpha = pixel.alpha * imageAlpha).compositeOver(color)
                }
                val fraction = (y - cover.top) / cover.height
                val gradientAlpha = when {
                    fraction <= 0.44f -> 0f
                    fraction <= 0.78f -> (fraction - 0.44f) / 0.34f * 0.70f
                    else -> 0.70f + (fraction - 0.78f) / 0.22f * 0.30f
                }.coerceIn(0f, 1f)
                color = pageSurface.copy(alpha = gradientAlpha).compositeOver(color)
            }
            // Account for the existing glass band; this does not draw another layer.
            val fraction = ((y - page.top) / bandHeight.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val bandAlpha = if (advancedMaterial) {
                val scrim = 0.50f * (1f - fraction)
                1f - 0.8f * (1f - scrim)
            } else {
                val fade = fraction * fraction * fraction * (fraction * (fraction * 6f - 15f) + 10f)
                0.90f * (1f - fade)
            }
            return pageSurface.copy(alpha = bandAlpha * bandStrength.coerceIn(0f, 1f)).compositeOver(color)
        }

        val buttonLeft = if (layout.rightToLeft) page.right - layout.leadingInset - layout.buttonSize
            else page.left + layout.leadingInset
        val buttonTop = page.top + layout.topInset + (layout.rowHeight - layout.buttonSize) / 2f
        // Sample the chevron's footprint, so adjacent white hair does not drown
        // out the dark background directly beneath the arrow.
        val glyphWidth = layout.iconSize * 0.50f
        val glyphHeight = layout.iconSize * 0.75f
        val centerX = buttonLeft + layout.buttonSize / 2f
        val centerY = buttonTop + layout.buttonSize / 2f
        val navigation = artworkRegionContrast(Rect(centerX - glyphWidth / 2f, centerY - glyphHeight / 2f,
            centerX + glyphWidth / 2f, centerY + glyphHeight / 2f), ::backgroundAt)
        val regions = mutableListOf(navigation)
        if (layout.statusBarHeight > 0f) {
            regions += artworkRegionContrast(Rect(page.left + page.width * 0.025f, page.top,
                page.left + page.width * 0.35f, page.top + layout.statusBarHeight), ::backgroundAt)
            regions += artworkRegionContrast(Rect(page.left + page.width * 0.65f, page.top,
                page.left + page.width * 0.975f, page.top + layout.statusBarHeight), ::backgroundAt)
        }
        return combineArtworkRegionContrast(navigation, regions)
    }

}

@Composable
internal fun rememberArtworkTopBarContrast(
    backdrop: ArtworkBackdropState,
    imageDim: Float = 0f,
    canConfirm: Boolean = true,
): ArtworkTopBarContrast {
    val image = backdrop.image
    var pixels by remember(image) { mutableStateOf<ArtworkPixels?>(null) }
    LaunchedEffect(image) {
        if (image != null) pixels = withContext(Dispatchers.Default) { runCatching { ArtworkPixels.from(image) }.getOrNull() }
    }
    val currentPixels = rememberUpdatedState(pixels)
    val currentCanConfirm = rememberUpdatedState(canConfirm)
    val placeholder = rememberUpdatedState(MiuixTheme.colorScheme.secondaryContainer)
    val surface = rememberUpdatedState(MiuixTheme.colorScheme.surface)
    return remember(backdrop, imageDim) {
        ArtworkTopBarContrast(backdrop, currentPixels, placeholder, imageDim, currentCanConfirm, surface)
    }
}

@Composable
internal fun rememberArtworkStatusBarStyle(contrast: ArtworkTopBarContrast, height: Float): ArtworkStatusBarStyle {
    val state = remember(contrast, contrast.sourceKey) { ArtworkStatusBarAppearanceState() }
    val candidate = if (state.confirmed == null) contrast.statusBarStyle(height) else null
    SideEffect { state.confirm(candidate) }
    return state.confirmed ?: candidate
        ?: ArtworkStatusBarStyle(MiuixTheme.colorScheme.surface.luminance() <= 0.179f)
}

@Composable
internal fun rememberArtworkNavigationButtonAppearance(
    contrast: ArtworkTopBarContrast,
    topInset: Float,
    leadingInset: Float,
    buttonSize: Float,
    rowHeight: Float,
    rightToLeft: Boolean = false,
): ArtworkButtonAppearance? {
    val state = remember(contrast, contrast.sourceKey) { ArtworkButtonAppearanceState() }
    val candidate = if (state.confirmed == null) contrast.navigationButtonAppearance(
        topInset, leadingInset, buttonSize, rowHeight, rightToLeft,
    ) else null
    SideEffect { state.confirm(candidate) }
    return state.confirmed ?: candidate
}

@Stable
internal class ArtworkStatusBarAppearanceState {
    var confirmed by mutableStateOf<ArtworkStatusBarStyle?>(null)
        private set

    fun confirm(style: ArtworkStatusBarStyle?) {
        if (confirmed == null && style != null) confirmed = style
    }
}

internal data class ArtworkButtonAppearance(val lightIcons: Boolean) {
    val iconColor: Color get() = if (lightIcons) Color.White else Color(0xFF15151A)
    val surfaceColor: Color get() = if (lightIcons) Color(0xFF15151A) else Color(0xFFF6F6F8)
    val fill: Color get() = surfaceColor.copy(alpha = 0.88f)

    fun material() = GlassMaterial(
        blurRadius = 20.dp,
        first = GlassColorLayer(fill, GlassColorBlendMode.SrcOver),
    )
}

@Stable
internal class ArtworkButtonAppearanceState {
    var confirmed by mutableStateOf<ArtworkButtonAppearance?>(null)
        private set

    fun confirm(appearance: ArtworkButtonAppearance?) {
        if (confirmed == null && appearance != null) confirmed = appearance
    }
}
