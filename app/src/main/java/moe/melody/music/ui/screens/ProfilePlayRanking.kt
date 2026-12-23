package moe.melody.music.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.ListeningPeriod
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.ListeningTrack
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class RankingMetric(val title: String) { PLAYS("次数"), DURATION("时长") }

@Composable
internal fun ProfilePlayRankingCard(period: ListeningPeriod, active: Boolean) {
    var expanded by remember(period.start, period.end) { mutableStateOf(false) }
    var metric by rememberSaveable { mutableStateOf(RankingMetric.PLAYS) }
    val tracks = remember(period.topTracks, metric) {
        val order = when (metric) {
            RankingMetric.PLAYS -> compareByDescending<ListeningTrack> { it.plays }.thenByDescending { it.durationMs }
            RankingMetric.DURATION -> compareByDescending<ListeningTrack> { it.durationMs }.thenByDescending { it.plays }
        }
        period.topTracks.sortedWith(order.thenBy { it.song.source }.thenBy { it.song.id }).take(10)
    }
    val songs = remember(tracks) { tracks.map { it.song } }
    ProfileCard(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("歌曲排行", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            val next = if (metric == RankingMetric.PLAYS) RankingMetric.DURATION else RankingMetric.PLAYS
            ProfileInlineToggle(metric.title, "切换到按${next.title}排行",
                "当前按${metric.title}排行，点击切换到按${next.title}排行") { metric = next }
        }
        if (tracks.isEmpty()) ProfileEmptyStats()
        tracks.take(if (expanded) 10 else 5).forEachIndexed { index, track ->
            if (index > 0) ProfileRankingDivider()
            ProfileSongRankingRow(index + 1, track, active, durationMetric = metric == RankingMetric.DURATION,
                showIndication = false, onClick = { PlaybackController.playSongs(songs, index) })
        }
        if (tracks.size > 5) {
            val interaction = remember { MutableInteractionSource() }
            Row(Modifier.fillMaxWidth().height(44.dp).clickable(interactionSource = interaction, indication = null,
                role = Role.Button, onClick = { expanded = !expanded }).semantics {
                    stateDescription = if (expanded) "已展开" else "已折叠"
                }, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (expanded) "收起排行" else "查看更多排行 · 前 ${tracks.size} 首", fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.primary)
                Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(), null,
                    Modifier.size(14.dp).rotate(if (expanded) 270f else 90f), tint = MiuixTheme.colorScheme.primary)
            }
        }
    }
}
