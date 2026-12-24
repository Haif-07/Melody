package moe.melody.music.ui.utils

import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.core.view.doOnPreDraw

/** Hand the next drawn frame to system rotation; never time or draw the rotation itself. */
@Composable
internal fun AlbumShelfFrameEffect(enabled: Boolean, onCommitted: () -> Unit) {
    val view = LocalView.current
    val currentOnCommitted = rememberUpdatedState(onCommitted)
    DisposableEffect(view, enabled) {
        if (!enabled) onDispose { } else {
            var pending = true
            var observer: ViewTreeObserver? = null
            val committed = Runnable {
                if (pending) {
                    pending = false
                    currentOnCommitted.value()
                }
            }
            val draw = view.doOnPreDraw {
                if (view.isHardwareAccelerated) {
                    observer = view.viewTreeObserver
                    observer?.registerFrameCommitCallback(committed)
                } else view.postOnAnimation(committed)
            }
            view.invalidate()
            onDispose {
                pending = false
                draw.removeListener()
                observer?.takeIf { it.isAlive }?.unregisterFrameCommitCallback(committed)
                view.removeCallbacks(committed)
            }
        }
    }
}
