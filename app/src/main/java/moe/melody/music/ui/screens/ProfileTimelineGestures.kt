package moe.melody.music.ui.screens

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Stable
internal class TimelineViewport {
    var zoom by mutableFloatStateOf(1f)
        private set
    var startSeconds by mutableFloatStateOf(0f)
        private set
    val windowSeconds: Float get() = 86_400f / zoom

    /** A selected hour is exact; clustered event expansion can still add context via focus. */
    fun focusHour(hour: Int) {
        zoom = 24f
        startSeconds = hour.coerceIn(0, 23) * 3600f
    }

    fun transform(anchorFraction: Float, panFraction: Float, zoomChange: Float) {
        val anchor = startSeconds + anchorFraction * windowSeconds
        zoom = (zoom * zoomChange).coerceIn(1f, 1440f)
        startSeconds = (anchor - anchorFraction * windowSeconds - panFraction * windowSeconds)
            .coerceIn(0f, (86_400f - windowSeconds).coerceAtLeast(0f))
    }

    fun focus(start: Float, end: Float) {
        val window = ((end - start) * 1.1f).coerceIn(60f, 86_400f)
        zoom = 86_400f / window
        startSeconds = (start - window * 0.05f).coerceIn(0f, 86_400f - window)
    }
}

internal fun Modifier.timelineGestures(viewport: TimelineViewport, enabled: Boolean,
    onTap: (Offset) -> Unit): Modifier = pointerInput(viewport, enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val inset = 22.dp.toPx()
        val width = (size.width - 2 * inset).coerceAtLeast(1f)
        var multiTouch = false
        var dragging = false
        var cancelled = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val fingers = event.changes.count { it.pressed }
            if (fingers >= 2) {
                multiTouch = true
                dragging = true
                val centroid = event.calculateCentroid(useCurrent = false)
                val anchor = if (centroid.x.isFinite()) ((centroid.x - inset) / width).coerceIn(0f, 1f) else 0.5f
                val change = event.calculateZoom().takeIf { it.isFinite() && it > 0f } ?: 1f
                viewport.transform(anchor, event.calculatePan().x / width, change)
                event.changes.forEach { it.consume() }
            } else if (fingers == 1) {
                val pointer = event.changes.first { it.pressed }
                if (multiTouch) {
                    viewport.transform(0.5f, (pointer.position.x - pointer.previousPosition.x) / width, 1f)
                    pointer.consume()
                } else {
                    val distance = pointer.position - down.position
                    if (!dragging && !cancelled && distance.getDistance() > viewConfiguration.touchSlop) {
                        if (viewport.zoom > 1f && abs(distance.x) > abs(distance.y)) dragging = true
                        else cancelled = true
                    }
                    if (dragging) {
                        viewport.transform(0.5f, (pointer.position.x - pointer.previousPosition.x) / width, 1f)
                        pointer.consume()
                    }
                }
            } else {
                val up = event.changes.firstOrNull { it.id == down.id }
                if (!multiTouch && !dragging && !cancelled && up != null &&
                    (up.position - down.position).getDistance() <= viewConfiguration.touchSlop && !up.isConsumed) {
                    onTap(up.position)
                    up.consume()
                }
                break
            }
        }
    }
}
