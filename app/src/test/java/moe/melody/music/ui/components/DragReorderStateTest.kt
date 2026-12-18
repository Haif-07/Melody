package moe.melody.music.ui.components

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DragReorderStateTest {
    private val rows = listOf(
        ReorderGeom(0, 0f, 0f, 100f, 60f),
        ReorderGeom(1, 0f, 60f, 100f, 60f),
        ReorderGeom(2, 0f, 120f, 100f, 60f),
    )

    private fun state(verticalOnly: Boolean) = DragReorderState(
        CoroutineScope(Dispatchers.Unconfined), { _, _ -> }, verticalOnly,
    )

    @Test fun horizontalMovementDoesNotMoveOrReorderAVerticalList() {
        val state = state(true)
        assertTrue(state.start(1) { rows })
        state.drag(Offset(300f, 0f))
        assertEquals(Offset.Zero, state.dragOffset)
        assertEquals(Offset(50f, 90f), state.pointer)
        assertEquals(1, state.targetIndex)
    }

    @Test fun diagonalMovementOnlyUsesTheVerticalDistance() {
        val state = state(true)
        assertTrue(state.start(0) { rows })
        state.drag(Offset(-400f, 120f))
        assertEquals(Offset(0f, 120f), state.dragOffset)
        assertEquals(2, state.targetIndex)
        assertEquals(Offset(0f, -60f), state.offsetFor(1))
        assertEquals(Offset(0f, -60f), state.offsetFor(2))
    }

    @Test fun otherReorderSurfacesCanKeepBothAxes() {
        val state = state(false)
        assertTrue(state.start(1) { rows })
        state.drag(Offset(40f, 20f))
        assertEquals(Offset(40f, 20f), state.dragOffset)
    }
}
