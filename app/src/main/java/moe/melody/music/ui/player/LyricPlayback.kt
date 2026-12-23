package moe.melody.music.ui.player

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameMillis
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import moe.melody.music.music.LyricLine
import moe.melody.music.music.LyricWord
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.PlaybackUiState

internal data class LyricPlaybackMetadata(
    val songId: String?,
    val songSource: String?,
    val isPlaying: Boolean,
    val durationMs: Long,
    val pausedPositionMs: Long,
)

private fun PlaybackUiState.lyricMetadata() = LyricPlaybackMetadata(
    songId = song?.id,
    songSource = song?.source,
    isPlaying = isPlaying,
    durationMs = durationMs,
    pausedPositionMs = if (isPlaying) 0L else positionMs,
)

// Position ticks belong to the drawing clock, not to the lyric composition.
@Composable
internal fun rememberLyricPlaybackMetadata(): State<LyricPlaybackMetadata> {
    val metadata = remember {
        PlaybackController.state.map { it.lyricMetadata() }.distinctUntilChanged()
    }
    val initial = remember(metadata) { PlaybackController.state.value.lyricMetadata() }
    return metadata.collectAsState(initial = initial)
}

@Composable
internal fun rememberLyricDisplayLines(
    lines: List<LyricLine>,
    durationMs: Long,
    estimatePlain: Boolean,
): List<LyricLine> = remember(lines, durationMs, estimatePlain) {
    if (estimatePlain) {
        lines.mapIndexed { index, line ->
            if (line.words.isNotEmpty() || line.text.isBlank()) line
            else line.copy(words = lyricDisplayWords(line, lines.getOrNull(index + 1)?.timeMs, durationMs))
        }
    } else lines
}

// Both lyric surfaces use the same clock calculation, including pauses and seeks.
@Composable
internal fun rememberLyricPlaybackPosition(
    playback: LyricPlaybackMetadata,
    enabled: Boolean,
    pendingSeekMs: State<Long?>? = null,
): MutableFloatState {
    val clock = remember(playback.songId, playback.songSource) {
        mutableFloatStateOf(PlaybackController.state.value.positionMs.toFloat())
    }
    val latestPendingSeek = rememberUpdatedState(pendingSeekMs)

    LaunchedEffect(enabled, playback.isPlaying, playback.pausedPositionMs) {
        if (enabled && !playback.isPlaying) clock.floatValue = playback.pausedPositionMs.toFloat()
    }
    LaunchedEffect(enabled, playback.isPlaying, playback.songId, playback.songSource) {
        if (!enabled || !playback.isPlaying) return@LaunchedEffect
        var lastFrame = 0L
        while (true) {
            withFrameMillis { frame ->
                val snapshot = PlaybackController.state.value
                val pending = latestPendingSeek.value?.value
                if (!snapshot.isPlaying || pending != null) {
                    clock.floatValue = (pending ?: snapshot.positionMs).toFloat()
                    lastFrame = frame
                    return@withFrameMillis
                }
                val speed = MusicLibrary.settings.value.playbackSpeed
                    .takeIf { it.isFinite() && it > 0f } ?: 1f
                val sampled = snapshot.positionMs + (SystemClock.elapsedRealtime() -
                    snapshot.positionUpdateElapsedRealtimeMs).coerceIn(0L, 1_200L) * speed
                val frameAdvance = frame - lastFrame
                val previous = clock.floatValue
                clock.floatValue = if (lastFrame == 0L || frameAdvance > 250L || abs(sampled - previous) > 600f) {
                    sampled
                } else {
                    maxOf(sampled, previous + frameAdvance.coerceIn(0L, 80L) * speed)
                }
                lastFrame = frame
            }
        }
    }
    return clock
}

// Plain LRC supplies sentence timestamps only. Estimate a visual reveal without
// changing the stored lyrics or replacing real word timing.
private fun lyricDisplayWords(line: LyricLine, nextTimeMs: Long?, durationMs: Long): List<LyricWord> {
    if (line.words.isNotEmpty() || line.text.isBlank()) return line.words
    val end = nextTimeMs?.takeIf { it > line.timeMs }
        ?: durationMs.takeIf { it > line.timeMs }
        ?: (line.timeMs + 4_000L)
    val interval = (end - line.timeMs).coerceIn(1L, 10_000L)
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(line.text) }
    val characters = buildList {
        var start = iterator.first()
        var stop = iterator.next()
        while (stop != BreakIterator.DONE) {
            add(line.text.substring(start, stop))
            start = stop
            stop = iterator.next()
        }
    }
    val weights = characters.map { if (it.isBlank()) 0.25 else 1.0 }
    val total = weights.sum().coerceAtLeast(1.0)
    var consumed = 0.0
    return characters.mapIndexed { index, character ->
        val start = line.timeMs + (interval * consumed / total).toLong()
        consumed += weights[index]
        val stop = line.timeMs + (interval * consumed / total).toLong()
        LyricWord(start, stop.coerceAtLeast(start + 1L), character)
    }
}
