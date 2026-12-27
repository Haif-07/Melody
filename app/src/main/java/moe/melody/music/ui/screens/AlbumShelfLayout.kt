package moe.melody.music.ui.screens

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal val ClassipodLandscapeCoverLift = 16.dp
internal const val ClassipodExpandedOffsetFraction = -0.27f

internal fun classipodLandscapeCoverSize(width: Dp, height: Dp): Dp =
    minOf(width * 0.3125f, height * (2f / 3f))

internal fun albumShelfCoverTop(coverSize: Dp, height: Dp): Dp =
    (height - coverSize) / 2f - ClassipodLandscapeCoverLift

internal fun albumShelfTrackMoreSize(width: Dp, height: Dp): DpSize {
    val coverTop = albumShelfCoverTop(classipodLandscapeCoverSize(width, height), height)
    return DpSize(minOf(width, height), height - coverTop.coerceAtLeast(0.dp))
}
