package moe.melody.music.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.StreamApi
import moe.melody.music.music.runCatchingCancellable

internal class OnlinePlaylistBoardsState {
    var items by mutableStateOf<List<StreamApi.TrendItem>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var failed by mutableStateOf(false)
        private set
    var reload by mutableIntStateOf(0)
        private set

    fun retry() { reload++ }

    suspend fun load(rankings: Boolean) {
        loading = items.isEmpty()
        failed = false
        try {
            runCatchingCancellable {
                if (rankings) StreamApi.rankingBoards() else StreamApi.recommendBoards()
            }.onSuccess { items = it }.onFailure { failed = true }
        } finally { if (currentCoroutineContext().isActive) loading = false }
    }
}

/** Both lists reset and reload when the active music source changes. */
@Composable
internal fun rememberOnlinePlaylistBoards(rankings: Boolean, active: Boolean = true): OnlinePlaylistBoardsState {
    val plugins by MusicFreePluginStore.plugins.collectAsState()
    val primaryId = remember(plugins) {
        plugins.filter { it.enabled }.minByOrNull { it.order }?.id.orEmpty()
    }
    val state = remember(primaryId, rankings) { OnlinePlaylistBoardsState() }
    LaunchedEffect(state, active, state.reload) {
        if (active) state.load(rankings)
    }
    return state
}
