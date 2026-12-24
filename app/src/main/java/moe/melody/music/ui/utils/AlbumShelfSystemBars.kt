package moe.melody.music.ui.utils

import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

@Suppress("DEPRECATION")
private data class AlbumShelfWindowState(
    val statusVisible: Boolean,
    val navigationVisible: Boolean,
    val behavior: Int,
    val fullscreen: Int,
    val rotationAnimation: Int,
    val cutoutMode: Int,
) {
    fun apply(window: Window, controller: WindowInsetsControllerCompat, immersive: Boolean, restoring: Boolean = false) {
        val attributes = window.attributes
        val flags = if (immersive) attributes.flags or WindowManager.LayoutParams.FLAG_FULLSCREEN
            else (attributes.flags and WindowManager.LayoutParams.FLAG_FULLSCREEN.inv()) or fullscreen
        val rotation = if (restoring) rotationAnimation else WindowManager.LayoutParams.ROTATION_ANIMATION_ROTATE
        val cutout = if (immersive) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS else cutoutMode
        if (attributes.flags != flags || attributes.rotationAnimation != rotation || attributes.layoutInDisplayCutoutMode != cutout) {
            attributes.flags = flags
            attributes.rotationAnimation = rotation
            attributes.layoutInDisplayCutoutMode = cutout
            window.attributes = attributes
        }
        controller.systemBarsBehavior = if (immersive) WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE else behavior
        if (immersive) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            if (statusVisible) controller.show(WindowInsetsCompat.Type.statusBars())
            else controller.hide(WindowInsetsCompat.Type.statusBars())
            if (navigationVisible) controller.show(WindowInsetsCompat.Type.navigationBars())
            else controller.hide(WindowInsetsCompat.Type.navigationBars())
        }
    }
}

@Composable
@Suppress("DEPRECATION")
internal fun AlbumShelfWindowEffect(immersive: Boolean) {
    val activity = LocalActivity.current
    val window = activity?.window
    val controller = remember(window) {
        window?.let { WindowCompat.getInsetsController(it, it.decorView) }
    }
    val original = remember(window, controller) {
        if (window == null || controller == null) null else {
            val insets = ViewCompat.getRootWindowInsets(window.decorView)
            AlbumShelfWindowState(
                statusVisible = insets?.isVisible(WindowInsetsCompat.Type.statusBars()) ?: true,
                navigationVisible = insets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true,
                behavior = controller.systemBarsBehavior,
                fullscreen = window.attributes.flags and WindowManager.LayoutParams.FLAG_FULLSCREEN,
                rotationAnimation = window.attributes.rotationAnimation,
                cutoutMode = window.attributes.layoutInDisplayCutoutMode,
            )
        }
    }
    val currentImmersive = rememberUpdatedState(immersive)
    DisposableEffect(activity, window, controller, original) {
        if (window == null || controller == null || original == null) onDispose { } else {
            val owner = activity as? LifecycleOwner
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) original.apply(window, controller, currentImmersive.value)
            }
            owner?.lifecycle?.addObserver(observer)
            onDispose {
                owner?.lifecycle?.removeObserver(observer)
                original.apply(window, controller, immersive = false, restoring = true)
            }
        }
    }
    // Preserve the complete source page until rotation. Immersive bars and cutout
    // settings join the shelf in the first measured landscape frame.
    DisposableEffect(window, controller, original, immersive) {
        if (window != null && controller != null) original?.apply(window, controller, immersive)
        onDispose { }
    }
    val focused = WindowFocusState.focused
    LaunchedEffect(immersive, focused, window, controller, original) {
        if (focused && window != null && controller != null) {
            original?.apply(window, controller, immersive)
        }
    }
}
