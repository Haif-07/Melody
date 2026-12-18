package moe.melody.music.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumShelfTransformTest {
    @Test fun frontCoverKeepsItsSizeAndArtworkPivot() {
        val transform = AlbumShelfTransform()
        transform.update(0f, 620f, false, 0f, -720f, 0f)
        assertEquals(1f, transform.scaleX, 0.0001f)
        assertEquals(1f, transform.scaleY, 0.0001f)
        assertEquals(0f, transform.rotationY, 0.0001f)
        assertEquals(0f, transform.translationX, 0.0001f)
        assertEquals(310f, transform.pivotY, 0.0001f)
    }

    @Test fun SideCoversHaveMirroredProjectionAndTranslation() {
        for (distance in listOf(1f, 2f, 3f)) {
            val left = AlbumShelfTransform()
            val right = AlbumShelfTransform()
            left.update(-distance, 620f, false, 0f, -720f, 0f)
            right.update(distance, 620f, false, 0f, -720f, 0f)
            assertEquals(left.scaleX, right.scaleX, 0.0001f)
            assertEquals(left.scaleY, right.scaleY, 0.0001f)
            assertEquals(-left.rotationY, right.rotationY, 0.0001f)
            assertEquals(-left.translationX, right.translationX, 0.0001f)
            assertTrue(left.cameraDistance > 0f)
        }
    }

    @Test fun selectedSideCoverBecomesFrontFacingAtTheExpandedPosition() {
        val transform = AlbumShelfTransform()
        transform.update(-2f, 620f, true, 1f, -720f, 0f)
        assertEquals(1f, transform.scaleX, 0.0001f)
        assertEquals(1f, transform.scaleY, 0.0001f)
        assertEquals(0f, transform.rotationY, 0.0001f)
        assertEquals(-720f, transform.translationX, 0.0001f)
        assertEquals(0f, transform.translationY, 0.0001f)
        assertEquals(1f, transform.alpha, 0.0001f)
    }
}
