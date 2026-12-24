package moe.melody.music.ui.utils

import android.app.Activity
import android.content.pm.ActivityInfo
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One fullscreen visit owns both the landscape request and the return policy. */
internal class AlbumShelfOrientationSession(private val activity: Activity, private val scope: CoroutineScope) {
    private val previousOrientation = activity.requestedOrientation
    private val previousRotation = activity.display?.rotation ?: Surface.ROTATION_0
    val originalLandscape = activity.window.decorView.run { width > height }
    private val rotationLocked = isRotationLocked()
    private var returnRequested = false

    // An unrestricted auto-rotation policy may keep the current landscape direction.
    // Only wait for the original layout when the restored policy requires it.
    val returnsToOriginalLayout get() = when (previousOrientation) {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
        ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT,
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT,
        ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT,
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE,
        ActivityInfo.SCREEN_ORIENTATION_NOSENSOR,
        ActivityInfo.SCREEN_ORIENTATION_LOCKED -> true
        else -> usesUserRotationLock(previousOrientation) && rotationLocked && isRotationLocked()
    }

    fun enterLandscape() {
        if (!returnRequested && !activity.isDestroyed) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    fun requestReturn(): Job? {
        if (returnRequested || activity.isDestroyed) return null
        returnRequested = true
        val restore = albumShelfRestoreOrientation(previousOrientation, previousRotation, rotationLocked && isRotationLocked())
        activity.requestedOrientation = restore
        if (restore == previousOrientation) return null
        // Preserve the user's rotation lock, then release our temporary fixed direction.
        return scope.launch {
            for (attempt in 0 until 15) {
                if (activity.isDestroyed || activity.requestedOrientation != restore) return@launch
                if (activity.display?.rotation == previousRotation) break
                delay(100)
            }
            delay(100)
            if (!activity.isDestroyed && activity.requestedOrientation == restore) {
                activity.requestedOrientation = previousOrientation
            }
        }
    }

    private fun isRotationLocked() = Settings.System.getInt(activity.contentResolver,
        Settings.System.ACCELEROMETER_ROTATION, 1) == 0
}

@Composable
internal fun rememberAlbumShelfOrientationSession(visitId: Long?, exiting: Boolean): AlbumShelfOrientationSession? {
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    val restoration = remember { mutableStateOf<Job?>(null) }
    val session = remember(activity, visitId) {
        if (visitId != null && activity != null) AlbumShelfOrientationSession(activity, scope) else null
    }
    DisposableEffect(session) {
        if (session != null) restoration.value?.cancel()
        onDispose { session?.requestReturn()?.let { restoration.value = it } }
    }
    LaunchedEffect(session, exiting) {
        if (exiting) session?.requestReturn()?.let { restoration.value = it }
    }
    return session
}

/** Restore a locked user's actual direction before releasing the app's override. */
internal fun albumShelfRestoreOrientation(previousOrientation: Int, previousRotation: Int, rotationLocked: Boolean): Int {
    val restoreLocked = previousOrientation == ActivityInfo.SCREEN_ORIENTATION_LOCKED ||
        (rotationLocked && usesUserRotationLock(previousOrientation))
    if (!restoreLocked) return previousOrientation
    return when (previousRotation) {
        Surface.ROTATION_90 -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        Surface.ROTATION_180 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        Surface.ROTATION_270 -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}

private fun usesUserRotationLock(orientation: Int) = when (orientation) {
    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
    ActivityInfo.SCREEN_ORIENTATION_USER,
    ActivityInfo.SCREEN_ORIENTATION_FULL_USER -> true
    else -> false
}
