package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.melody.music.music.ListeningStatsStore
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.ProfileModule
import moe.melody.music.ui.components.SectionCardHorizontalPadding
import moe.melody.music.ui.components.SectionSpacing
import moe.melody.music.ui.components.SectionTitleHorizontalPadding
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import androidx.compose.ui.unit.sp

@Composable
fun ProfileScreen(
    topInset: Dp,
    bottomInset: Dp,
    contentStartInset: Dp,
    contentEndInset: Dp,
    scrollBehavior: ScrollBehavior,
    active: Boolean,
    onOpenFavorites: () -> Unit,
    onOpenAlbums: () -> Unit,
) {
    val stats by ListeningStatsStore.stats.collectAsState()
    val settings by MusicLibrary.settings.collectAsState()
    val favorites by MusicLibrary.favorites.collectAsState()
    val albums by MusicLibrary.savedAlbums.collectAsState()
    val artists by MusicLibrary.followedArtists.collectAsState()
    var showCustomize by remember { mutableStateOf(false) }
    val modules = settings.profileModuleOrder.filterNot { it in settings.hiddenProfileModules }
    val rankedSongs = stats.topTracks.take(ListeningStatsStore.MAX_RANKED_SONGS)
    val rankedArtists = stats.topArtists.take(ListeningStatsStore.MAX_RANKED_ARTISTS)
    val artistSongs = remember(stats.topTracks) {
        buildMap { stats.topTracks.forEach { track -> track.song.artists.forEach { name -> putIfAbsent(name, track.song) } } }
    }
    LaunchedEffect(active) { if (active) ListeningStatsStore.refresh() }
    LazyColumn(
        modifier = Modifier.fillMaxSize()
            .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(start = contentStartInset, end = contentEndInset,
            top = topInset + 4.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (modules.isEmpty()) item(key = "empty", contentType = "card") {
            ProfileCard { Text("点击下方自定义，添加你想看的统计", fontSize = 14.sp) }
        }
        modules.forEach { module ->
            when (module) {
                ProfileModule.OVERVIEW -> item(key = module.key, contentType = "module") {
                    ProfileSectionHeading(module.title)
                    ProfileOverviewCard(stats, Modifier.padding(bottom = SectionSpacing))
                }
                ProfileModule.WEEK -> item(key = module.key, contentType = "module") {
                    ProfileSectionHeading(module.title)
                    ProfileWeekCard(stats, Modifier.padding(bottom = SectionSpacing))
                }
                ProfileModule.COLLECTION -> item(key = module.key, contentType = "module") {
                    ProfileSectionHeading(module.title)
                    ProfileCollectionCard(favorites.size, albums.size, artists.size, onOpenFavorites, onOpenAlbums,
                        Modifier.padding(bottom = SectionSpacing))
                }
                ProfileModule.ARTISTS -> item(key = module.key, contentType = "module") {
                    ProfileSectionHeading(module.title, "前 5 位 · 听歌时长")
                    ProfileCard(Modifier.padding(bottom = SectionSpacing)) {
                        if (rankedArtists.isEmpty()) ProfileEmptyStats()
                        rankedArtists.forEachIndexed { index, artist ->
                            if (index > 0) ProfileRankingDivider()
                            ProfileArtistRankingRow(index + 1, artist,
                                followed = artists.firstOrNull { it.name == artist.name },
                                song = artistSongs[artist.name], active = active)
                        }
                    }
                }
                ProfileModule.SONGS -> item(key = module.key, contentType = "module") {
                    ProfileSectionHeading(module.title, "前 10 首 · 播放次数")
                    ProfileCard(Modifier.padding(bottom = SectionSpacing)) {
                        if (rankedSongs.isEmpty()) ProfileEmptyStats()
                        rankedSongs.forEachIndexed { index, track ->
                            if (index > 0) ProfileRankingDivider()
                            ProfileSongRankingRow(index + 1, track, active)
                        }
                    }
                }
            }
        }
        item(key = "customize", contentType = "action") {
            TextButton("自定义", onClick = { showCustomize = true },
                modifier = Modifier.fillMaxWidth().padding(horizontal = SectionCardHorizontalPadding, vertical = 8.dp))
        }
        item(key = "explanation", contentType = "text") {
            Text("播放满 30 秒计为一次 · 数据保存在本机", fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = SectionTitleHorizontalPadding, vertical = 8.dp))
        }
    }
    ProfileCustomizeDialog(showCustomize, settings.profileModuleOrder, settings.hiddenProfileModules,
        onDismiss = { showCustomize = false }, onSave = { order, hidden ->
            MusicLibrary.setProfileLayout(order, hidden)
            showCustomize = false
        })
}
