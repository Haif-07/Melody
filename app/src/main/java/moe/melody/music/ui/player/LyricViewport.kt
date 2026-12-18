package moe.melody.music.ui.player

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun Modifier.lyricRetentionLayout(reservePx: () -> Int): Modifier = layout { measurable, constraints ->
    val keepAlive = reservePx().coerceAtLeast(0)
    val placeable = measurable.measure(
        constraints.copy(maxHeight = constraints.maxHeight + keepAlive * 2),
    )
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(0, -keepAlive)
    }
}

private const val LyricEdgeFadeDp = 100f

internal fun Modifier.portraitLyricViewport(
    topInset: Dp,
    bottomInset: Dp,
    immersiveAlpha: State<Float>,
): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val top = topInset.toPx().coerceIn(0f, size.height)
        val bottom = (size.height - bottomInset.toPx()).coerceIn(top, size.height)
        val fade = LyricEdgeFadeDp.dp.toPx()
        fun edgeAlpha(y: Float, start: Float, end: Float, topBand: Float, bottomBand: Float): Float {
            if (start == end || y < start || y > end) return 0f
            val enter = ((y - start) / topBand.coerceAtLeast(1f)).coerceIn(0f, 1f)
            val exit = ((end - y) / bottomBand.coerceAtLeast(1f)).coerceIn(0f, 1f)
            return minOf(enter, exit)
        }
        val normalBand = minOf(fade, (bottom - top) / 2f)
        val fullBand = minOf(fade, size.height / 2f)
        val normalTopBand = minOf(24.dp.toPx(), normalBand)
        val fullTopBand = minOf(24.dp.toPx(), fullBand)
        val stops = listOf(
            0f, top, top + normalTopBand, bottom - normalBand, bottom,
            fullTopBand, size.height - fullBand, size.height,
        ).distinct().sorted()
        val alpha = immersiveAlpha.value
        val mask = Brush.verticalGradient(
            colorStops = stops.map { y ->
                val opacity = edgeAlpha(y, top, bottom, normalTopBand, normalBand) * (1f - alpha) +
                    edgeAlpha(y, 0f, size.height, fullTopBand, fullBand) * alpha
                y / size.height.coerceAtLeast(1f) to Color.Black.copy(alpha = opacity)
            }.toTypedArray(),
        )
        onDrawWithContent {
            drawContent()
            drawRect(brush = mask, blendMode = BlendMode.DstIn)
        }
    }

internal fun Modifier.lyricViewportHitGuard(
    topInset: Dp,
    bottomInset: Dp,
    immersiveAlpha: State<Float>,
    allowed: MutableState<Boolean>,
): Modifier = pointerInput(topInset, bottomInset, immersiveAlpha) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val top = topInset.toPx()
        val bottom = (size.height - bottomInset.toPx()).coerceIn(top, size.height.toFloat())
        val alpha = immersiveAlpha.value.coerceIn(0f, 1f)
        val upper = top * (1f - alpha)
        val lower = size.height - (size.height - bottom) * (1f - alpha)
        allowed.value = down.position.y >= upper && down.position.y <= lower
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.all { !it.pressed }) break
        }
    }
}
