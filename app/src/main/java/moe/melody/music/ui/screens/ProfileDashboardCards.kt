package moe.melody.music.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import moe.melody.music.music.CoverSize
import moe.melody.music.music.ListeningPeriod
import moe.melody.music.music.ListeningTotals
import moe.melody.music.music.ListeningStats
import moe.melody.music.music.NetCover
import moe.melody.music.music.StreamApi
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.cardGlass

internal fun listeningStreak(stats: ListeningStats, today: LocalDate): Int {
    val dates = stats.allDays.filter { it.durationMs > 0 }.mapTo(hashSetOf()) { it.date }
    var date = if (today in dates) today else today.minusDays(1)
    var count = 0
    while (date in dates) { count++; date = date.minusDays(1) }
    return count
}

@Composable
internal fun ProfileBarsCard(title: String, values: List<Long>, start: LocalDate, today: LocalDate,
    range: ListeningChartRange, detail: String = "") {
    ProfileCard {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            var promptVisible by remember { mutableStateOf(false) }
            var headerHeight by remember { mutableIntStateOf(0) }
            val headerSpace = with(LocalDensity.current) { headerHeight.toDp() }
            val headerAlpha by animateFloatAsState(if (promptVisible) 0f else 1f, animationSpec = tween(180))
            key(range, start) {
                ListeningStatisticsChart(range, start, today, values, Locale.CHINA, maxWidth, headerSpace,
                    cardTopPadding = 18.dp, cardHorizontalPadding = 18.dp,
                    onPromptVisible = { promptVisible = it }, formatAxis = ::compactListeningDuration,
                    formatValue = ::listeningDuration, promptLabel = { "$it · 听歌时长" })
            }
            Box(Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }.graphicsLayer { alpha = headerAlpha }
                .then(if (promptVisible) Modifier.clearAndSetSemantics {} else Modifier)) {
                ProfileCardHeading(title, detail)
            }
        }
    }
}

@Composable
internal fun ProfilePeriodNavigator(title: String, canNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit,
    trailing: @Composable (() -> Unit)? = null, canPrevious: Boolean = true, centerTitle: Boolean = false,
    horizontalPadding: Dp = 16.dp) {
    Row(Modifier.fillMaxWidth().padding(horizontal = horizontalPadding), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = canPrevious, backgroundColor = Color.Transparent, minWidth = 36.dp, minHeight = 40.dp) {
                Icon(MiuixIcons.Symbol.ChevronBackward.toImageVector(), "上一期", Modifier.size(20.dp))
            }
            Text(title, Modifier.weight(1f, fill = centerTitle), fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            IconButton(onClick = onNext, enabled = canNext, backgroundColor = Color.Transparent,
                minWidth = 36.dp, minHeight = 40.dp) {
                Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(), "下一期", Modifier.size(20.dp),
                    tint = if (canNext) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSecondaryVariant)
            }
        }
        trailing?.invoke()
    }
}

@Composable
internal fun ProfileCalendar(month: YearMonth, period: ListeningPeriod, today: LocalDate,
    active: Boolean, onPrevious: () -> Unit, onNext: () -> Unit, onDay: (LocalDate) -> Unit) {
    val days = remember(period.days) { period.days.associateBy { it.date } }
    val leading = month.atDay(1).dayOfWeek.value % 7
    val count = ((leading + month.lengthOfMonth() + 6) / 7) * 7
    ProfileCard {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val weeks = count / 7
            val gap = 6.dp
            val coverSize = minOf((maxWidth - gap * 6) / 7,
                (maxWidth - 40.dp - 8.dp - 20.dp - 8.dp - gap * (weeks - 1)) / weeks).coerceAtLeast(1.dp)
            val coverHeight = coverSize * 1.08f
            Column(Modifier.fillMaxWidth().height(maxWidth + (coverHeight - coverSize) * weeks)) {
                ProfilePeriodNavigator("${month.year}年${month.monthValue}月", month < YearMonth.from(today),
                    onPrevious, onNext, centerTitle = true, horizontalPadding = 0.dp)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    "日一二三四五六".forEach { day ->
                        Box(Modifier.weight(1f).height(20.dp), contentAlignment = Alignment.Center) {
                            Text(day.toString(), fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    repeat(weeks) { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            repeat(7) { weekday ->
                                val number = week * 7 + weekday - leading + 1
                                Box(Modifier.weight(1f).height(coverHeight), contentAlignment = Alignment.Center) {
                                    if (number in 1..month.lengthOfMonth()) {
                                        val date = month.atDay(number)
                                        val duration = days[date]?.durationMs ?: 0L
                                        val song = period.covers[date]
                                        val cover = song?.let { StreamApi.coverUrl(it, CoverSize.SMALL.request) }?.ifBlank { null }
                                        val image = cover != null
                                        Box(Modifier.size(coverSize, coverHeight).clip(RoundedCornerShape(10.dp))
                                            .background(MiuixTheme.colorScheme.secondaryContainer)
                                            .clickable(enabled = date <= today) { onDay(date) }
                                            .semantics { contentDescription = "$date，${listeningDuration(duration)}" }) {
                                            if (image) {
                                                NetCover(cover, Modifier.fillMaxSize(), corner = 0.dp,
                                                    maxSize = CoverSize.SMALL.decode, active = active)
                                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.48f)))))
                                            }
                                            Text("$number", Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                                                fontSize = 11.sp, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
                                                color = if (image) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileMonthSummary(period: ListeningPeriod) {
    val scheme = MiuixTheme.colorScheme
    val minutes = period.durationMs.coerceAtLeast(0L) / 60_000L
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).cardGlass(RoundedCornerShape(24.dp)),
        cornerRadius = 24.dp, insideMargin = PaddingValues(horizontal = 20.dp, vertical = 18.dp), colors = cardGlassColors()) {
        Column(Modifier.fillMaxWidth()) {
            Text("听歌时长", fontSize = 14.sp, lineHeight = 20.sp,
                color = scheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (minutes >= 60L) ProfileMonthDurationPart("${minutes / 60L}", "小时")
                ProfileMonthDurationPart(if (period.durationMs in 1L..59_999L) "<1" else "${minutes % 60L}", "分钟")
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(scheme.onSurface.copy(alpha = 0.06f)))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ProfileMonthMetric("${period.listeningDays}", "听歌天数", Modifier.weight(1f))
                ProfileMonthMetric("${period.songs}", if (period.completeDetails) "听过歌曲" else "已记录歌曲", Modifier.weight(1f))
                ProfileMonthMetric("${period.plays}", "播放次数", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProfileMonthDurationPart(value: String, unit: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(value, Modifier.alignByBaseline(), fontSize = 30.sp, lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurface)
        Text(unit, Modifier.alignByBaseline(), fontSize = 14.sp, lineHeight = 20.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun ProfileMonthMetric(value: String, label: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, Modifier.fillMaxWidth(), autoSize = TextAutoSize.StepBased(18.sp, 24.sp, 1.sp),
            fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        Text(label, fontSize = 12.sp, lineHeight = 20.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProfilePeriodMetrics(period: ListeningPeriod, previous: ListeningTotals?, streak: Int) {
    fun difference(current: Long, before: Long?): String = when {
        before == null || before == 0L -> "暂无上期对比"
        current == before -> "与上期持平"
        else -> String.format(Locale.CHINA, "比上期 %+.0f%%", (current - before) * 100.0 / before)
    }
    val metrics = listOf(
        Triple(compactListeningDuration(period.durationMs), "听歌时长", difference(period.durationMs, previous?.durationMs)),
        Triple("${period.plays}", "播放次数", difference(period.plays, previous?.plays)),
        Triple("${period.songs}", "${if (period.completeDetails) "歌曲" else "已记录歌曲"}", "${period.artistCount} 位艺人"),
        Triple("${period.listeningDays}", "天数", "连续 $streak 天"),
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        metrics.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { metric ->
                    Card(Modifier.weight(1f).cardGlass(RoundedCornerShape(22.dp)), cornerRadius = 22.dp,
                        insideMargin = PaddingValues(16.dp), colors = cardGlassColors()) {
                        ProfileMetric(metric.first, metric.second, detail = metric.third)
                    }
                }
            }
        }
    }
}
