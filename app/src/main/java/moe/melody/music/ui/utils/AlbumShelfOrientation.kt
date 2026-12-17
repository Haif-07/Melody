package moe.melody.music.ui.utils

import android.content.pm.ActivityInfo
import android.view.Surface

/** Restore a locked user's actual direction before releasing the app's override. */
internal fun albumShelfRestoreOrientation(previousOrientation: Int, previousRotation: Int, rotationLocked: Boolean): Int {
    if (!rotationLocked || previousOrientation != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) return previousOrientation
    return when (previousRotation) {
        Surface.ROTATION_90 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        Surface.ROTATION_180 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        Surface.ROTATION_270 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
