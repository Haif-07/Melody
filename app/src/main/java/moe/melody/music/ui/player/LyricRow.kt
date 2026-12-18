package moe.melody.music.ui.player

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import moe.melody.music.music.LyricLine
import top.yukonga.miuix.kmp.basic.Text

internal const val LyricRowRestingAlpha = 0.58f

@Composable
internal fun LyricRow(
    line: LyricLine,
    distance: Int,
    isCurrent: Boolean,
    translationMotion: LyricTranslationMotion,
    centered: Boolean,
    baseFontSize: Float,
    baseFontWeight: Int,
    showRoman: Boolean,
    romanMode: String,
    density: Density,
    layoutDirection: LayoutDirection,
    blurEnabled: Boolean,
    shift: () -> Float,
    wordByWord: Boolean,
    wordPosition: () -> Float,
    seekEnabled: () -> Boolean,
    onSeek: (Long) -> Unit,
    onAlphaSettled: (Float) -> Unit,
    onDismiss: (() -> Unit)?,
) {
    val hasRoman = showRoman && line.roman.isNotBlank()
    val romanParallel = hasRoman && romanMode == "parallel"
    val secondary = if (hasRoman && !romanParallel) {
        line.roman
    } else {
        line.translation
    }
    val romanAbove = if (romanParallel) line.roman else ""
    val hasRomanAbove = romanAbove.isNotBlank() && line.text.isNotBlank()
    val hasSecondary = secondary.isNotBlank() && line.text.isNotBlank()
    val secondaryExpansion = if (hasSecondary) translationMotion.expansion.value else 0f
    val secondaryOpacity = if (hasSecondary) translationMotion.opacity.value else 0f
    val romanExpansion = if (hasRomanAbove) translationMotion.expansion.value else 0f
    val romanOpacity = if (hasRomanAbove) translationMotion.opacity.value else 0f
    val lyricFontScale = baseFontSize / LYRIC_PRIMARY_FONT_SIZE_SP

    val targetAlpha = if (isCurrent) 1f else when (distance) {
        1 -> LyricRowRestingAlpha
        2 -> 0.44f
        else -> 0.30f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = 240, easing = LinearOutSlowInEasing),
        label = "lyricRowAlpha",
    )
    LaunchedEffect(targetAlpha) {
        snapshotFlow { alpha }.first { abs(it - targetAlpha) < 0.002f }
        onAlphaSettled(targetAlpha)
    }
    val blurDp by animateDpAsState(
        targetValue = if (!blurEnabled || isCurrent) {
            0.dp
        } else {
            (distance * 1.6f).coerceAtMost(5.5f).dp
        },
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "lyricRowBlur",
    )

    val fontSize = baseFontSize.sp
    val translationSize = (baseFontSize * 0.81f).sp
    val mainLineHeight = (baseFontSize * 1.43f).sp
    val translationLineHeight = (baseFontSize * 1.14f).sp
    val baseWeight = baseFontWeight
    val fontWeight = FontWeight(baseWeight)
    val translationWeight = FontWeight((baseWeight - 100).coerceAtLeast(300))

    val alignFraction = animateFloatAsState(
        targetValue = if (centered) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyricAlignFraction",
    )
    var mainLayout by remember(line.text) { mutableStateOf<TextLayoutResult?>(null) }
    var secondaryLayout by remember(secondary) { mutableStateOf<TextLayoutResult?>(null) }
    var romanLayout by remember(romanAbove) { mutableStateOf<TextLayoutResult?>(null) }
    val secondaryGapPx = with(density) { LYRIC_TRANSLATION_GAP_DP.dp.roundToPx() }
    val blurRadiusPx = with(density) { blurDp.toPx() }
    val glyphOutsetPx = lyricGlyphOutsetPx(with(density) { fontSize.toPx() } * 1.43f)
    val glyphOutset = with(density) { glyphOutsetPx.toDp() }
    val blurOutset = with(density) { (blurRadiusPx * 3f).toDp() }
    val secondaryFullPx = (
        secondaryLayout?.size?.height?.toFloat()
            ?: with(density) { translationLineHeight.toPx() }
        ) + secondaryGapPx
    val romanAboveFullPx = if (hasRomanAbove) {
        with(density) { translationLineHeight.toPx() } + secondaryGapPx
    } else {
        0f
    }

    val rowLayerOutsets = LayerOutsets(
        left = glyphOutset + blurOutset,
        top = with(density) { (glyphOutsetPx + romanAboveFullPx).toDp() } + blurOutset,
        right = glyphOutset + blurOutset,
        bottom = with(density) { (glyphOutsetPx + secondaryFullPx).toDp() } + blurOutset,
    )

    val liftStrength = if (isCurrent) {
        1f
    } else {
        ((alpha - LyricRowRestingAlpha) / (1f - LyricRowRestingAlpha)).coerceIn(0f, 1f)
    }
    val drawsWords = wordByWord && line.words.isNotEmpty() && mainLayout != null &&
        (isCurrent || alpha > LyricRowRestingAlpha + 0.002f)
    val drawsRomanWords = drawsWords && hasRomanAbove && line.romanWords.isNotEmpty() &&
        romanLayout != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = shift()
                compositingStrategy = if (blurRadiusPx > 0f) {
                    CompositingStrategy.Offscreen
                } else {
                    CompositingStrategy.Auto
                }
                renderEffect = if (blurRadiusPx > 0f) {
                    BlurEffect(blurRadiusPx, blurRadiusPx, TileMode.Clamp)
                } else {
                    null
                }
                outsets = rowLayerOutsets
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!seekEnabled()) return@clickable
                if (isCurrent) onDismiss?.invoke() else onSeek(line.timeMs)
            }
            .padding(vertical = lyricTranslationPaddingDp(secondaryExpansion, lyricFontScale).dp),
    ) {
        if (hasRomanAbove) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val height = ((placeable.height + secondaryGapPx) * romanExpansion)
                            .roundToInt()
                        layout(placeable.width, height.coerceIn(0, constraints.maxHeight)) {
                            placeable.place(0, 0)
                        }
                    }
                    .clipToBounds()
                    .graphicsLayer {
                        this.alpha = romanOpacity
                        outsets = LayerOutsets(
                            left = 0.dp,
                            top = with(density) {
                                (translationLineHeight.toPx() + secondaryGapPx) *
                                    (1f - romanExpansion.coerceIn(0f, 1f))
                            }.toDp(),
                            right = 0.dp,
                            bottom = 0.dp,
                        )
                    },
            ) {
                Text(
                    text = romanAbove,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedTextAlignment(romanLayout, alignFraction)
                        .graphicsLayer { this.alpha = if (drawsRomanWords) 0f else 1f }
                        .then(
                            if (romanOpacity == 0f) {
                                Modifier.clearAndSetSemantics { }
                            } else {
                                Modifier
                            },
                        ),
                    color = Color.White.copy(alpha = alpha * 0.78f),
                    fontSize = translationSize,
                    fontWeight = translationWeight,
                    textAlign = TextAlign.Start,
                    lineHeight = translationLineHeight,
                    onTextLayout = { romanLayout = it },
                )
                if (drawsRomanWords && romanLayout != null) {
                    WordRevealCanvas(
                        layout = romanLayout,
                        words = line.romanWords,
                        position = wordPosition,
                        color = Color.White,
                        rowAlpha = alpha * 0.78f,
                        focused = isCurrent,
                        liftStrength = liftStrength,
                        alignFraction = alignFraction,
                        fontSizePx = with(density) { translationSize.toPx() },
                        density = density,
                        layoutDirection = layoutDirection,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (line.text.isNotBlank()) {
            if (drawsWords) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = line.text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { this.alpha = 0f },
                        color = Color.White,
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        textAlign = TextAlign.Start,
                        lineHeight = mainLineHeight,
                        onTextLayout = { mainLayout = it },
                    )
                    WordRevealCanvas(
                        layout = mainLayout,
                        words = line.words,
                        position = wordPosition,
                        color = Color.White,
                        rowAlpha = alpha,
                        focused = isCurrent,
                        liftStrength = liftStrength,
                        alignFraction = alignFraction,
                        fontSizePx = with(density) { fontSize.toPx() },
                        density = density,
                        layoutDirection = layoutDirection,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                Text(
                    text = line.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedTextAlignment(mainLayout, alignFraction),
                    color = Color.White.copy(alpha = alpha),
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    textAlign = TextAlign.Start,
                    lineHeight = mainLineHeight,
                    onTextLayout = { mainLayout = it },
                )
            }
        } else {
            Spacer(Modifier.height(10.dp))
        }
        if (hasSecondary) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = secondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minHeight = 0))
                            val height = ((placeable.height + secondaryGapPx) * secondaryExpansion)
                                .roundToInt()
                            layout(placeable.width, height.coerceIn(0, constraints.maxHeight)) {
                                placeable.place(0, secondaryGapPx)
                            }
                        }
                        .animatedTextAlignment(secondaryLayout, alignFraction)
                        .graphicsLayer {
                            this.alpha = secondaryOpacity

                            outsets = LayerOutsets(
                                left = 0.dp,
                                top = 0.dp,
                                right = 0.dp,
                                bottom = with(density) {
                                    (secondaryFullPx * (1f - secondaryExpansion.coerceIn(0f, 1f))).toDp()
                                },
                            )
                        }
                        .then(
                            if (secondaryOpacity == 0f) {
                                Modifier.clearAndSetSemantics { }
                            } else {
                                Modifier
                            },
                        ),
                    color = Color.White.copy(alpha = alpha * 0.78f),
                    fontSize = translationSize,
                    fontWeight = translationWeight,
                    textAlign = TextAlign.Start,
                    lineHeight = translationLineHeight,
                    onTextLayout = { secondaryLayout = it },
                )
            }
        }
    }
}

private fun Modifier.animatedTextAlignment(
    layout: TextLayoutResult?,
    progress: State<Float>,
): Modifier = drawWithContent {
    if (layout == null || layout.lineCount == 0) {
        drawContent()
    } else {
        repeat(layout.lineCount) { lineIndex ->
            val lineLeft = layout.getLineLeft(lineIndex)
            val lineRight = layout.getLineRight(lineIndex)
            val lineWidth = lineRight - lineLeft
            val offset = ((size.width - lineWidth) / 2f - lineLeft) * progress.value
            withTransform({ translate(left = offset) }) {
                clipRect(
                    left = -size.width,
                    top = layout.getLineTop(lineIndex),
                    right = size.width * 2f,
                    bottom = layout.getLineBottom(lineIndex),
                ) {
                    this@drawWithContent.drawContent()
                }
            }
        }
    }
}
