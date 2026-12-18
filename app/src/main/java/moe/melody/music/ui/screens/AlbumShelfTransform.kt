package moe.melody.music.ui.screens

import android.graphics.Matrix
import android.graphics.RenderNode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin

internal const val AlbumShelfFrontSpread = 0.68f
private const val AlbumShelfSideSpread = 0.65f
private const val AlbumShelfSideAngle = 60f
private const val AlbumShelfSideScale = 0.70f
private const val AlbumShelfCameraDepth = 2.2f
private const val AlbumShelfCameraUnit = 72f

/** The same native layer transform is used for drawing and picking a cover. */
internal class AlbumShelfTransform {
    var scaleX = 1f
        private set
    var scaleY = 1f
        private set
    var rotationY = 0f
        private set
    var translationX = 0f
        private set
    var translationY = 0f
        private set
    var pivotY = 0f
        private set
    var cameraDistance = 0f
        private set
    var alpha = 1f
        private set

    fun update(distance: Float, width: Float, selected: Boolean, expansion: Float,
               expandedOffset: Float, edgeTranslation: Float) {
        val depth = abs(distance)
        val focusDistance = depth.coerceAtMost(1f)
        val angle = -distance.coerceIn(-1f, 1f) * AlbumShelfSideAngle * (PI / 180.0).toFloat()
        val scale = (1f - focusDistance * (1f - AlbumShelfSideScale)) /
            (1f + (depth - focusDistance) * 0.30f)
        val rowX = sign(distance) * (AlbumShelfFrontSpread * focusDistance +
            AlbumShelfSideSpread * (depth - focusDistance))
        val rotatedX = scale * cos(angle)
        val rotatedZ = scale * sin(angle)
        val projectedX = rotatedX - rowX * rotatedZ / AlbumShelfCameraDepth
        scaleX = hypot(projectedX, rotatedZ)
        scaleY = scale
        rotationY = atan2(rotatedZ, projectedX) * (180.0 / PI).toFloat()
        translationX = rowX * width + edgeTranslation
        val pivotShift = focusDistance * 0.035f / AlbumShelfSideScale * width
        translationY = pivotShift
        pivotY = width * 0.5f - pivotShift
        cameraDistance = width * AlbumShelfCameraDepth / AlbumShelfCameraUnit
        alpha = if (selected) 1f else 1f - expansion
        if (selected) {
            scaleX += (1f - scaleX) * expansion
            scaleY += (1f - scaleY) * expansion
            rotationY *= 1f - expansion
            translationX += (expandedOffset - translationX) * expansion
            translationY *= 1f - expansion
        }
    }
}

/** Compose's coordinate matrix omits camera perspective; use RenderNode's real inverse. */
internal class AlbumShelfHitTester {
    private val node = RenderNode("MelodyAlbumShelfHitTest")
    private val matrix = Matrix()
    private val inverse = Matrix()
    private val point = FloatArray(2)

    fun contains(transform: AlbumShelfTransform, width: Int, height: Int,
                 x: Float, y: Float, cornerRadius: Float): Boolean {
        node.setPosition(0, 0, width, height)
        node.pivotX = width * 0.5f
        node.pivotY = transform.pivotY
        node.scaleX = transform.scaleX
        node.scaleY = transform.scaleY
        node.rotationY = transform.rotationY
        node.translationX = transform.translationX
        node.translationY = transform.translationY
        node.cameraDistance = transform.cameraDistance
        node.getMatrix(matrix)
        if (!matrix.invert(inverse)) return false
        point[0] = x
        point[1] = y
        inverse.mapPoints(point)
        val px = point[0]
        val py = point[1]
        if (!px.isFinite() || !py.isFinite() || px < 0f || py < 0f || px > width || py > width) return false
        val radius = cornerRadius.coerceAtMost(width * 0.5f)
        val dx = px - px.coerceIn(radius, width - radius)
        val dy = py - py.coerceIn(radius, width - radius)
        return dx * dx + dy * dy <= radius * radius
    }
}
