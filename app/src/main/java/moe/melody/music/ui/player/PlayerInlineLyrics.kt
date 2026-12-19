package moe.melody.music.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import moe.melody.music.music.LyricLine
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val InlineLyricVisibleLines = 2
private val InlineLyricLineHeight = 32.sp

@Composable
internal fun PlayerInlineLyrics(
    trackKey: String,
    lines: List<LyricLine>,
    currentIndex: Int,
    loading: Boolean,
    centered: Boolean,
    durationMs: Long,
    estimatePlain: Boolean,
    modifier: Modifier = Modifier,
    textScale: Float = 1f,
) {
    val displayLines = rememberLyricDisplayLines(lines, durationMs, estimatePlain)
    val hasWordLyrics = remember(displayLines) { displayLines.any { it.words.isNotEmpty() } }
    val playback by rememberLyricPlaybackMetadata()
    val wordClock = rememberLyricPlaybackPosition(playback, hasWordLyrics)
    val alignFraction = remember(centered) { mutableFloatStateOf(if (centered) 1f else 0f) }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val lineHeight = InlineLyricLineHeight * textScale
    val rowHeight = with(density) { lineHeight.toDp() }
    val textStyle = MiuixTheme.textStyles.body2.copy(
        fontSize = 16.sp * textScale,
        lineHeight = lineHeight,
        fontWeight = FontWeight.Medium,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val target = currentIndex.coerceIn(0, lines.lastIndex.coerceAtLeast(0))
        val textConstraints = Constraints(maxWidth = constraints.maxWidth.coerceAtLeast(1))
        // Count visual lines, rather than sentences: a wrapped current sentence
        // occupies both slots and leaves the following sentence outside the viewport.
        val viewportHeight = rowHeight * InlineLyricVisibleLines
        Box(
            modifier = Modifier.fillMaxWidth().height(viewportHeight).clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            if (lines.isEmpty()) {
                Text(
                    text = if (loading) "歌词加载中…" else "暂无歌词",
                    color = PlayerPagePalette.secondary,
                    fontSize = 15.sp * textScale,
                )
            } else {
                key(trackKey) {
                    val listState = rememberLazyListState(initialFirstVisibleItemIndex = target)
                    LaunchedEffect(lines, target) {
                        if (abs(listState.firstVisibleItemIndex - target) > 1) {
                            listState.scrollToItem(target)
                        } else {
                            listState.animateScrollToItem(target)
                        }
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false,
                        contentPadding = PaddingValues(bottom = viewportHeight - rowHeight),
                    ) {
                        items(
                            count = lines.size,
                            key = { index -> "${lines[index].timeMs}_$index" },
                            contentType = { "inlineLyric" },
                        ) { index ->
                            val active = index == target
                            val line = displayLines[index]
                            val drawsWords = active && line.words.isNotEmpty()
                            val color by animateColorAsState(
                                targetValue = if (active) PlayerPagePalette.primary else PlayerPagePalette.secondary,
                                animationSpec = tween(220),
                                label = "inlineLyricColor",
                            )
                            val style = textStyle.copy(
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                            )
                            val layout = remember(textMeasurer, line.text, style, textConstraints) {
                                textMeasurer.measure(
                                    text = line.text,
                                    style = style,
                                    constraints = textConstraints,
                                    maxLines = InlineLyricVisibleLines,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                            val visualLines = layout.lineCount.coerceIn(1, InlineLyricVisibleLines)
                            Box(
                                modifier = Modifier.fillMaxWidth().height(rowHeight * visualLines)
                                    .then(if (drawsWords) Modifier.semantics {
                                        contentDescription = line.text
                                    } else Modifier),
                                contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart,
                            ) {
                                if (drawsWords) {
                                    WordRevealCanvas(
                                        layout = layout,
                                        words = line.words,
                                        position = { wordClock.floatValue },
                                        color = PlayerPagePalette.primary,
                                        rowAlpha = 1f,
                                        focused = true,
                                        liftStrength = 1f,
                                        alignFraction = alignFraction,
                                        fontSizePx = with(density) { style.fontSize.toPx() },
                                        density = density,
                                        layoutDirection = layoutDirection,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    Text(
                                        text = line.text,
                                        color = color,
                                        style = style,
                                        maxLines = InlineLyricVisibleLines,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
