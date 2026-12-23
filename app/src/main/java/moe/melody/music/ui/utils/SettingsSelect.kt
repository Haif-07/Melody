package moe.melody.music.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings

@Composable
fun <T> rememberSetting(selector: (MusicSettings) -> T): T {
    val current = rememberUpdatedState(selector)
    val flow = remember {
        MusicLibrary.settings
            .map { current.value(it) }
            .distinctUntilChanged()
    }
    val initial = remember(flow) { selector(MusicLibrary.settings.value) }
    return flow.collectAsState(initial = initial).value
}
