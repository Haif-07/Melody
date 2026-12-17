package moe.melody.music.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberSkeletonAlpha(active: Boolean = true): State<Float> {
    val motionEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    if (!active || !motionEnabled) return rememberUpdatedState(0.72f)
    return rememberInfiniteTransition(label = "skeletonPulse").animateFloat(
        initialValue = 0.55f, targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
}

@Composable
internal fun SkeletonBlock(modifier: Modifier, alpha: State<Float>, corner: Dp = 8.dp) {
    Box(modifier.graphicsLayer { this.alpha = alpha.value }
        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f), RoundedCornerShape(corner)))
}
