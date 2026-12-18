package moe.melody.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import moe.melody.music.music.LyricWord

private const val LyricFloatMaxOffsetPx = 4f

internal fun lyricGlyphOutsetPx(textHeightPx: Float): Float =
    maxOf(
        textHeightPx * 0.72f,
        textHeightPx * 0.12f + 12f * 3f * 1.12f + LyricFloatMaxOffsetPx,
    )

private const val LyricInactiveAlpha = 0.40f

private data class WordGlyph(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val pulseStartMs: Float,
    val pulseDurationMs: Float,
    val scaleEnabled: Boolean,
    val pulseAmplitude: Float,
    val slice: LyricRasterSlice?,
    val glowSlice: LyricRasterSlice?,
)

private class WordLine(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val glyphs: List<WordGlyph>,
    val slice: LyricRasterSlice?,
) {
    val firstStartTimeMs = glyphs.minOf { it.startTimeMs }
    val lastEndTimeMs = glyphs.maxOf { it.endTimeMs }
}

private class WordRaster(val image: ImageBitmap, val padding: Int) {
    fun slice(left: Float, top: Float, right: Float, bottom: Float): LyricRasterSlice? {
        val start = (left + padding).roundToInt().coerceIn(0, image.width)
        val end = (right + padding).roundToInt().coerceIn(start, image.width)
        val sliceTop = (top + padding).roundToInt().coerceIn(0, image.height)
        val sliceBottom = (bottom + padding).roundToInt().coerceIn(sliceTop, image.height)
        if (end <= start || sliceBottom <= sliceTop) return null
        return LyricRasterSlice(IntOffset(start, sliceTop), IntSize(end - start, sliceBottom - sliceTop))
    }

    fun draw(scope: DrawScope, x: Float, y: Float, slice: LyricRasterSlice, alpha: Float) {
        with(scope) {
            translate(x, y) {
                drawImage(
                    image = image,
                    srcOffset = slice.offset,
                    srcSize = slice.size,
                    dstSize = slice.size,
                    alpha = alpha,
                    filterQuality = FilterQuality.Low,
                )
            }
        }
    }
}

private data class LyricRasterSlice(val offset: IntOffset, val size: IntSize)

private fun prepareWordRaster(
    layout: TextLayoutResult,
    color: Color,
    density: Density,
    layoutDirection: LayoutDirection,
    glowRadiusPx: Float = 0f,
): WordRaster? {
    val lineHeight = (0 until layout.lineCount).maxOfOrNull {
        layout.getLineBottom(it) - layout.getLineTop(it)
    } ?: layout.size.height.toFloat()
    val padding = ceil(maxOf(lineHeight * 0.12f + 2f, glowRadiusPx * 2f)).toInt()
    val width = layout.size.width + padding * 2
    val height = layout.size.height + padding * 2
    if (width <= 0 || height <= 0 || width > 4096 || height > 4096) return null
    val image = ImageBitmap(width, height)
    CanvasDrawScope().draw(density, layoutDirection, GraphicsCanvas(image), Size(width.toFloat(), height.toFloat())) {
        drawText(layout, color = color, topLeft = Offset(padding.toFloat(), padding.toFloat()),
            shadow = if (glowRadiusPx > 0f) Shadow(color, Offset.Zero, glowRadiusPx) else Shadow.None)
    }
    return WordRaster(image, padding)
}

private fun prepareWordLines(
    layout: TextLayoutResult,
    words: List<LyricWord>,
    raster: WordRaster?,
    glowRaster: WordRaster?,
): List<WordLine> {
    if (words.isEmpty() || layout.lineCount == 0) return emptyList()
    val lineCount = layout.lineCount
    val textLength = layout.getLineEnd(lineCount - 1, visibleEnd = true).coerceAtLeast(0)
    if (textLength <= 0) return emptyList()

    val wordOfChar = IntArray(textLength) { -1 }
    val indexInWord = IntArray(textLength)
    var cursor = 0
    words.forEachIndexed { index, word ->
        val count = word.text.length + if (word.hasTrailingSpace) 1 else 0
        for (offset in 0 until count) {
            val at = cursor + offset
            if (at in 0 until textLength) {
                wordOfChar[at] = index
                indexInWord[at] = offset
            }
        }
        cursor += count
    }

    val scaleByWord = BooleanArray(words.size)
    words.forEachIndexed { index, word ->
        val duration = word.endTimeMs - word.startTimeMs
        scaleByWord[index] = duration >= 1_000L && lyricWordIsAnimated(
            word.text,
            duration,
            word.text.length.coerceAtLeast(1),
        )
    }

    val lineTops = FloatArray(lineCount) { layout.getLineTop(it) }
    val lineBottoms = FloatArray(lineCount) { layout.getLineBottom(it) }
    val glyphsByLine = Array(lineCount) { ArrayList<WordGlyph>() }

    for (index in 0 until textLength) {
        val line = layout.getLineForOffset(index)
        val visibleEnd = layout.getLineEnd(line, visibleEnd = true)
        val left = layout.getHorizontalPosition(index, true)
        val lineRight = layout.getLineRight(line)
        val nextOnSameLine = index + 1 <= visibleEnd && layout.getLineForOffset(index + 1) == line
        val right = if (nextOnSameLine) {
            layout.getHorizontalPosition(index + 1, true).takeIf { it > left } ?: lineRight
        } else {
            lineRight
        }
        if (right <= left) continue

        val wordIndex = wordOfChar[index]
        val word = words.getOrNull(wordIndex)
        val charInWord = if (word != null) indexInWord[index] else 0
        val charCount = if (word != null) {
            (word.text.length + if (word.hasTrailingSpace) 1 else 0).coerceAtLeast(1)
        } else {
            1
        }
        val startTime: Long
        val endTime: Long
        if (word != null) {
            val duration = (word.endTimeMs - word.startTimeMs).coerceAtLeast(0L)
            startTime = word.startTimeMs + duration * charInWord / charCount
            endTime = word.startTimeMs + duration * (charInWord + 1) / charCount
        } else {
            startTime = 0L
            endTime = 0L
        }
        val wordDuration = if (word != null) {
            (word.endTimeMs - word.startTimeMs).coerceAtLeast(0L)
        } else {
            0L
        }
        val scaleEnabled = wordIndex >= 0 && scaleByWord[wordIndex]
        val pulseDuration = characterPulseDuration(wordDuration, charCount)
        glyphsByLine[line] += WordGlyph(
            left = left,
            right = right,
            top = lineTops[line],
            bottom = lineBottoms[line],
            startTimeMs = startTime,
            endTimeMs = endTime,
            pulseStartMs = characterPulseStart(
                word?.startTimeMs ?: 0L,
                word?.endTimeMs ?: 0L,
                charInWord,
                charCount,
                pulseDuration,
            ),
            pulseDurationMs = pulseDuration,
            scaleEnabled = scaleEnabled,
            pulseAmplitude = if (scaleEnabled) 0.06f + 0.06f * lyricPulseIntensity(wordDuration) else 0f,
            slice = raster?.slice(left, lineTops[line], right, lineBottoms[line]),
            glowSlice = glowRaster?.slice(
                left, lineTops[line] - glowRaster.padding,
                right, lineBottoms[line] + glowRaster.padding,
            ),
        )
    }

    return (0 until lineCount).mapNotNull { line ->
        val glyphs = glyphsByLine[line]
        if (glyphs.isEmpty()) return@mapNotNull null
        val left = glyphs.minOf { it.left }
        val right = glyphs.maxOf { it.right }
        WordLine(
            left = left,
            right = right,
            top = lineTops[line],
            bottom = lineBottoms[line],
            glyphs = glyphs,
            slice = raster?.slice(left, lineTops[line], right, lineBottoms[line]),
        )
    }
}

private fun lyricWordIsAnimated(text: String, durationMs: Long, charCount: Int): Boolean {
    if (durationMs < 1_000L) return false
    val visible = text.filterNot { it.isWhitespace() || it.code.isPunctuationCode() }
    if (visible.isEmpty()) return false
    val cjk = visible.all {
        it.code in 0x3400..0x4DBF || it.code in 0x4E00..0x9FFF ||
            it.code in 0xF900..0xFAFF || it.code in 0x20000..0x323AF
    }
    return cjk || durationMs.toDouble() / charCount.coerceAtLeast(1) > 200.0
}

private fun Int.isPunctuationCode(): Boolean = when (Character.getType(this)) {
    Character.CONNECTOR_PUNCTUATION.toInt(), Character.DASH_PUNCTUATION.toInt(),
    Character.START_PUNCTUATION.toInt(), Character.END_PUNCTUATION.toInt(),
    Character.INITIAL_QUOTE_PUNCTUATION.toInt(), Character.FINAL_QUOTE_PUNCTUATION.toInt(),
    Character.OTHER_PUNCTUATION.toInt() -> true
    else -> false
}

@Composable
internal fun WordRevealCanvas(
    layout: TextLayoutResult?,
    words: List<LyricWord>,
    position: () -> Float,
    color: Color,
    rowAlpha: Float,
    focused: Boolean,
    liftStrength: Float,
    alignFraction: State<Float>,
    fontSizePx: Float,
    density: Density,
    layoutDirection: LayoutDirection,
    modifier: Modifier = Modifier,
) {
    if (layout == null || layout.lineCount == 0) return
    val raster = remember(layout, color, density, layoutDirection) {
        prepareWordRaster(layout, color, density, layoutDirection)
    }
    val glowRaster = remember(layout, color, density, layoutDirection, fontSizePx) {
        prepareWordRaster(layout, color, density, layoutDirection, glowRadiusPx = fontSizePx * 0.15f)
    }
    val lines = remember(layout, words, raster, glowRaster) {
        prepareWordLines(layout, words, raster, glowRaster)
    }
    val layerPaint = remember { Paint() }
    val heightDp = with(density) { layout.size.height.toDp() }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp),
    ) {
        drawWordReveal(
            layout = layout,
            lines = lines,
            raster = raster,
            glowRaster = glowRaster,
            positionMs = position(),
            color = color,
            rowAlpha = rowAlpha,
            focused = focused,
            liftStrength = liftStrength,
            alignFraction = alignFraction.value,
            fontSizePx = fontSizePx,
            layerPaint = layerPaint,
        )
    }
}

private fun DrawScope.drawWordReveal(
    layout: TextLayoutResult,
    lines: List<WordLine>,
    raster: WordRaster?,
    glowRaster: WordRaster?,
    positionMs: Float,
    color: Color,
    rowAlpha: Float,
    focused: Boolean,
    liftStrength: Float,
    alignFraction: Float,
    fontSizePx: Float,
    layerPaint: Paint,
) {
    if (lines.isEmpty() || size.width <= 0f) return
    val effectScale = (fontSizePx / 72f).coerceAtLeast(0f)
    val fadeWidthPx = (fontSizePx * 0.28f).coerceAtLeast(1f)
    val activeAlpha = rowAlpha
    val inactiveAlpha = if (focused) LyricInactiveAlpha else rowAlpha
    val motionStrength = liftStrength.coerceIn(0f, 1f)
    val canvasWidth = size.width

    for (lineIndex in lines.indices) {
        val line = lines[lineIndex]
        val lineWidth = (line.right - line.left).coerceAtLeast(1f)
        val alignOffset = ((canvasWidth - lineWidth) / 2f - line.left) * alignFraction
        withTransform({ translate(left = alignOffset) }) {
            val raisedY = -LyricFloatMaxOffsetPx * effectScale * motionStrength
            if (raster == null) {
                clipRect(line.left, line.top, line.right, line.bottom) {
                    drawText(layout, color = color.copy(alpha = inactiveAlpha), shadow = Shadow.None)
                }
                for (glyphIndex in line.glyphs.indices) {
                    val glyph = line.glyphs[glyphIndex]
                    val reveal = timedGlyphReveal(positionMs, glyph)
                    if (reveal <= 0f) continue
                    clipRect(glyph.left, glyph.top,
                        glyph.left + (glyph.right - glyph.left) * reveal, glyph.bottom) {
                        drawText(layout, color = color.copy(alpha = activeAlpha), shadow = Shadow.None)
                    }
                }
                return@withTransform
            }
            if (positionMs < line.firstStartTimeMs) {
                line.slice?.let { slice ->
                    raster.draw(this, line.left, line.top, slice, inactiveAlpha)
                }
                return@withTransform
            }
            if (positionMs >= line.lastEndTimeMs) {
                line.slice?.let { slice ->
                    raster.draw(this, line.left, line.top + raisedY, slice, activeAlpha)
                }
                return@withTransform
            }
            for (glyphIndex in line.glyphs.indices) {
                val glyph = line.glyphs[glyphIndex]
                // Each glyph owns its reveal clock, including after a line wrap or seek.
                val reveal = timedGlyphReveal(positionMs, glyph)
                val lift = lyricRevealFloatOffset(reveal) * effectScale * motionStrength
                val revealing = reveal > 0f && reveal < 1f
                val revealPulse = if (revealing) sin(reveal * Math.PI).toFloat() else 0f
                val pulse = if (revealing && glyph.scaleEnabled) glyphPulse(positionMs, glyph)
                    else revealPulse
                val glyphScale = if (reveal > 0f && reveal < 1f) {
                    1f + (if (glyph.scaleEnabled) glyph.pulseAmplitude else 0.045f) *
                        pulse * motionStrength
                } else {
                    1f
                }
                val slice = glyph.slice ?: continue
                withTransform(
                    {
                        if (glyphScale != 1f) {
                            scale(
                                glyphScale,
                                glyphScale,
                                Offset(
                                    glyph.left + (glyph.right - glyph.left) / 2f,
                                    glyph.top + lift + (glyph.bottom - glyph.top) / 2f,
                                ),
                            )
                        }
                    },
                ) {
                    val glow = revealPulse.coerceAtLeast(0f) *
                        (if (glyph.scaleEnabled) 0.36f else 0.20f) * motionStrength * activeAlpha
                    if (glow > 0.001f && glowRaster != null) {
                        glyph.glowSlice?.let { glowSlice ->
                            glowRaster.draw(this, glyph.left,
                                glyph.top - glowRaster.padding + lift, glowSlice, glow)
                        }
                    }
                    if (reveal <= 0f || reveal >= 1f) {
                        raster.draw(this, glyph.left, glyph.top + lift, slice,
                            if (reveal >= 1f) activeAlpha else inactiveAlpha)
                    } else {
                        val fade = lyricFadeBounds(glyph.left, glyph.right,
                            glyph.left + (glyph.right - glyph.left) * reveal, fadeWidthPx)
                        val layerTop = glyph.top + lift - raster.padding
                        val layerBottom = glyph.bottom + raster.padding
                        drawIntoCanvas { canvas ->
                            canvas.saveLayer(Rect(glyph.left, layerTop, glyph.right, layerBottom), layerPaint)
                            raster.draw(this, glyph.left, glyph.top + lift, slice, 1f)
                            drawRect(
                                brush = inlineFadeBrush(fade, activeAlpha, inactiveAlpha, canvasWidth),
                                topLeft = Offset(glyph.left, layerTop),
                                size = Size(glyph.right - glyph.left, layerBottom - layerTop),
                                blendMode = BlendMode.DstIn,
                            )
                            canvas.restore()
                        }
                    }
                }
            }
        }
    }
}

private fun inlineFadeBrush(
    fade: LyricFadeBounds,
    activeAlpha: Float,
    inactiveAlpha: Float,
    canvasWidth: Float,
): Brush {
    val width = canvasWidth.coerceAtLeast(1f)
    val startStop = (fade.startX / width).coerceIn(0f, 1f)
    val endStop = (fade.endX / width).coerceIn(startStop, 1f)
    val active = Color.White.copy(alpha = activeAlpha.coerceIn(0f, 1f))
    val inactive = Color.White.copy(alpha = inactiveAlpha.coerceIn(0f, 1f))
    return Brush.horizontalGradient(
        0f to active,
        startStop to active,
        endStop to inactive,
        1f to inactive,
        startX = 0f,
        endX = width,
    )
}

private fun glyphPulse(positionMs: Float, glyph: WordGlyph): Float {
    val duration = glyph.pulseDurationMs
    if (duration <= 0f) return if (positionMs >= glyph.pulseStartMs) 1f else 0f
    val progress = ((positionMs - glyph.pulseStartMs) / duration).coerceIn(0f, 1f)
    return sin(progress * Math.PI).toFloat().let { it * it }
}

private data class LyricFadeBounds(val startX: Float, val endX: Float)

private fun lyricFadeBounds(minX: Float, maxX: Float, pixelPosition: Float, fadeWidthPx: Float): LyricFadeBounds {
    val width = maxX - minX
    if (width <= 0f) return LyricFadeBounds(minX, minX)
    val fadeWidth = fadeWidthPx.coerceIn(0f, width)
    val progress = ((pixelPosition - minX) / width).coerceIn(0f, 1f)
    val end = (width + fadeWidth) * progress
    return LyricFadeBounds(
        minX + (end - fadeWidth).coerceIn(0f, width),
        minX + end.coerceIn(0f, width),
    )
}

private fun timedGlyphReveal(positionMs: Float, glyph: WordGlyph): Float {
    if (positionMs < glyph.startTimeMs) return 0f
    if (positionMs >= glyph.endTimeMs) return 1f
    return ((positionMs - glyph.startTimeMs) /
        (glyph.endTimeMs - glyph.startTimeMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
}

private fun lyricRevealFloatOffset(progress: Float): Float =
    -LyricFloatMaxOffsetPx * (1f - cos(progress.coerceIn(0f, 1f) * Math.PI).toFloat()) / 2f

private fun characterPulseDuration(wordDurationMs: Long, characterCount: Int): Float {
    val windowFraction = if (characterCount <= 10) 0.68f else 4f / (characterCount + 3)
    return wordDurationMs.coerceAtLeast(0L) * windowFraction
}

private fun characterPulseStart(
    wordStartTimeMs: Long,
    wordEndTimeMs: Long,
    characterIndex: Int,
    characterCount: Int,
    duration: Float,
): Float {
    val boundedCharacterCount = characterCount.coerceAtLeast(1)
    val characterRatio = if (boundedCharacterCount > 1) {
        characterIndex.coerceIn(0, boundedCharacterCount - 1).toFloat() /
            (boundedCharacterCount - 1)
    } else {
        0.5f
    }
    val latestStartTimeMs = wordEndTimeMs - duration
    return wordStartTimeMs + (latestStartTimeMs - wordStartTimeMs) * characterRatio
}

private fun lyricPulseIntensity(durationMs: Long): Float {
    val durationRatio = ((durationMs - 1_000L) / 2_000f).coerceIn(0f, 1f)
    return durationRatio * durationRatio * (3f - 2f * durationRatio)
}
