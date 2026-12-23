package moe.melody.music.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollingArtworkTopBarContrastTest {
    private val layout = ArtworkTopBarSampleLayout(20f, 20f, 12f, 44f, 52f, 28f, 20f)

    @Test fun darkTopAndWhiteBottomSwitchTogetherInBothScrollDirections() {
        val model = model(ArtworkPixels(100, 200, 1, 2,
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())))
        val state = ScrollingArtworkTopBarAppearanceState(ArtworkButtonAppearance(false))
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertTrue(state.appearance.lightIcons)
        assertEquals(Color.White, state.appearance.iconColor)
        state.update(model.scrollingScores(layout, 110f, 0f, true))
        assertEquals(false, state.appearance.lightIcons)
        state.update(model.scrollingScores(layout, Float.POSITIVE_INFINITY, 1f, true))
        assertEquals(false, state.appearance.lightIcons)
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertTrue(state.appearance.lightIcons)
    }

    @Test fun whiteHairOutsideTheChevronCannotOutvoteItsBlackBackground() {
        val image = ArtworkPixels(100, 200, 20, 1,
            IntArray(20) { if (it < 9) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() })
        val model = model(image)
        assertEquals(ArtworkButtonAppearance(false), model.navigationButtonAppearance(20f, 12f, 44f, 52f))
        val state = ScrollingArtworkTopBarAppearanceState(ArtworkButtonAppearance(false))
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertTrue(state.appearance.lightIcons)
    }

    @Test fun thresholdNoiseDoesNotFlickerButARealBackgroundChangeSwitches() {
        val state = ScrollingArtworkTopBarAppearanceState(ArtworkButtonAppearance(false))
        state.update(ArtworkTopBarContrastScores(0.8f, 0.2f))
        state.update(ArtworkTopBarContrastScores(0.49f, 0.51f))
        assertTrue(state.appearance.lightIcons)
        state.update(ArtworkTopBarContrastScores(0.1f, 0.9f))
        assertEquals(false, state.appearance.lightIcons)
        state.update(ArtworkTopBarContrastScores(0.51f, 0.49f))
        assertEquals(false, state.appearance.lightIcons)
        state.update(ArtworkTopBarContrastScores(0.9f, 0.1f))
        assertTrue(state.appearance.lightIcons)
    }

    @Test fun leavingTheCoverUsesThePageSurfaceEvenAfterHeaderDisposal() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(ArtworkPixels(100, 200, 1, 1, intArrayOf(0xFF000000.toInt())))
        val surface = mutableStateOf(Color.White)
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.White), surface = surface)
        val state = ScrollingArtworkTopBarAppearanceState(ArtworkButtonAppearance(false))
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertTrue(state.appearance.lightIcons)
        backdrop.coverBounds = Rect.Zero
        state.update(model.scrollingScores(layout, Float.POSITIVE_INFINITY, 1f, true))
        assertEquals(false, state.appearance.lightIcons)
        surface.value = Color.Black
        state.update(model.scrollingScores(layout, Float.POSITIVE_INFINITY, 1f, true))
        assertTrue(state.appearance.lightIcons)
    }

    @Test fun navigationTransitionKeepsOneFallbackThenSamplesTheSettledCover() {
        val canSample = mutableStateOf(false)
        val model = ArtworkTopBarContrast(backdrop(), mutableStateOf(ArtworkPixels(100, 200, 1, 1,
            intArrayOf(0xFF000000.toInt()))), mutableStateOf(Color.White), canConfirm = canSample)
        val state = ScrollingArtworkTopBarAppearanceState(ArtworkButtonAppearance(false))
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertEquals(false, state.appearance.lightIcons)
        canSample.value = true
        state.update(model.scrollingScores(layout, 0f, 0f, true))
        assertTrue(state.appearance.lightIcons)
    }

    @Test fun existingGlassBandIsIncludedWithoutAddingAProtectionLayer() {
        val model = model(ArtworkPixels(100, 200, 1, 1, intArrayOf(0xFF000000.toInt())))
        val clear = model.scrollingScores(layout, 0f, 0f, true)!!
        val blurred = model.scrollingScores(layout, 0f, 1f, true)!!
        assertTrue(clear.lightIcons > clear.darkIcons)
        assertTrue(blurred.darkIcons > clear.darkIcons)
    }

    private fun backdrop() = ArtworkBackdropState().apply {
        pageBounds = Rect(0f, 0f, 100f, 400f)
        coverBounds = Rect(0f, 0f, 100f, 200f)
        imageAlpha = 1f
    }

    private fun model(image: ArtworkPixels) = ArtworkTopBarContrast(
        backdrop(), mutableStateOf(image), mutableStateOf(Color.White), surface = mutableStateOf(Color.White),
    )
}
