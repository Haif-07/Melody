package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.utils.responsiveColumnCount

internal val RecommendedPlaylistCardPadding = 16.dp

internal fun recommendedPlaylistColumns(
    availableWidth: Dp,
    landscape: Boolean,
    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
): Int = responsiveColumnCount(
    availableWidth = availableWidth,
    horizontalPadding = RecommendedPlaylistCardPadding * 2 + contentStartInset + contentEndInset,
    minimumCellWidth = 150.dp,
    spacing = 12.dp,
    minimumColumns = if (landscape) 3 else 2,
    maximumColumns = if (landscape) 6 else 4,
)

internal fun LazyStaggeredGridScope.recommendedPlaylistCards(
    boards: List<StreamApi.TrendItem>,
    landscape: Boolean,
    active: Boolean = true,
    onOpen: (StreamApi.TrendItem) -> Unit,
) {
    itemsIndexed(boards, key = { _, item -> "playlist:${item.id}" }, contentType = { _, _ -> "playlist" }) { index, item ->
        Box(Modifier.animateItem().padding(
            start = RecommendedPlaylistCardPadding,
            end = RecommendedPlaylistCardPadding,
            bottom = if (landscape) 12.dp else RecommendedPlaylistCardPadding,
        )) {
            PlaylistCard(
                item = item,
                active = active,
                titleSize = 14.sp,
                titleWeight = FontWeight.SemiBold,
                titleLines = 2,
                modifier = Modifier.fillMaxWidth().aspectRatio(if (landscape || index == 0) 1f else 0.75f),
            ) { onOpen(item) }
        }
    }
}
