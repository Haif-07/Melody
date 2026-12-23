package moe.melody.music.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import moe.melody.music.music.CoverSize
import moe.melody.music.music.ListeningEvent
import moe.melody.music.music.ListeningDayActivity
import moe.melody.music.music.ListeningTrack
import moe.melody.music.music.ListeningStatsStore
import moe.melody.music.music.ListeningTrajectoryGroup
import moe.melody.music.music.NetCover
import moe.melody.music.music.StreamApi
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class TimelineMarker(val event: ListeningEvent, val seconds: Float, val count: Int,
    val startMs: Long, val endMs: Long)

private fun eventSeconds(time: Long, zone: ZoneId): Float =
    Instant.ofEpochMilli(time).atZone(zone).toLocalTime().let { it.toSecondOfDay() + it.nano / 1_000_000_000f }

private fun timelineMarkers(groups: List<ListeningTrajectoryGroup>, start: Float, window: Float,
    width: Float, zone: ZoneId): List<TimelineMarker> {
    val points = groups.flatMap { group ->
        group.preview.mapIndexed { index, event ->
            TimelineMarker(event, eventSeconds(event.startedAtMs, zone),
                if (index == 0) group.count - group.preview.size + 1 else 1, group.startMs, group.endMs)
        }
    }.filter { it.seconds in start..(start + window) }.sortedBy { it.seconds }
    return buildList {
        points.forEach { marker ->
            val previous = lastOrNull()
            if (previous != null && (marker.seconds - previous.seconds) / window * width < 48f) {
                this[lastIndex] = previous.copy(count = previous.count + marker.count,
                    startMs = minOf(previous.startMs, marker.startMs), endMs = maxOf(previous.endMs, marker.endMs))
            } else add(marker)
        }
    }
}

private fun timelineTime(seconds: Int, withSeconds: Boolean = false): String {
    if (seconds >= 86_400) return "24:00"
    val time = LocalTime.ofSecondOfDay(seconds.coerceAtLeast(0).toLong())
    return time.format(DateTimeFormatter.ofPattern(if (withSeconds) "HH:mm:ss" else "HH:mm"))
}

@Composable
internal fun ProfileDayRecap(activity: ListeningDayActivity, active: Boolean) {
    val date = activity.day.date
    val peakHour = activity.peakHour
    val viewport = remember(date) { TimelineViewport() }
    var selected by remember(date) { mutableStateOf<ListeningEvent?>(null) }
    var groups by remember(date) { mutableStateOf<List<ListeningTrajectoryGroup>>(emptyList()) }
    var loadedWindow by remember(date) { mutableStateOf<Pair<Int, Int>?>(null) }
    var failed by remember(date) { mutableStateOf(false) }
    var reload by remember(date) { mutableIntStateOf(0) }
    val zone = ZoneId.systemDefault()
    val density = LocalDensity.current
    val timeFormat = remember { DateTimeFormatter.ofPattern("HH:mm:ss") }
    val line = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.13f)
    val accent = MiuixTheme.colorScheme.primary
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    val text = rememberTextMeasurer()
    val axisStyle = TextStyle(fontSize = 12.sp, color = muted)
    Column(Modifier.fillMaxWidth()) {
        // Peak, hourly volume and event markers share one visual story and one viewport.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f).clickable(enabled = active && peakHour != null) {
                selected = null
                peakHour?.let(viewport::focusHour)
            }.semantics { contentDescription = "查看听歌高峰时段的轨迹" },
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("听得最多的时段", fontSize = 12.sp, color = muted)
                Text(peakHour?.let { timelineTime(it * 3600) } ?: "—", fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold, color = if (peakHour == null) muted else accent)
                Text(peakHour?.let { "至 ${timelineTime((it + 1) * 3600)} · ${compactListeningDuration(activity.hours[it])}" }
                    ?: "还没有时段记录", fontSize = 12.sp, color = muted)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End) {
                Text("听歌时长", fontSize = 12.sp, color = muted)
                Text(listeningDuration(activity.day.durationMs), fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                Text("${activity.day.plays} 次播放", fontSize = 12.sp, color = muted)
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("一天的节奏", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${timelineTime(viewport.startSeconds.toInt())} — ${timelineTime((viewport.startSeconds + viewport.windowSeconds).toInt())}",
                    fontSize = 12.sp, color = muted)
            }
            val showAllDay = viewport.zoom > 1f
            val action = if (showAllDay) "全天" else "高峰"
            ProfileInlineToggle(action, "查看${action}轨迹", "查看${action}轨迹",
                enabled = active && (showAllDay || peakHour != null)) {
                selected = null
                if (showAllDay) viewport.focus(0f, 86_400f)
                else peakHour?.let(viewport::focusHour)
            }
        }
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = maxWidth.value
            val plotWidth = (width - 44f).coerceAtLeast(1f)
            val start = viewport.startSeconds
            val window = viewport.windowSeconds
            val request = floor(start).toInt() to ceil(start + window).toInt().coerceAtMost(86_400)
            val buckets = (plotWidth / 44f).toInt().coerceIn(1, 8)
            LaunchedEffect(activity, active, request, buckets, reload) {
                if (!active) return@LaunchedEffect
                failed = false
                try {
                    if (loadedWindow != null) delay(80)
                    groups = ListeningStatsStore.readDayTrajectory(date, buckets, request.first, request.second)
                    loadedWindow = request
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { if (currentCoroutineContext().isActive) failed = true }
            }
            val markers = remember(groups, start, window, plotWidth, zone) {
                timelineMarkers(groups, start, window, plotWidth, zone)
            }
            fun x(marker: TimelineMarker) = 22f + (marker.seconds - start) / window * plotWidth
            fun choose(marker: TimelineMarker) {
                if (marker.count > 1) {
                    val from = eventSeconds(marker.startMs, zone)
                    val endDate = Instant.ofEpochMilli(marker.endMs).atZone(zone)
                    val until = if (endDate.toLocalDate() > date) 86_400f else eventSeconds(marker.endMs, zone)
                    viewport.focus(from, until)
                    selected = null
                } else selected = if (selected?.id == marker.event.id) null else marker.event
            }
            val onTap by rememberUpdatedState<(Offset) -> Unit> { point ->
                val tap = with(density) { point.x.toDp().value }
                if (point.y <= with(density) { 112.dp.toPx() }) {
                    markers.minByOrNull { abs(x(it) - tap) }?.takeIf { abs(x(it) - tap) <= 26f }?.let(::choose)
                }
            }
            Box(Modifier.fillMaxWidth().height(156.dp).clipToBounds()
                .timelineGestures(viewport, active) { onTap(it) }.semantics {
                    contentDescription = "可缩放的听歌时间轴，双指缩放，放大后左右拖动"
                    stateDescription = "${timelineTime(start.toInt())}至${timelineTime((start + window).toInt())}"
                    customActions = listOf(
                        CustomAccessibilityAction("放大") { viewport.transform(0.5f, 0f, 2f); true },
                        CustomAccessibilityAction("缩小") { viewport.transform(0.5f, 0f, 0.5f); true },
                        CustomAccessibilityAction("向前查看") { viewport.transform(0.5f, 0.5f, 1f); true },
                        CustomAccessibilityAction("向后查看") { viewport.transform(0.5f, -0.5f, 1f); true },
                    )
                }) {
                Canvas(Modifier.fillMaxSize()) {
                    val axis = 104.dp.toPx()
                    val left = 22.dp.toPx()
                    val right = size.width - left
                    val plot = right - left
                    drawLine(line, Offset(left, axis), Offset(right, axis), strokeWidth = 2.dp.toPx())
                    // Bars and covers share the same time axis; height is actual listening duration.
                    val maxDuration = activity.hours.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                    for (hour in activity.hours.indices) {
                        val duration = activity.hours[hour]
                        if (duration <= 0L) continue
                        val from = ((hour * 3600f - start) / window).coerceIn(0f, 1f)
                        val until = (((hour + 1) * 3600f - start) / window).coerceIn(0f, 1f)
                        if (until <= from) continue
                        val slot = plot * (until - from)
                        val gap = minOf(3.dp.toPx(), slot * 0.2f)
                        val barHeight = (duration.toFloat() / maxDuration * 32.dp.toPx())
                            .coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            if (hour == peakHour) accent else line,
                            topLeft = Offset(left + plot * from + gap / 2f, axis - barHeight),
                            size = Size(slot - gap, barHeight),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                    }
                    val step = listOf(5, 10, 15, 30, 60, 120, 300, 600, 900, 1800, 3600, 7200, 21600)
                        .first { window / it <= 6f }
                    var tick = ceil(start / step).toInt() * step
                    while (tick <= start + window && tick <= 86_400) {
                        val position = left + (tick - start) / window * plot
                        drawLine(line, Offset(position, axis + 5.dp.toPx()), Offset(position, axis + 10.dp.toPx()), 1.dp.toPx())
                        val label = text.measure(timelineTime(tick, step < 60), axisStyle)
                        drawText(label, topLeft = Offset((position - label.size.width / 2f)
                            .coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f)), 124.dp.toPx()))
                        tick += step
                    }
                    markers.forEach { marker ->
                        val position = x(marker).dp.toPx()
                        drawLine(line, Offset(position, 76.dp.toPx()), Offset(position, axis), 1.dp.toPx())
                        drawCircle(if (selected?.id == marker.event.id) accent else accent.copy(alpha = 0.6f),
                            3.dp.toPx(), Offset(position, axis))
                    }
                }
                markers.forEach { marker ->
                    val event = marker.event
                    NetCover(StreamApi.coverUrl(event.song, CoverSize.SMALL.request).ifBlank { null },
                        Modifier.offset((x(marker) - 22f).dp, 10.dp).size(44.dp).semantics {
                            contentDescription = "${Instant.ofEpochMilli(event.startedAtMs).atZone(zone).format(timeFormat)}，${event.song.name}"
                            onClick(if (marker.count > 1) "放大查看${marker.count}次听歌" else "查看歌曲") { choose(marker); true }
                        }, corner = 8.dp, maxSize = CoverSize.SMALL.decode, active = active)
                    if (marker.count == 1) Text(event.song.name,
                        Modifier.offset((x(marker) - 22f).dp, 58.dp).width(44.dp), fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, color = muted)
                    if (marker.count > 1) Text("${marker.count}", Modifier.offset((x(marker) + 8f).dp, 2.dp)
                        .background(MiuixTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp), fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onPrimaryContainer)
                }
                if (loadedWindow == request && groups.isEmpty() && !failed) {
                    Text(if (activity.day.plays == 0L) "当天还没有听歌记录" else "这个时段没有听歌记录",
                        Modifier.align(Alignment.TopCenter).padding(top = 20.dp), fontSize = 12.sp, color = muted)
                }
            }
        }
        if (failed) Text("轨迹加载失败，点击重试", Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = { reload++ }),
            fontSize = 12.sp, color = muted)
        selected?.let { event ->
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NetCover(StreamApi.coverUrl(event.song, CoverSize.SMALL.request).ifBlank { null },
                    Modifier.size(44.dp), corner = 8.dp, maxSize = CoverSize.SMALL.decode, active = active)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(event.song.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(event.song.artistText, fontSize = 12.sp, color = muted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(Instant.ofEpochMilli(event.startedAtMs).atZone(zone).format(timeFormat),
                    fontSize = 12.sp, color = accent)
            }
        }
    }
}

@Composable
internal fun ProfileDaySongRow(track: ListeningTrack, active: Boolean, onClick: () -> Unit) {
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Row(Modifier.fillMaxWidth().clickable(enabled = active, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NetCover(StreamApi.coverUrl(track.song, CoverSize.SMALL.request).ifBlank { null }, Modifier.size(48.dp),
            corner = 8.dp, maxSize = CoverSize.SMALL.decode, active = active)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(track.song.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.song.artistText, fontSize = 12.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(compactListeningDuration(track.durationMs), fontSize = 12.sp)
            Text("${track.plays} 次", fontSize = 12.sp, color = muted)
        }
    }
}
