package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.components.RefreshIndicator
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton

@Composable
internal fun RecommendedPlaylistsScreen(onOpen: (StreamApi.TrendItem) -> Unit,
                                        topInset: Dp, scrollBehavior: ScrollBehavior) {
    val state = rememberOnlinePlaylistBoards(rankings = false)
    val boards = state.items
    if (boards.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(top = topInset), contentAlignment = Alignment.Center) {
            if (state.loading) RefreshIndicator(text = "正在获取推荐歌单")
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (state.failed) "推荐歌单加载失败" else "暂无推荐歌单")
                TextButton("重试", onClick = state::retry)
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(recommendedPlaylistColumns(maxWidth, landscape)),
            modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(top = topInset + 12.dp, bottom = PlayBarTopReserve + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(-RecommendedPlaylistCardPadding),
            verticalItemSpacing = 0.dp,
        ) {
            recommendedPlaylistCards(boards, landscape, onOpen = onOpen)
        }
    }
}
