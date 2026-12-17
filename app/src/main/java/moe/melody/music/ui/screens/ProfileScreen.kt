package moe.melody.music.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import moe.melody.music.R
import moe.melody.music.music.ListeningStatsStore
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.Song
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun ProfileScreen(
    topInset: Dp,
    bottomInset: Dp,
    contentStartInset: Dp,
    contentEndInset: Dp,
    scrollBehavior: ScrollBehavior,
    active: Boolean,
    onOpenRecent: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenAlbums: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
) {
    val stats by ListeningStatsStore.stats.collectAsState()
    val favorites by MusicLibrary.favorites.collectAsState()
    val albums by MusicLibrary.savedAlbums.collectAsState()
    val artists by MusicLibrary.followedArtists.collectAsState()
    LaunchedEffect(active) { if (active) ListeningStatsStore.refresh() }
    LazyColumn(
        modifier = Modifier.fillMaxSize()
            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(start = 16.dp + contentStartInset, end = 16.dp + contentEndInset,
            top = topInset + 12.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "profile", contentType = "card") {
            ProfileCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null,
                        Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(androidx.compose.ui.graphics.Color.Black))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("我的音乐时光", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("让喜欢的旋律，留下足迹", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("累计听歌", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Text(listeningDuration(stats.totalDurationMs), fontSize = 36.sp, fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileMetric("${stats.totalPlays}", "播放次数", Modifier.weight(1f))
                    ProfileMetric("${stats.uniqueSongs}", "听过歌曲", Modifier.weight(1f))
                    ProfileMetric("${stats.listeningDays}", "听歌天数", Modifier.weight(1f))
                }
            }
        }
        item(key = "week", contentType = "card") {
            ProfileCard {
                ProfileHeading("最近七天", listeningDuration(stats.days.sumOf { it.durationMs }))
                val today = stats.days.lastOrNull()
                Text("今天听了 ${listeningDuration(today?.durationMs ?: 0L)} · ${today?.plays ?: 0L} 次播放",
                    fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 20.dp))
                val maximum = stats.days.maxOfOrNull { it.durationMs }?.coerceAtLeast(1L) ?: 1L
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    stats.days.forEach { day ->
                        Column(Modifier.weight(1f).semantics {
                            contentDescription = "${day.date}，听歌 ${listeningDuration(day.durationMs)}，${day.plays} 次播放"
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.BottomCenter) {
                                Box(Modifier.fillMaxWidth(0.64f)
                                    .height((84.dp * (day.durationMs.toFloat() / maximum)).coerceAtLeast(4.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MiuixTheme.colorScheme.primary.copy(alpha = if (day.durationMs > 0L) 0.85f else 0.12f)))
                            }
                            Text(day.date.format(DateTimeFormatter.ofPattern("M/d")), fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
        }
        item(key = "collection", contentType = "card") {
            ProfileCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileMetric("${favorites.size}", "最爱歌曲", Modifier.weight(1f).clickable(onClick = onOpenFavorites))
                    ProfileMetric("${albums.size}", "收藏专辑", Modifier.weight(1f).clickable(onClick = onOpenAlbums))
                    ProfileMetric("${artists.size}", "关注艺人", Modifier.weight(1f))
                }
            }
        }
        item(key = "top-artists", contentType = "card") {
            ProfileCard {
                ProfileHeading("常听艺人", "按听歌时长")
                if (stats.topArtists.isEmpty()) ProfileEmptyStats()
                else stats.topArtists.forEachIndexed { index, artist ->
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("0${index + 1}", color = MiuixTheme.colorScheme.primary, fontSize = 13.sp)
                        Text(artist.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listeningDuration(artist.durationMs), fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
        }
        item(key = "top-heading", contentType = "heading") {
            ProfileHeading("常听歌曲", "点击播放")
        }
        if (stats.topTracks.isEmpty()) item(key = "top-empty", contentType = "card") {
            ProfileCard { ProfileEmptyStats() }
        }
        itemsIndexed(stats.topTracks, key = { _, track -> "${track.song.source}\u0000${track.song.id}" }, contentType = { _, _ -> "track" }) { index, track ->
            ProfileCard(modifier = Modifier.clickable { onPlay(stats.topTracks.map { it.song }, index) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("0${index + 1}", color = MiuixTheme.colorScheme.primary, fontSize = 16.sp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(track.song.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text(track.song.artistText, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${track.plays} 次", fontSize = 13.sp)
                        Text(listeningDuration(track.durationMs), fontSize = 11.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    }
                }
            }
        }
        item(key = "history", contentType = "card") {
            ProfileCard(modifier = Modifier.clickable(onClick = onOpenRecent)) {
                ProfileHeading("播放历史", "查看全部 ›")
            }
        }
        item(key = "explanation", contentType = "text") {
            Text("统计从本次更新开始记录，仅累计实际播放时间；暂停与缓冲不计入时长，播放满 5 秒计为一次。数据保存在本机。",
                fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

@Composable
private fun ProfileCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier = modifier.fillMaxWidth().cardGlass(RoundedCornerShape(24.dp)), cornerRadius = 24.dp,
        insideMargin = PaddingValues(20.dp), colors = cardGlassColors()) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ProfileHeading(title: String, detail: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(detail, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun ProfileEmptyStats() {
    Text("播放喜欢的音乐后，这里会记录你的听歌足迹", fontSize = 13.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(vertical = 16.dp))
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
