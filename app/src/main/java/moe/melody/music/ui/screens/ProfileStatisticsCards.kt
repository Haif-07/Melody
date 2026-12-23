package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.CoverSize
import moe.melody.music.music.ListeningTrack
import moe.melody.music.music.NetCover
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)
        .cardGlass(RoundedCornerShape(24.dp)), cornerRadius = 24.dp,
        insideMargin = PaddingValues(18.dp), colors = cardGlassColors(), onClick = onClick) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
internal fun ProfileCardHeading(title: String, detail: String = "") {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (detail.isNotBlank()) Text(detail, fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary, maxLines = 2)
    }
}

@Composable
internal fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier, detail: String = "") {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(value, Modifier.fillMaxWidth(), autoSize = TextAutoSize.StepBased(14.sp, 28.sp, 1.sp),
            fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text(label, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        if (detail.isNotBlank()) Text(detail, fontSize = 12.sp, maxLines = 2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProfileSongRankingRow(rank: Int, track: ListeningTrack, active: Boolean, onClick: (() -> Unit)? = null,
    durationMetric: Boolean? = null, showIndication: Boolean = true) {
    Row(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = if (showIndication) LocalIndication.current else null, onClick = onClick) else Modifier)
        .padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(rank.toString().padStart(2, '0'), Modifier.width(22.dp), fontSize = 13.sp,
            color = if (rank <= 3) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary)
        NetCover(StreamApi.coverUrl(track.song, CoverSize.SMALL.request).ifBlank { null },
            modifier = Modifier.size(44.dp), corner = 8.dp, maxSize = CoverSize.SMALL.decode,
            contentDescription = "${track.song.name}封面", active = active)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(track.song.name, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium)
            Text(track.song.artistText, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (durationMetric != true) Text("${track.plays} 次", fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            if (durationMetric != false) Text(compactListeningDuration(track.durationMs), fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

@Composable
internal fun ProfileRankingDivider() {
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(start = 78.dp).height(0.5.dp)
        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.07f)))
}

@Composable
internal fun ProfileEmptyStats() {
    Text("播放喜欢的音乐后，这里会记录你的听歌足迹", fontSize = 13.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(vertical = 12.dp))
}

internal fun compactListeningDuration(durationMs: Long): String {
    val minutes = durationMs.coerceAtLeast(0L) / 60_000L
    return when {
        durationMs > 0L && minutes == 0L -> "不足1分"
        minutes < 60 -> "${minutes}分钟"
        else -> String.format(java.util.Locale.CHINA, "%.1f小时", minutes / 60.0)
    }
}

internal fun listeningDuration(durationMs: Long): String {
    val minutes = durationMs.coerceAtLeast(0L) / 60_000L
    return when {
        durationMs <= 0L -> "0 分钟"
        minutes == 0L -> "不足 1 分钟"
        minutes < 60L -> "$minutes 分钟"
        else -> "${minutes / 60L} 小时 ${minutes % 60L} 分钟"
    }
}
