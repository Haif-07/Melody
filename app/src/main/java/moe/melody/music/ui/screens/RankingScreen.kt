package moe.melody.music.ui.screens
import moe.melody.music.ui.components.MusicContainerDestination
import moe.melody.music.ui.components.musicContainerSource

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import moe.melody.music.music.CoverSize
import moe.melody.music.music.NetCover
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.chipBounce
import moe.melody.music.ui.basic.rememberChipBounce
import moe.melody.music.ui.components.EmptyHint
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.utils.artistAlbumColumns
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.InsuranceFinance
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun RankingScreen(
    onOpenBoard: (StreamApi.TrendItem) -> Unit,
    modifier: Modifier = Modifier,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    active: Boolean = true,
    scrollBehavior: ScrollBehavior? = null,
    contentStartInset: Dp = 0.dp,
    contentEndInset: Dp = 0.dp,
) {
    val boards = rememberOnlinePlaylistBoards(rankings = true, active = active)
    val items = boards.items

    val gridState = rememberLazyGridState()

    Box(modifier = modifier.fillMaxSize()) {
        val columns = artistAlbumColumns()

        val contentPadding = PaddingValues(
            start = 20.dp + contentStartInset,
            end = 20.dp + contentEndInset,
            top = topInset + 12.dp,
            bottom = maxOf(bottomInset, PlayBarTopReserve) + 24.dp,
        )

        when {
            boards.loading && items.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = bottomInset + 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                RefreshIndicator(text = "正在获取榜单")
            }

            items.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset, bottom = bottomInset + 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyHint(
                        text = if (boards.failed) "榜单加载失败" else "暂无榜单",
                        icon = MiuixIcons.Symbol.InsuranceFinance.toImageVector(),
                    )
                    TextButton("重试", onClick = boards::retry)
                }
            }

            else -> LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical(onOffsetChanged = { offset ->
                        scrollBehavior?.state?.overscrollOffset = offset
                    })
                    .then(scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier)
                    .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove),
                contentPadding = contentPadding,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(items, key = { it.id }, contentType = { "ranking" }) { item ->
                    RankingCard(
                        item = item,
                        active = active,
                        modifier = Modifier.animateItem(),
                        onClick = { onOpenBoard(item) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun RankingCard(
    item: StreamApi.TrendItem,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val coverShape = remember { RoundedCornerShape(18.dp) }
    val interactionSource = remember { MutableInteractionSource() }
    val bounce = rememberChipBounce(interactionSource)
    val cover = remember(item.cover) {
        StreamApi.sizedCover(item.cover, CoverSize.MEDIUM.request).ifBlank { null }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .chipBounce(bounce)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                // The title area is transparent; only the opaque cover owns the return surface.
                .musicContainerSource(
                    MusicContainerDestination.OnlinePlaylist(item.id, item.name, item.cover),
                    sourceKey = "ranking:${item.id}", cornerRadius = 18.dp,
                    shape = coverShape,
                    previewCover = cover,
                )
                .clip(coverShape)
                .background(scheme.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            NetCover(
                url = cover,
                modifier = Modifier.fillMaxSize(),
                corner = 18.dp,
                maxSize = CoverSize.MEDIUM.decode,
                contentDescription = item.name,
                active = active,
                placeholder = false,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.name,
            modifier = Modifier.padding(horizontal = 6.dp),
            color = scheme.onSurface,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
