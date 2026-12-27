package moe.melody.music.ui.player

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.ceil

internal class PlayerContainerShape(
    private val bounds: Rect,
    private val radius: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(bounds, CornerRadius(radius)))
}

private const val UnderlaySampleScale = 0.5f
private const val UnderlaySampleStartBlurPx = 2f

internal fun Modifier.playerUnderlayBlur(
    sheet: PlayerSheetState,
    enabled: Boolean,
    maxBlurPx: Float,
): Modifier {
    if (!enabled) return this
    return graphicsLayer {
        val blur = maxBlurPx * sheet.progress.coerceIn(0f, 1f)
        // Keep the barely blurred first and last frames at their original resolution.
        renderEffect = if (blur > 0.5f && blur < UnderlaySampleStartBlurPx) {
            BlurEffect(blur, blur, TileMode.Clamp)
        } else null
    }.drawWithCache {
        val sourceSize = size
        val bufferSize = IntSize(
            ceil(sourceSize.width * UnderlaySampleScale).toInt().coerceAtLeast(1),
            ceil(sourceSize.height * UnderlaySampleScale).toInt().coerceAtLeast(1),
        )
        val scaleX = bufferSize.width / sourceSize.width.coerceAtLeast(1f)
        val scaleY = bufferSize.height / sourceSize.height.coerceAtLeast(1f)
        val layer = obtainGraphicsLayer()
        var recordedForClosing: Boolean? = null
        onDrawWithContent {
            val blur = maxBlurPx * sheet.progress.coerceIn(0f, 1f)
            if (blur < UnderlaySampleStartBlurPx) {
                recordedForClosing = null
                drawContent()
                return@onDrawWithContent
            }
            val closing = sheet.isCollapsing
            if (recordedForClosing != closing) {
                // DrawScope.record retargets drawContent to the recording canvas. Record again
                // on dismissal so the returning library includes changes made during playback.
                layer.record(size = bufferSize) {
                    scale(scaleX, scaleY, pivot = Offset.Zero) {
                        this@onDrawWithContent.drawContent()
                    }
                }
                recordedForClosing = closing
            }
            layer.renderEffect = BlurEffect(blur * scaleX, blur * scaleY, TileMode.Clamp)
            scale(1f / scaleX, 1f / scaleY, pivot = Offset.Zero) {
                drawLayer(layer)
            }
        }
    }
}
