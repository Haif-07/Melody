package moe.melody.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import moe.melody.music.music.CoverSize
import moe.melody.music.music.FollowedArtist
import moe.melody.music.music.FollowedArtistAvatarCache
import moe.melody.music.music.ListeningArtist
import moe.melody.music.music.ListeningStats
import moe.melody.music.music.ListeningTrack
import moe.melody.music.music.NetCover
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.SectionCardHorizontalPadding
import moe.melody.music.ui.components.SectionHeadingBottomPadding
import moe.melody.music.ui.components.SectionHeadingTopPadding
import moe.melody.music.ui.components.SectionTitleHorizontalPadding
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ProfileSectionHeading(title: String, detail: String = "") {
    Row(Modifier.fillMaxWidth().padding(horizontal = SectionTitleHorizontalPadding)
        .padding(top = SectionHeadingTopPadding, bottom = SectionHeadingBottomPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, modifier = Modifier.weight(1f).alignByBaseline(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (detail.isNotBlank()) Text(detail, modifier = Modifier.alignByBaseline(), fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProfileCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier = modifier.fillMaxWidth().padding(horizontal = SectionCardHorizontalPadding)
        .cardGlass(RoundedCornerShape(24.dp)), cornerRadius = 24.dp,
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 16.dp), colors = cardGlassColors()) {
        Column(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
internal fun ProfileOverviewCard(stats: ListeningStats, modifier: Modifier = Modifier) {
    ProfileCard(modifier) {
        Text("累计听歌时长", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        ProfileDuration(stats.totalDurationMs, Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
        ProfileHairline()
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ProfileMetric("${stats.totalPlays}", "播放次数", Modifier.weight(1f))
            ProfileMetric("${stats.uniqueSongs}", "听过歌曲", Modifier.weight(1f))
            ProfileMetric("${stats.listeningDays}", "听歌天数", Modifier.weight(1f))
        }
    }
}

@Composable
internal fun ProfileWeekCard(stats: ListeningStats, modifier: Modifier = Modifier) {
    ProfileCard(modifier) {
        val today = stats.days.lastOrNull()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("本周累计", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Text(listeningDuration(stats.days.sumOf { it.durationMs }), fontSize = 20.sp, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("今天", fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Text(listeningDuration(today?.durationMs ?: 0L), fontSize = 13.sp, color = MiuixTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(24.dp))
        val maximum = stats.days.maxOfOrNull { it.durationMs }?.coerceAtLeast(1L) ?: 1L
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            stats.days.forEach { day ->
                Column(Modifier.weight(1f).semantics {
                    contentDescription = "${day.date}，听歌 ${listeningDuration(day.durationMs)}，${day.plays} 次播放"
                }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.width(16.dp).height(84.dp).clip(RoundedCornerShape(8.dp))
                            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.04f)))
                        if (day.durationMs > 0L) Box(Modifier.width(16.dp)
                            .height((84.dp * (day.durationMs.toFloat() / maximum)).coerceAtLeast(4.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(
                                MiuixTheme.colorScheme.primary.copy(alpha = if (day == today) 1f else 0.72f),
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.36f),
                            ))))
                    }
                    Text(day.date.format(DateTimeFormatter.ofPattern("M/d")), fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
internal fun ProfileCollectionCard(favorites: Int, albums: Int, artists: Int,
    onOpenFavorites: () -> Unit, onOpenAlbums: () -> Unit, modifier: Modifier = Modifier) {
    ProfileCard(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileMetric("$favorites", "最爱歌曲", Modifier.weight(1f).clickable(onClick = onOpenFavorites))
            ProfileMetric("$albums", "收藏专辑", Modifier.weight(1f).clickable(onClick = onOpenAlbums))
            ProfileMetric("$artists", "关注艺人", Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileMetric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProfileSongRankingRow(rank: Int, track: ListeningTrack, active: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ProfileRank(rank)
        NetCover(StreamApi.coverUrl(track.song, CoverSize.SMALL.request).ifBlank { null },
            modifier = Modifier.size(44.dp), corner = 8.dp, maxSize = CoverSize.SMALL.decode,
            contentDescription = "${track.song.name}封面", active = active)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(track.song.name, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium)
            Text(track.song.artistText, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("${track.plays} 次", modifier = Modifier.width(56.dp), textAlign = TextAlign.End,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ProfileArtistRankingRow(rank: Int, artist: ListeningArtist, followed: FollowedArtist?, song: Song?, active: Boolean) {
    val context = LocalContext.current
    var avatar by remember(artist.name, followed, song?.source, song?.id) {
        mutableStateOf(followed?.let { FollowedArtistAvatarCache.path(context, it) ?: it.avatar }.orEmpty())
    }
    LaunchedEffect(artist.name, followed, song?.source, song?.id, active) {
        if (!active || avatar.isNotBlank()) return@LaunchedEffect
        val entry = song?.let(StreamApi::entrySong)
        val index = entry?.artists?.indexOf(artist.name) ?: -1
        val id = followed?.id?.ifBlank { null } ?: entry?.artistIds?.getOrNull(index).orEmpty()
        val pluginId = followed?.pluginId?.ifBlank { null } ?: song?.let(StreamApi::entryPluginId).orEmpty()
        avatar = try { StreamApi.artistAvatar(artist.name, id, pluginId) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { "" }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ProfileRank(rank)
        Box(Modifier.size(44.dp).clip(CircleShape).background(MiuixTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center) {
            if (avatar.isBlank()) Text(artist.name.take(1), fontSize = 18.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary)
            else NetCover(avatar, modifier = Modifier.size(44.dp), corner = 100.dp,
                maxSize = CoverSize.SMALL.decode, contentDescription = "${artist.name}头像", active = active, placeholder = false)
        }
        Text(artist.name, modifier = Modifier.weight(1f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listeningDuration(artist.durationMs), fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun ProfileRank(rank: Int) {
    Text(rank.toString().padStart(2, '0'), modifier = Modifier.width(24.dp), fontSize = 13.sp,
        fontWeight = if (rank <= 3) FontWeight.Medium else FontWeight.Normal,
        color = if (rank <= 3) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
internal fun ProfileRankingDivider() {
    ProfileHairline(Modifier.padding(start = 92.dp))
}

@Composable
private fun ProfileHairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(0.5.dp).background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.07f)))
}

@Composable
private fun ProfileDuration(durationMs: Long, modifier: Modifier = Modifier) {
    val minutes = durationMs.coerceAtLeast(0L) / 60_000L
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (minutes >= 60L) {
            Text("${minutes / 60L}", Modifier.alignByBaseline(), fontSize = 32.sp,
                fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.primary)
            Text("小时", Modifier.alignByBaseline(), fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
        Text(if (minutes == 0L && durationMs > 0L) "不足 1" else "${minutes % 60L}",
            Modifier.alignByBaseline(), fontSize = 32.sp, fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.primary)
        Text("分钟", Modifier.alignByBaseline(), fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
internal fun ProfileEmptyStats() {
    Text("播放喜欢的音乐后，这里会记录你的听歌足迹", fontSize = 13.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(vertical = 8.dp))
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
