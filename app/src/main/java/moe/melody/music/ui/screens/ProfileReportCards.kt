package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import moe.melody.music.music.ArtistArtworkColorCache
import moe.melody.music.music.ArtistArtworkRequest
import moe.melody.music.music.CoverSize
import moe.melody.music.music.CoverOverrideStore
import moe.melody.music.music.FollowedArtist
import moe.melody.music.music.ListeningArtist
import moe.melody.music.music.ListeningPeriod
import moe.melody.music.music.MusicFreeRuntime
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.musicArtworkSurface
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileTasteCard(period: ListeningPeriod, active: Boolean) {
    val followed by MusicLibrary.followedArtists.collectAsState()
    ProfileCard {
        ProfileCardHeading("口味", "常听艺人 · 音乐风格")
        Spacer(Modifier.height(14.dp))
        val total = period.artistDurationMs.coerceAtLeast(1L)
        if (period.topArtists.isEmpty()) ProfileEmptyStats()
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            period.topArtists.forEach { artist ->
                key(artist.name) {
                    ProfileArtistTasteChip(artist, period.artistSongs[artist.name], followed,
                        artist.durationMs * 100 / total, active)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        ProfileCardHeading("听歌风格", if (period.genreSongs > 0) "${period.genreSongs} 首歌有风格标签" else "")
        Spacer(Modifier.height(12.dp))
        if (period.genres.isEmpty()) {
            Text("歌曲暂未提供风格标签", fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                period.genres.forEach { genre ->
                    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.primary.copy(alpha = 0.08f))) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${genre.name} · ${genre.songs} 首", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(compactListeningDuration(genre.durationMs), fontSize = 11.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileArtistTasteChip(artist: ListeningArtist, song: Song?, followed: List<FollowedArtist>,
    percentage: Long, active: Boolean) {
    val fallback = MiuixTheme.colorScheme.secondaryContainer
    val saved = followed.firstOrNull { it.name.equals(artist.name, ignoreCase = true) }
    val index = song?.artists?.indexOf(artist.name) ?: -1
    val coverRevision = CoverOverrideStore.revision.intValue
    val request = remember(artist.name, saved, song, coverRevision) {
        ArtistArtworkRequest(
            name = artist.name,
            artistId = saved?.id?.ifBlank { null } ?: song?.artistIds?.getOrNull(index).orEmpty(),
            pluginId = saved?.pluginId?.ifBlank { null }
                ?: song?.let { MusicFreeRuntime.parseSource(it.source)?.second }.orEmpty(),
            avatar = saved?.avatar.orEmpty(),
            fallbackCover = song?.let { StreamApi.coverUrl(it, CoverSize.SMALL.request) }.orEmpty(),
        )
    }
    val dominant = key(request) {
        val color by produceState(ArtistArtworkColorCache.cached(request), request, active) {
            if (!active) return@produceState
            try {
                value = ArtistArtworkColorCache.load(request)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Keep the cached color during a failed refresh. */ }
        }
        color
    }
    val background = dominant?.let(::musicArtworkSurface) ?: fallback
    val foreground = if (background.luminance() <= 0.179f) Color.White else Color(0xFF1B1B1B)
    Card(cornerRadius = 20.dp, insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = CardDefaults.defaultColors(color = background, contentColor = foreground)) {
        Text("${artist.name} $percentage%", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = foreground)
    }
}

