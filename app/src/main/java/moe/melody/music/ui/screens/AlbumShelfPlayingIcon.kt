package moe.melody.music.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AlbumShelfPlayingIcon(playing: Boolean, color: Color = MiuixTheme.colorScheme.onSurface,
                                  outline: Color = Color.Transparent) {
    val phase = if (playing) rememberInfiniteTransition(label = "albumPlaying").animateFloat(
        initialValue = 0f, targetValue = (PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "albumPlayingBars",
    ) else null
    Canvas(Modifier.size(22.dp, 18.dp).semantics {
        contentDescription = if (playing) "正在播放" else "已暂停"
    }) {
        val progress = phase?.value
        val width = size.width / 8f
        repeat(4) { index ->
            val fraction = if (progress == null) 0.35f else
                0.25f + 0.70f * (sin(progress + index * 1.3f) + 1f) * 0.5f
            val height = size.height * fraction
            if (outline.alpha > 0f) {
                val edge = 0.5.dp.toPx()
                drawRoundRect(outline,
                    Offset(width * (0.5f + index * 2f) - edge, size.height - height - edge),
                    Size(width + edge * 2f, height + edge * 2f), CornerRadius(width * 0.5f + edge))
            }
            drawRoundRect(color, Offset(width * (0.5f + index * 2f), size.height - height),
                Size(width, height), CornerRadius(width * 0.5f))
        }
    }
}
