package moe.melody.music.ui.player
import androidx.compose.runtime.getValue

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale

private val PlayerBackgroundFallback = Color(0xFF6E6E73)

@Composable
internal fun PlayerBackground(
    flowDark: Boolean,
    lyricsProgress: () -> Float,
    lyricsEnabled: Boolean,
    coverBitmap: ImageBitmap?,
    palette: AlbumPalette?,
    advancedMaterial: Boolean,
    immersiveCover: Boolean = false,
    textureMode: Boolean = false,
    textureContentTop: () -> Float = { 0f },
    playing: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val flowState = rememberDynamicFlowBackgroundState()

    Box(
        modifier = modifier
            .fillMaxSize(),
    ) {
        Crossfade(
            targetState = when {
                textureMode -> "texture"
                immersiveCover -> "immersive"
                else -> "blur"
            },
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "playerBgMode",
        ) { mode ->
            if (mode == "texture") {
                ImmersiveTextureBackground(palette = palette, contentTop = textureContentTop)
            } else if (mode == "immersive") {
                ImmersiveCoverBackground(palette = palette)
            } else {
                CoverBlurLayer(
                    coverBitmap = coverBitmap,
                    advancedMaterial = advancedMaterial,
                    palette = palette,
                )
            }
        }
        if (lyricsEnabled) {
            val flowVisible by remember(lyricsProgress) {
                derivedStateOf { lyricsProgress() > 0.001f }
            }
            if (flowVisible) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        alpha = lyricsProgress().coerceIn(0f, 1f)
                    },
                ) {
                    DynamicFlowBackground(
                        state = flowState,
                        artwork = remember(coverBitmap) { coverBitmap?.asAndroidBitmap() },
                        animate = playing,
                        modifier = Modifier.fillMaxSize(),
                        dark = flowDark,
                    )
                    if (!flowDark) {
                        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.50f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersiveCoverBackground(palette: AlbumPalette?) {
    val fade = tween<Color>(durationMillis = 300, easing = FastOutSlowInEasing)
    val fallback = Color(0xFF172126)
    val top = animateColorAsState(
        targetValue = palette?.immersive?.top ?: fallback,
        animationSpec = fade,
        label = "immersiveBgTop",
    )
    val bottom = animateColorAsState(
        targetValue = palette?.immersive?.bottom ?: fallback,
        animationSpec = fade,
        label = "immersiveBgBottom",
    )
    Box(
        Modifier.fillMaxSize().drawBehind {
            drawRect(
                Brush.verticalGradient(
                    0f to top.value,
                    0.24f to top.value,
                    0.42f to lerp(top.value, bottom.value, 0.5f),
                    0.60f to bottom.value,
                    1f to lerp(bottom.value, Color.Black, 0.12f),
                ),
            )
        },
    )
}

@Composable
private fun CoverBlurLayer(
    coverBitmap: ImageBitmap?,
    advancedMaterial: Boolean,
    palette: AlbumPalette?,
) {
    val backdrop = rememberPlayerBackdrop(if (advancedMaterial) coverBitmap else null)
    val image = if (advancedMaterial) backdrop?.background else coverBitmap
    val fade = tween<Color>(durationMillis = 300, easing = FastOutSlowInEasing)
    val topColor = animateColorAsState(
        targetValue = palette?.top ?: PlayerBackgroundFallback.copy(alpha = 0.92f),
        animationSpec = fade,
        label = "bgTop",
    )
    val middleColor = animateColorAsState(
        targetValue = palette?.middle ?: PlayerBackgroundFallback.copy(alpha = 0.55f),
        animationSpec = fade,
        label = "bgMiddle",
    )
    val bottomColor = animateColorAsState(
        targetValue = palette?.bottom ?: Color.Black,
        animationSpec = fade,
        label = "bgBottom",
    )
    val soft = advancedMaterial && coverBitmap != null
    val topAlpha = if (soft) 0.82f else 1f
    val middleAlpha = if (soft) 0.78f else 1f
    val bottomAlpha = if (soft) 0.86f else 1f

    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to topColor.value.copy(alpha = 1f),
                            0.42f to middleColor.value.copy(alpha = 1f),
                            1f to bottomColor.value.copy(alpha = 1f),
                        ),
                    )
                },
        )
        Crossfade(
            targetState = image,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "playerBgCover",
        ) { bitmap ->
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.2f
                            scaleY = 1.2f
                        },
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xFF6E6E73),
                                1f to Color(0xFF1C1C1E),
                            )
                        ),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0f to topColor.value.copy(alpha = topAlpha),
                            0.42f to middleColor.value.copy(alpha = middleAlpha),
                            1f to bottomColor.value.copy(alpha = bottomAlpha),
                        ),
                    )
                },
        )
    }
}
