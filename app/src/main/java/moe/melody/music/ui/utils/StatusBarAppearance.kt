package moe.melody.music.ui.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

@Stable
internal class StatusBarAppearanceState {
    private val appearances = mutableStateMapOf<Any, Boolean>()

    fun lightIcons(owner: Any?, fallback: Boolean): Boolean = appearances[owner] ?: fallback
    fun set(owner: Any, lightIcons: Boolean) { appearances[owner] = lightIcons }
    fun remove(owner: Any) { appearances.remove(owner) }
}

internal val LocalStatusBarAppearance = staticCompositionLocalOf<StatusBarAppearanceState?> { null }
internal val LocalStatusBarOwner = staticCompositionLocalOf<Any?> { null }
internal object PlayerStatusBarOwner

// Entries publish preferences; only the shell writes to the window. Covered and
// outgoing entries can stay composed without overriding the visible page.
@Composable
internal fun StatusBarIconAppearance(lightIcons: Boolean, owner: Any? = LocalStatusBarOwner.current) {
    val state = LocalStatusBarAppearance.current
    DisposableEffect(state, owner) {
        onDispose { if (owner != null) state?.remove(owner) }
    }
    SideEffect { if (owner != null) state?.set(owner, lightIcons) }
}

@Composable
internal fun StatusBarAppearanceEffect(state: StatusBarAppearanceState, activeOwner: Any?, fallbackLightIcons: Boolean) {
    val activity = LocalContext.current.findStatusBarActivity()
    val lightIcons = state.lightIcons(activeOwner, fallbackLightIcons)
    val currentLightIcons = rememberUpdatedState(lightIcons)
    fun apply() {
        val window = activity?.window ?: return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val darkIcons = !currentLightIcons.value
        if (controller.isAppearanceLightStatusBars != darkIcons) {
            controller.isAppearanceLightStatusBars = darkIcons
        }
    }
    SideEffect { apply() }
    DisposableEffect(activity) {
        val owner = activity as? LifecycleOwner
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) apply() }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
}

private tailrec fun Context.findStatusBarActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.takeUnless { it === this }?.findStatusBarActivity()
    else -> null
}
