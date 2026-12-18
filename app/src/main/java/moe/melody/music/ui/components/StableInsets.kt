package moe.melody.music.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

internal val LocalSystemBarsHidden = staticCompositionLocalOf { false }

@Composable
internal fun StableTopAppBarInset(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                (if (LocalSystemBarsHidden.current) WindowInsets.captionBar
                else WindowInsets.statusBarsIgnoringVisibility.union(WindowInsets.captionBar))
                    .only(WindowInsetsSides.Top),
            )
            .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
    ) {
        content()
    }
}

@Composable
internal fun Modifier.stableTopAppBarHorizontalInsets(): Modifier =
    windowInsetsPadding(
        (if (LocalSystemBarsHidden.current) WindowInsets.displayCutout
        else WindowInsets.displayCutout.union(WindowInsets.navigationBarsIgnoringVisibility))
            .only(WindowInsetsSides.Horizontal),
    )
