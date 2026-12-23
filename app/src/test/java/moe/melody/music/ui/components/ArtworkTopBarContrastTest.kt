package moe.melody.music.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkTopBarContrastTest {
    @Test fun navigationSlotSamplesTheDarkTopEvenWhenAnimatedButtonBoundsReachTheWhiteBottom() {
        val backdrop = backdrop()
        val model = model(backdrop, ArtworkPixels(100, 100, 1, 2,
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())))
        // This is the old failure: transient window bounds reach the white half
        // while the status strip still samples the black top.
        assertEquals(ArtworkButtonAppearance(false), model.buttonAppearance(Rect(10f, 125f, 50f, 165f)))
        assertEquals(ArtworkStatusBarStyle(true), model.statusBarStyle(20f))
        assertEquals(ArtworkButtonAppearance(true), model.navigationButtonAppearance(20f, 12f, 44f, 52f))
        backdrop.coverBounds = Rect(0f, -170f, 100f, 30f)
        assertEquals(ArtworkButtonAppearance(true), model.navigationButtonAppearance(20f, 12f, 44f, 52f))
    }

    @Test fun navigationSlotUsesPageOriginAndTheMiuixRowInsets() {
        val backdrop = backdrop().apply {
            pageBounds = Rect(40f, 80f, 140f, 480f)
            coverBounds = Rect(40f, 80f, 140f, 280f)
        }
        val model = model(backdrop, ArtworkPixels(100, 200, 1, 4,
            intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())))
        assertEquals(ArtworkStatusBarStyle(false), model.statusBarStyle(20f))
        // The button sits below the white status strip, over the black second quarter.
        assertEquals(ArtworkButtonAppearance(true), model.navigationButtonAppearance(54f, 12f, 32f, 40f))
    }

    @Test fun navigationSlotSamplesTheLeadingSideInsteadOfCopyingStatusBarColor() {
        val model = model(backdrop(), ArtworkPixels(100, 200, 2, 1,
            intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt())))
        assertEquals(ArtworkStatusBarStyle(false), model.statusBarStyle(20f))
        assertEquals(ArtworkButtonAppearance(false), model.navigationButtonAppearance(20f, 8f, 32f, 40f))
        assertEquals(ArtworkButtonAppearance(true), model.navigationButtonAppearance(20f, 8f, 32f, 40f, rightToLeft = true))
    }

    @Test fun navigationAppearanceWaitsForArtworkThenSurvivesHeaderDisposal() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(null)
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.White))
        val state = ArtworkButtonAppearanceState()
        state.confirm(model.navigationButtonAppearance(20f, 12f, 44f, 52f))
        assertEquals(null, state.confirmed)
        pixels.value = blackPixels()
        state.confirm(model.navigationButtonAppearance(20f, 12f, 44f, 52f))
        assertEquals(Color.White, state.confirmed?.iconColor)
        pixels.value = null
        backdrop.coverBounds = Rect.Zero
        state.confirm(model.navigationButtonAppearance(20f, 12f, 44f, 52f))
        assertEquals(Color.White, state.confirmed?.iconColor)
        assertEquals(Color(0xFF15151A), state.confirmed?.surfaceColor)
    }

    @Test fun solidDarkAndLightCoversChooseOppositeStatusIcons() {
        assertEquals(ArtworkStatusBarStyle(true), model(backdrop(), blackPixels()).statusBarStyle(20f))
        val white = ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt()))
        assertEquals(ArtworkStatusBarStyle(false), model(backdrop(), white).statusBarStyle(20f))
    }

    @Test fun wallpaperDimIsIncludedInStatusAndReturnButtonContrast() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt())))
        val placeholder = mutableStateOf(Color.Black)
        val lightWallpaper = ArtworkTopBarContrast(backdrop, pixels, placeholder)
        val darkenedWallpaper = ArtworkTopBarContrast(backdrop, pixels, placeholder, imageDim = 0.8f)
        val button = Rect(10f, 25f, 50f, 65f)
        assertEquals(ArtworkStatusBarStyle(false), lightWallpaper.statusBarStyle(20f))
        assertEquals(ArtworkButtonAppearance(false), lightWallpaper.buttonAppearance(button))
        assertEquals(ArtworkStatusBarStyle(true), darkenedWallpaper.statusBarStyle(20f))
        assertEquals(ArtworkButtonAppearance(true), darkenedWallpaper.buttonAppearance(button))
    }

    @Test fun expandingPageCannotLockThePreviewBeforeItsDarkHeaderIsReady() {
        val backdrop = backdrop().apply {
            pageBounds = Rect(30f, 150f, 80f, 350f)
            coverBounds = Rect(30f, 150f, 80f, 250f)
        }
        val pixels = mutableStateOf<ArtworkPixels?>(ArtworkPixels(100, 100, 1, 1,
            intArrayOf(0xFFFFFFFF.toInt())))
        val canConfirm = mutableStateOf(false)
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.White), canConfirm = canConfirm)
        val status = ArtworkStatusBarAppearanceState()
        val button = ArtworkButtonAppearanceState()
        val bounds = Rect(10f, 25f, 50f, 65f)
        status.confirm(model.statusBarStyle(20f))
        button.confirm(model.buttonAppearance(bounds))
        assertEquals(null, status.confirmed)
        assertEquals(null, button.confirmed)
        backdrop.pageBounds = Rect(0f, 0f, 100f, 400f)
        backdrop.coverBounds = Rect(0f, 0f, 100f, 200f)
        pixels.value = null
        canConfirm.value = true
        status.confirm(model.statusBarStyle(20f))
        button.confirm(model.buttonAppearance(bounds))
        assertEquals(null, status.confirmed)
        assertEquals(null, button.confirmed)
        pixels.value = blackPixels()
        status.confirm(model.statusBarStyle(20f))
        button.confirm(model.buttonAppearance(bounds))
        assertEquals(ArtworkStatusBarStyle(true), status.confirmed)
        assertEquals(ArtworkButtonAppearance(true), button.confirmed)
        canConfirm.value = false
        status.confirm(model.statusBarStyle(20f))
        button.confirm(model.buttonAppearance(bounds))
        assertEquals(ArtworkStatusBarStyle(true), status.confirmed)
        assertEquals(ArtworkButtonAppearance(true), button.confirmed)
    }

    @Test fun confirmedStatusIconsIgnoreScrollingThemeAndArtworkChanges() {
        for (lightIcons in listOf(true, false)) {
            val backdrop = backdrop()
            val pixels = mutableStateOf<ArtworkPixels?>(if (lightIcons) blackPixels()
                else ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt())))
            val placeholder = mutableStateOf(Color.White)
            val model = ArtworkTopBarContrast(backdrop, pixels, placeholder)
            val state = ArtworkStatusBarAppearanceState()
            state.confirm(model.statusBarStyle(20f))
            assertEquals(ArtworkStatusBarStyle(lightIcons), state.confirmed)
            backdrop.coverBounds = Rect(0f, -220f, 100f, -20f)
            backdrop.imageAlpha = 0f
            placeholder.value = Color.Black
            pixels.value = if (lightIcons) ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt()))
                else blackPixels()
            state.confirm(model.statusBarStyle(20f))
            assertEquals(ArtworkStatusBarStyle(lightIcons), state.confirmed)
        }
    }

    @Test fun statusBarSamplesBothSidesAndExcludesTheCentralCamera() {
        val pixels = ArtworkPixels(100, 200, 5, 1, intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(),
            0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt()))
        assertEquals(ArtworkStatusBarStyle(false), model(backdrop(), pixels).statusBarStyle(20f))
    }

    @Test fun portraitCoverSamplesTheCroppedCentreInsteadOfItsOriginalTop() {
        val pixels = ArtworkPixels(100, 200, 1, 4,
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
        assertEquals(Color.White, pixels.colorAt(50f, 1f, Rect(0f, 0f, 100f, 100f)))
    }

    @Test fun landscapeCoverSamplesTheCroppedCentreInsteadOfItsOriginalLeft() {
        val pixels = ArtworkPixels(200, 100, 4, 1,
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
        assertEquals(Color.White, pixels.colorAt(1f, 50f, Rect(0f, 0f, 100f, 100f)))
    }

    @Test fun scrolledStatusBarStillSamplesTheInitialDarkTopOfTheCover() {
        val backdrop = backdrop()
        val model = model(backdrop, ArtworkPixels(100, 100, 1, 2, intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())))
        assertEquals(ArtworkStatusBarStyle(true), model.statusBarStyle(20f))
        backdrop.coverBounds = Rect(0f, -90f, 100f, 110f)
        assertEquals(ArtworkStatusBarStyle(true), model.statusBarStyle(20f))
        backdrop.coverBounds = Rect(0f, -220f, 100f, -20f)
        assertEquals(ArtworkStatusBarStyle(true), model.statusBarStyle(20f))
    }

    @Test fun statusIconsWaitForCoverAndLayoutThenIgnoreImageFade() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(null)
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.White))
        val state = ArtworkStatusBarAppearanceState()
        state.confirm(model.statusBarStyle(20f))
        assertEquals(null, state.confirmed)
        pixels.value = blackPixels()
        backdrop.pageBounds = Rect.Zero
        state.confirm(model.statusBarStyle(20f))
        assertEquals(null, state.confirmed)
        backdrop.pageBounds = Rect(0f, 0f, 100f, 400f)
        backdrop.coverBounds = Rect(0f, -170f, 100f, 30f)
        backdrop.imageAlpha = 0f
        state.confirm(model.statusBarStyle(20f))
        assertEquals(ArtworkStatusBarStyle(true), state.confirmed)
        backdrop.imageAlpha = 1f
        state.confirm(model.statusBarStyle(20f))
        assertEquals(ArtworkStatusBarStyle(true), state.confirmed)
    }

    @Test fun darkTopCoverKeepsWhiteArrowAndDarkCircleAfterScrollingToWhite() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(ArtworkPixels(100, 100, 1, 2,
            intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt())))
        val placeholder = mutableStateOf(Color.White)
        val model = ArtworkTopBarContrast(backdrop, pixels, placeholder)
        val state = ArtworkButtonAppearanceState()
        val button = Rect(10f, 25f, 50f, 65f)
        state.confirm(model.buttonAppearance(button))
        assertEquals(Color.White, state.confirmed?.iconColor)
        assertEquals(Color(0xFF15151A), state.confirmed?.surfaceColor)
        backdrop.coverBounds = Rect(0f, -170f, 100f, 30f)
        backdrop.imageAlpha = 0f
        placeholder.value = Color.Black
        pixels.value = ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt()))
        state.confirm(model.buttonAppearance(button))
        assertEquals(Color.White, state.confirmed?.iconColor)
        assertEquals(Color(0xFF15151A), state.confirmed?.surfaceColor)
    }

    @Test fun lightCoverKeepsDarkArrowAndLightCircleAfterScrollingToDark() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFFFFFFFF.toInt())))
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.Black))
        val state = ArtworkButtonAppearanceState()
        val button = Rect(10f, 25f, 50f, 65f)
        state.confirm(model.buttonAppearance(button))
        val confirmed = state.confirmed
        assertEquals(Color(0xFF15151A), confirmed?.iconColor)
        assertEquals(Color(0xFFF6F6F8), confirmed?.surfaceColor)
        backdrop.coverBounds = Rect(0f, -220f, 100f, -20f)
        pixels.value = blackPixels()
        state.confirm(model.buttonAppearance(button))
        assertEquals(confirmed, state.confirmed)
    }

    @Test fun lateCoverLoadingUsesItsInitialPositionInsteadOfTheScrolledWhiteSection() {
        val backdrop = backdrop()
        val pixels = mutableStateOf<ArtworkPixels?>(null)
        val model = ArtworkTopBarContrast(backdrop, pixels, mutableStateOf(Color.White))
        val state = ArtworkButtonAppearanceState()
        val button = Rect(10f, 25f, 50f, 65f)
        state.confirm(model.buttonAppearance(button))
        assertEquals(null, state.confirmed)
        backdrop.coverBounds = Rect(0f, -170f, 100f, 30f)
        pixels.value = ArtworkPixels(100, 100, 1, 2, intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt()))
        state.confirm(model.buttonAppearance(button))
        assertEquals(ArtworkButtonAppearance(true), state.confirmed)
    }

    @Test fun darkCircleSupportsWhiteArrowOnBothBlackAndWhiteBackgrounds() {
        val appearance = ArtworkButtonAppearance(true)
        for (background in listOf(Color.Black, Color.White)) {
            val circle = appearance.material().first.color.compositeOver(background)
            assertTrue(1.05f / (circle.luminance() + 0.05f) >= 4.5f)
            assertTrue(1.05f / (appearance.fill.compositeOver(background).luminance() + 0.05f) >= 4.5f)
        }
    }

    @Test fun lightCircleSupportsDarkArrowOnBothBlackAndWhiteBackgrounds() {
        val appearance = ArtworkButtonAppearance(false)
        for (background in listOf(Color.Black, Color.White)) {
            val circle = appearance.material().first.color.compositeOver(background)
            val iconLuminance = appearance.iconColor.luminance()
            assertTrue((circle.luminance() + 0.05f) / (iconLuminance + 0.05f) >= 4.5f)
            assertTrue((appearance.fill.compositeOver(background).luminance() + 0.05f) / (iconLuminance + 0.05f) >= 4.5f)
        }
    }

    private fun backdrop() = ArtworkBackdropState().apply {
        coverBounds = Rect(0f, 0f, 100f, 200f)
        pageBounds = Rect(0f, 0f, 100f, 400f)
        imageAlpha = 1f
    }

    private fun blackPixels() = ArtworkPixels(100, 100, 1, 1, intArrayOf(0xFF000000.toInt()))

    private fun model(backdrop: ArtworkBackdropState, pixels: ArtworkPixels) = ArtworkTopBarContrast(
        backdrop, mutableStateOf(pixels), mutableStateOf(Color.White),
    )
}
