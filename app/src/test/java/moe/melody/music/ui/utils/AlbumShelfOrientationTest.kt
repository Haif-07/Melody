package moe.melody.music.ui.utils

import android.content.pm.ActivityInfo
import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumShelfOrientationTest {
    @Test fun lockedRotationRestoresEachOriginalDirection() {
        listOf(Surface.ROTATION_0 to ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
            Surface.ROTATION_90 to ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
            Surface.ROTATION_180 to ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT,
            Surface.ROTATION_270 to ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE).forEach { (rotation, expected) ->
            assertEquals(expected, albumShelfRestoreOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, rotation, true))
        }
    }

    @Test fun autoRotationKeepsTheOriginalUnspecifiedPolicy() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
            albumShelfRestoreOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, Surface.ROTATION_0, false))
    }

    @Test fun explicitOrientationPolicyIsPreserved() {
        listOf(ActivityInfo.SCREEN_ORIENTATION_USER, ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR,
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE).forEach {
            assertEquals(it, albumShelfRestoreOrientation(it, Surface.ROTATION_0, true))
        }
    }
}
