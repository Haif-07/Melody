package moe.melody.music.ui.screens

import androidx.compose.runtime.Composable
import moe.melody.music.music.StreamApi
import top.yukonga.miuix.kmp.blur.LayerBackdrop

// Recommendations and rankings share their page background, system-bar
// contrast and fixed return-button appearance. Only the list content differs.
@Composable
internal fun OnlinePlaylistBrowseScreen(
    rankings: Boolean,
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onOpen: (StreamApi.TrendItem) -> Unit,
) {
    DetailPage(
        title = if (rankings) "排行榜" else "推荐歌单",
        onBack = onBack,
        backdrop = backdrop,
        header = {},
        adaptTopBarToBackground = true,
        body = { topInset, behavior ->
            if (rankings) {
                RankingScreen(
                    topInset = topInset,
                    scrollBehavior = behavior,
                    onOpenBoard = onOpen,
                )
            } else {
                RecommendedPlaylistsScreen(
                    topInset = topInset,
                    scrollBehavior = behavior,
                    onOpen = onOpen,
                )
            }
        },
    )
}
