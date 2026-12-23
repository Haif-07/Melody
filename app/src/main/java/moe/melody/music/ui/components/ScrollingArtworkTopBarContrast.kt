package moe.melody.music.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max
import kotlin.math.min

internal data class ArtworkTopBarSampleLayout(
    val statusBarHeight: Float,
    val topInset: Float,
    val leadingInset: Float,
    val buttonSize: Float,
    val rowHeight: Float,
    val iconSize: Float,
    val bandOverhang: Float,
    val rightToLeft: Boolean = false,
)

internal data class ArtworkTopBarContrastScores(val lightIcons: Float, val darkIcons: Float)

internal fun artworkRegionContrast(bounds: Rect, background: (Float, Float) -> Color): ArtworkTopBarContrastScores {
    val darkLuminance = Color(0xFF15151A).luminance()
    var lightScore = 0f
    var darkScore = 0f
    repeat(7) { column -> repeat(3) { row ->
        val luminance = background(bounds.left + bounds.width * (column + 0.5f) / 7f,
            bounds.top + bounds.height * (row + 0.5f) / 3f).luminance()
        lightScore += (1.05f / (luminance + 0.05f) / 4.5f).coerceAtMost(1f)
        darkScore += ((max(luminance, darkLuminance) + 0.05f) /
            (min(luminance, darkLuminance) + 0.05f) / 4.5f).coerceAtMost(1f)
    } }
    return ArtworkTopBarContrastScores(lightScore / 21f, darkScore / 21f)
}

internal fun combineArtworkRegionContrast(
    navigation: ArtworkTopBarContrastScores,
    regions: List<ArtworkTopBarContrastScores>,
): ArtworkTopBarContrastScores = ArtworkTopBarContrastScores(
    regions.minOf { it.lightIcons } * 0.65f + navigation.lightIcons * 0.25f +
        regions.sumOf { it.lightIcons.toDouble() }.toFloat() / regions.size * 0.10f,
    regions.minOf { it.darkIcons } * 0.65f + navigation.darkIcons * 0.25f +
        regions.sumOf { it.darkIcons.toDouble() }.toFloat() / regions.size * 0.10f,
)

internal class ScrollingArtworkTopBarAppearanceState(initial: ArtworkButtonAppearance) {
    var appearance by mutableStateOf(initial)
        private set
    private var sampled = false

    fun update(scores: ArtworkTopBarContrastScores?) {
        if (scores == null) return
        val light = if (!sampled) scores.lightIcons >= scores.darkIcons else if (appearance.lightIcons) {
            scores.darkIcons <= scores.lightIcons + 0.06f
        } else scores.lightIcons > scores.darkIcons + 0.06f
        sampled = true
        if (light != appearance.lightIcons) appearance = ArtworkButtonAppearance(light)
    }
}

@Composable
internal fun rememberScrollingArtworkTopBarAppearance(
    contrast: ArtworkTopBarContrast,
    layout: ArtworkTopBarSampleLayout,
    scrollOffset: () -> Float,
    bandStrength: () -> Float,
    advancedMaterial: Boolean,
): ArtworkButtonAppearance {
    val fallback = ArtworkButtonAppearance(MiuixTheme.colorScheme.surface.luminance() <= 0.179f)
    val state = remember(contrast, contrast.sourceKey) {
        ScrollingArtworkTopBarAppearanceState(fallback)
    }
    val currentScroll = rememberUpdatedState(scrollOffset)
    val currentBand = rememberUpdatedState(bandStrength)
    LaunchedEffect(contrast, contrast.sourceKey, layout, advancedMaterial) {
        snapshotFlow {
            contrast.scrollingScores(layout, currentScroll.value(), currentBand.value(), advancedMaterial)
        }.collect(state::update)
    }
    return state.appearance
}
