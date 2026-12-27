package moe.melody.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.music.ArtworkColorCache
import moe.melody.music.music.ArtistArtworkColorCache
import moe.melody.music.music.CoverLoader
import moe.melody.music.music.CoverSize
import moe.melody.music.music.ListeningTrack
import moe.melody.music.music.ListeningAlbum
import moe.melody.music.music.ListeningPeriod
import moe.melody.music.music.ListeningDemoData
import moe.melody.music.music.NetCover
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicFreeRuntime
import moe.melody.music.music.Song
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.theme.artworkCardSurface
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ReportBlue = Color(0xFF278BEA)

@Composable
internal fun ProfileListeningReport(period: ListeningPeriod, report: ProfileReportPeriod, active: Boolean,
    today: LocalDate, firstYear: Int, backdrop: Backdrop,
    showOverview: Boolean, showAlbums: Boolean,
    onSwitchPeriod: () -> Unit, onSelectMonth: (YearMonth) -> Unit, onPlaySong: (Song) -> Unit,
    onOpenAlbum: (Song) -> Unit, onOpenArtist: (String, Song?) -> Unit) {
    val postersState = remember(report) { LazyListState() }
    var showPeriodDialog by remember(report) { mutableStateOf(false) }
    val share = rememberProfileReportShare(report, active) {
        warmReportArtwork(period, postersState.firstVisibleItemIndex)
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 28.dp,
            insideMargin = PaddingValues(20.dp)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSwitchPeriod, enabled = active && !share.sharing, backgroundColor = Color.Transparent, minWidth = 44.dp, minHeight = 44.dp) {
                        Icon(MiuixIcons.Symbol.ChevronBackward.toImageVector(), "切换到${report.type.other().title}", Modifier.size(20.dp))
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(report.type.title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(onClick = onSwitchPeriod, enabled = active && !share.sharing, backgroundColor = Color.Transparent,
                        minWidth = 44.dp, minHeight = 44.dp) {
                        Icon(MiuixIcons.Symbol.ChevronForward.toImageVector(), "切换到${report.type.other().title}", Modifier.size(20.dp))
                    }
                }
                // Record the whole measured report body, excluding navigation and share controls.
                Column(Modifier.fillMaxWidth().then(share.captureModifier), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    if (showOverview) {
                        val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        val strong = SpanStyle(color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        Text(buildAnnotatedString {
                            withLink(LinkAnnotation.Clickable("report-period", linkInteractionListener = {
                                if (active && !share.sharing) showPeriodDialog = true
                            })) {
                                withStyle(SpanStyle(color = ReportBlue, background = ReportBlue.copy(alpha = 0.12f),
                                    fontWeight = FontWeight.Bold)) { append(report.opening) }
                            }
                            append("，你把 ")
                            withStyle(strong) { append(reportHours(period.durationMs)) }
                            append(" 留给音乐，\n共 ")
                            withStyle(strong) { append("${period.songs}") }
                            append(" 首歌，分布在 ")
                            withStyle(strong) { append("${period.listeningDays}") }
                            append(" 天。")
                        }, fontSize = 21.sp, lineHeight = 34.sp, color = muted)
                        ReportListeningBars(period, report)
                    }
                    if (period.durationMs == 0L) {
                        Text("${report.durationPhrase}还没有听歌记录。\n播放喜欢的音乐，留下新的音乐记忆。", fontSize = 15.sp,
                            lineHeight = 25.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    } else if (showAlbums) {
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            period.topAlbums.take(3).forEachIndexed { index, album ->
                                val open = {
                                    if (album.song.album.isBlank() || album.song.album == "未知专辑") onPlaySong(album.song)
                                    else onOpenAlbum(album.song)
                                }
                                ReportAlbumSentence(album, index + 1, report, active, open)
                            }
                            ReportArtistSentence(period, active, onOpenArtist)
                            ReportSongSentence(period, report, active, onPlaySong)
                            ReportLateNightSentence(period, active, onPlaySong)
                        }
                        ReportAlbumPosters(period.topAlbums, active, postersState, !share.sharing, onPlaySong)
                    }
                }
            }
        }
        TextButton(
            text = "分享图片",
            onClick = share::request,
            enabled = active && !share.sharing,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
    }
    if (showPeriodDialog) ProfileReportPeriodDialog(report, today, firstYear, backdrop,
        onSelect = { onSelectMonth(it); showPeriodDialog = false },
        onDismiss = { showPeriodDialog = false })
}

private suspend fun warmReportArtwork(period: ListeningPeriod, posterPage: Int) {
    val albums = posterBlocks(period.topAlbums).drop(posterPage).take(2)
        .flatMap { block -> block.tiles.map { it.album.song } }
    val inlineSongs = period.topAlbums.take(3).map { it.song } +
        listOfNotNull(period.topTracks.maxWithOrNull(compareBy<ListeningTrack> { it.plays }.thenBy { it.durationMs })?.song,
            period.topArtists.firstOrNull()?.let { period.artistSongs[it.name] }, period.latestNightEvent?.song)
    val requests = (albums.map { it to CoverSize.MEDIUM } + inlineSongs.map { it to CoverSize.SMALL })
        .mapNotNull { (song, size) ->
            StreamApi.coverUrl(song, size.request).takeIf { it.isNotBlank() }?.let { it to size.decode }
        }.distinct()
    withTimeoutOrNull(10_000) {
        coroutineScope {
            requests.map { (url, size) -> async {
                try { CoverLoader.cached(url, size) ?: CoverLoader.load(url, size) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
            } }.awaitAll()
        }
    }
}

private fun reportHours(durationMs: Long): String = if (durationMs in 1L..359_999L) "不足 0.1 小时"
    else String.format(Locale.CHINA, "%.1f 小时", durationMs / 3_600_000.0)

@Composable
private fun reportArtworkColor(song: Song?, active: Boolean): Color {
    val fallback = MiuixTheme.colorScheme.secondaryContainer
    val url = song?.let { StreamApi.coverUrl(it, CoverSize.SMALL.request).ifBlank { null } }
    val dominant = key(url) {
        val cached = url?.let { cover -> CoverLoader.cached(cover, CoverSize.SMALL.decode)?.let {
            ArtworkColorCache.cached(cover, it)?.fallbackColor
        } }
        val color by produceState(cached, url, active) {
            if (!active || url == null) return@produceState
            try {
                val image = CoverLoader.cached(url, CoverSize.SMALL.decode)
                    ?: CoverLoader.load(url, CoverSize.SMALL.decode)
                if (image != null) value = ArtworkColorCache.sample(url, image).fallbackColor
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Keep the previous color when artwork is temporarily unavailable. */ }
        }
        color
    }
    return dominant?.let(::artworkCardSurface) ?: fallback
}

@Composable
private fun ReportAlbumSentence(album: ListeningAlbum, rank: Int, report: ProfileReportPeriod,
    active: Boolean, onOpen: () -> Unit) {
    val background = reportArtworkColor(album.song, active)
    val nameColor = if (background.luminance() < 0.40f) Color.White else Color(0xFF252525)
    val strong = SpanStyle(color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
    val name = album.song.album.takeIf { it.isNotBlank() && it != "未知专辑" } ?: album.song.name
    val inline = mapOf("cover" to InlineTextContent(Placeholder(24.sp, 24.sp, PlaceholderVerticalAlign.TextCenter)) {
        NetCover(StreamApi.coverUrl(album.song, CoverSize.SMALL.request).ifBlank { null },
            Modifier.fillMaxSize().clickable(onClick = onOpen), corner = 4.dp,
            maxSize = CoverSize.SMALL.decode, active = active)
    })
    Text(buildAnnotatedString {
        append(when (rank) {
            1 -> "你最爱的专辑是 "
            2 -> "你还爱听 "
            else -> "紧随其后的，还有一张 "
        })
        appendInlineContent("cover", "专辑封面")
        append(" ")
        withLink(LinkAnnotation.Clickable("report-album-$rank", linkInteractionListener = { onOpen() })) {
            withStyle(SpanStyle(color = nameColor, background = background, fontWeight = FontWeight.SemiBold)) { append(name) }
        }
        append(if (rank == 1) "，${report.durationPhrase}累计聆听 " else "，听了 ")
        withStyle(strong) { append(reportHours(album.durationMs)) }
        append("。")
    }, fontSize = 20.sp, lineHeight = 34.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, inlineContent = inline)
}

@Composable
private fun ReportArtistSentence(period: ListeningPeriod, active: Boolean, onOpen: (String, Song?) -> Unit) {
    val artist = period.topArtists.firstOrNull() ?: return
    val song = period.artistSongs[artist.name]
    val followed by MusicLibrary.followedArtists.collectAsState()
    val saved = followed.firstOrNull { it.name.equals(artist.name, ignoreCase = true) }
    val fallback = song?.let { StreamApi.coverUrl(it, CoverSize.SMALL.request).ifBlank { null } }
    val avatar by produceState(saved?.avatar?.ifBlank { null } ?: fallback, artist.name, song, saved, active) {
        value = saved?.avatar?.ifBlank { null } ?: fallback
        if (!active || !saved?.avatar.isNullOrBlank() || song?.source == ListeningDemoData.SOURCE) return@produceState
        try {
            val index = song?.artists?.indexOf(artist.name) ?: -1
            val id = saved?.id?.ifBlank { null } ?: song?.artistIds?.getOrNull(index).orEmpty()
            val plugin = saved?.pluginId?.ifBlank { null }
                ?: song?.let { MusicFreeRuntime.parseSource(it.source)?.second }.orEmpty()
            ArtistArtworkColorCache.avatar(artist.name, id, plugin).takeIf { it.isNotBlank() }?.let { value = it }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { /* Keep the song artwork when an artist portrait is unavailable. */ }
    }
    val open = { onOpen(artist.name, song) }
    val inline = mapOf("artist-avatar" to InlineTextContent(
        Placeholder(28.sp, 28.sp, PlaceholderVerticalAlign.TextCenter)) {
        NetCover(avatar, Modifier.fillMaxSize().clip(CircleShape).clickable(onClick = open),
            corner = 100.dp, maxSize = CoverSize.SMALL.decode, active = active)
    })
    val background = reportArtworkColor(song, active)
    val nameColor = if (background.luminance() < 0.40f) Color.White else Color(0xFF252525)
    Text(buildAnnotatedString {
        append("陪伴你最多的艺人是 ")
        appendInlineContent("artist-avatar", "${artist.name}的头像")
        append(" ")
        withLink(LinkAnnotation.Clickable("report-artist", linkInteractionListener = {
            onOpen(artist.name, period.artistSongs[artist.name])
        })) {
            withStyle(SpanStyle(color = nameColor, background = background, fontWeight = FontWeight.SemiBold)) {
                append(artist.name)
            }
        }
        append("，一起度过 ")
        withStyle(SpanStyle(color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)) {
            append(if (artist.durationMs < 60_000L) "不足 1 分钟" else "${artist.durationMs / 60_000L} 分钟")
        }
        append("。")
    }, fontSize = 20.sp, lineHeight = 34.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, inlineContent = inline)
}

@Composable
private fun ReportSongSentence(period: ListeningPeriod, report: ProfileReportPeriod,
    active: Boolean, onOpen: (Song) -> Unit) {
    val track = period.topTracks.maxWithOrNull(compareBy<ListeningTrack> { it.plays }.thenBy { it.durationMs }) ?: return
    val song = track.song
    val background = reportArtworkColor(song, active)
    val nameColor = if (background.luminance() < 0.40f) Color.White else Color(0xFF252525)
    val inline = mapOf("song-cover" to InlineTextContent(
        Placeholder(28.sp, 28.sp, PlaceholderVerticalAlign.TextCenter)) {
        NetCover(StreamApi.coverUrl(song, CoverSize.SMALL.request).ifBlank { null },
            Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).clickable { onOpen(song) },
            corner = 4.dp, maxSize = CoverSize.SMALL.decode, active = active)
    })
    Text(buildAnnotatedString {
        append("你最常循环的歌曲是 ")
        appendInlineContent("song-cover", "${song.name}的封面")
        append(" ")
        withLink(LinkAnnotation.Clickable("report-most-played-song", linkInteractionListener = { onOpen(song) })) {
            withStyle(SpanStyle(color = nameColor, background = background, fontWeight = FontWeight.SemiBold)) {
                append(song.name)
            }
        }
        append("，${report.durationPhrase}听了 ")
        withStyle(SpanStyle(color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)) {
            append("${track.plays} 次")
        }
        append("。")
    }, fontSize = 20.sp, lineHeight = 34.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, inlineContent = inline)
}

@Composable
private fun ReportListeningBars(period: ListeningPeriod, report: ProfileReportPeriod) {
    val values = remember(period.days, report) {
        if (report.yearly) {
            val months = period.days.groupBy { it.date.monthValue }
            (1..12).map { months[it]?.sumOf { day -> day.durationMs } ?: 0L }
        } else {
            val days = period.days.associateBy { it.date }
            (1..report.month.lengthOfMonth()).map { days[report.month.atDay(it)]?.durationMs ?: 0L }
        }
    }
    val muted = ReportBlue.copy(alpha = 0.10f)
    Canvas(Modifier.fillMaxWidth().height(40.dp).semantics {
        contentDescription = if (report.yearly) "${report.month.year}年每月听歌时长分布，共${period.listeningDays}天有记录"
            else "${report.month.monthValue}月每日听歌时长分布，共${period.listeningDays}天有记录"
    }) {
        val slot = size.width / values.size
        val width = slot * 0.62f
        val maximum = (values.maxOrNull() ?: 0L).coerceAtLeast(1)
        values.forEachIndexed { index, duration ->
            val height = (size.height * duration.toFloat() / maximum).coerceAtLeast(3.dp.toPx())
            drawRoundRect(if (duration > 0) ReportBlue else muted,
                Offset(slot * index + (slot - width) / 2, size.height - height), Size(width, height),
                CornerRadius(width / 2))
        }
    }
}

@Composable
private fun ReportLateNightSentence(period: ListeningPeriod, active: Boolean, onPlaySong: (Song) -> Unit) {
    val event = period.latestNightEvent ?: return
    val local = remember(event.startedAtMs) { Instant.ofEpochMilli(event.startedAtMs).atZone(ZoneId.systemDefault()) }
    val song = event.song
    val background = reportArtworkColor(song, active)
    val nameColor = if (background.luminance() < 0.40f) Color.White else Color(0xFF252525)
    val inline = mapOf("night-cover" to InlineTextContent(
        Placeholder(28.sp, 28.sp, PlaceholderVerticalAlign.TextCenter)) {
        NetCover(StreamApi.coverUrl(song, CoverSize.SMALL.request).ifBlank { null },
            Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).clickable { onPlaySong(song) },
            corner = 4.dp, maxSize = CoverSize.SMALL.decode, active = active)
    })
    Text(buildAnnotatedString {
        append("你最晚听的一首歌是 ")
        appendInlineContent("night-cover", "${song.name}的封面")
        append(" ")
        withLink(LinkAnnotation.Clickable("report-night-song", linkInteractionListener = { onPlaySong(song) })) {
            withStyle(SpanStyle(color = nameColor, background = background, fontWeight = FontWeight.SemiBold)) {
                append(song.name)
            }
        }
        append("。\n${local.monthValue} 月 ${local.dayOfMonth} 日 ")
        withStyle(SpanStyle(color = MiuixTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)) {
            append(local.format(DateTimeFormatter.ofPattern("HH:mm")))
        }
        append("，音乐还在陪着你。")
    }, fontSize = 20.sp, lineHeight = 34.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, inlineContent = inline)
}

private data class PosterTile(val album: ListeningAlbum, val column: Int, val top: Float, val bottom: Float)
private data class PosterBlock(val tiles: List<PosterTile>, val columns: Int, val rows: Float)

/** Each column fills the frame; unequal cover heights stagger the seams. */
private fun posterBlocks(albums: List<ListeningAlbum>): List<PosterBlock> {
    val sorted = albums.sortedWith(compareByDescending<ListeningAlbum> { it.durationMs }
        .thenBy { it.song.source }.thenBy { it.song.albumText }.thenBy { it.song.id })
    return sorted.chunked(25).map { group ->
        val columns = when {
            group.size >= 15 -> 5
            group.size >= 8 -> 4
            group.size >= 4 -> 3
            else -> group.size.coerceAtMost(2)
        }
        val leadingWeights = floatArrayOf(0.66f, 0.44f, 1.12f, 0.82f, 0.58f)
        val tiles = buildList {
            repeat(columns) { column ->
                val entries = group.filterIndexed { index, _ -> index % columns == column }
                val weights = entries.indices.map { row ->
                    if (row == 0 && entries.size > 1) leadingWeights[column]
                    else 0.9f + ((row + column * 2) % 4) * 0.08f
                }
                val total = weights.sum()
                var top = 0f
                entries.forEachIndexed { row, album ->
                    val bottom = if (row == entries.lastIndex) 1f else top + weights[row] / total
                    add(PosterTile(album, column, top, bottom))
                    top = bottom
                }
            }
        }
        PosterBlock(tiles, columns, group.size.toFloat() / columns)
    }
}

@Composable
private fun ReportAlbumPosters(albums: List<ListeningAlbum>, active: Boolean,
    state: LazyListState, userScrollEnabled: Boolean, onPlaySong: (Song) -> Unit) {
    if (albums.isEmpty()) return
    val blocks = remember(albums) { posterBlocks(albums) }
    val frame = remember { RoundedCornerShape(24.dp) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val first = blocks.first()
        val height = maxWidth / first.columns * first.rows.coerceAtMost(5f)
        LazyRow(Modifier.fillMaxWidth().height(height + 20.dp), state = state, userScrollEnabled = userScrollEnabled,
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(blocks, key = { index, _ -> index }, contentType = { _, _ -> "album-wall" }) { _, block ->
                Layout(
                    modifier = Modifier.size(maxWidth, height).shadow(2.dp, frame, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.10f)).clip(frame),
                    content = {
                        block.tiles.forEach { tile ->
                            val song = tile.album.song
                            NetCover(StreamApi.coverUrl(song, CoverSize.MEDIUM.request).ifBlank { null },
                                Modifier.clickable { onPlaySong(song) }.semantics {
                                    contentDescription = "${song.albumText} · ${song.artistText}，播放${song.name}"
                                }, corner = 0.dp, maxSize = CoverSize.MEDIUM.decode, active = active)
                        }
                    },
                ) { measurables, constraints ->
                    val width = constraints.maxWidth
                    val frameHeight = constraints.maxHeight
                    val bounds = block.tiles.map { tile ->
                        val left = width * tile.column / block.columns
                        val right = width * (tile.column + 1) / block.columns
                        val top = (frameHeight * tile.top).roundToInt()
                        val bottom = (frameHeight * tile.bottom).roundToInt()
                        intArrayOf(left, top, right - left, bottom - top)
                    }
                    val placeables = measurables.mapIndexed { index, measurable ->
                        val cell = bounds[index]
                        measurable.measure(Constraints.fixed(cell[2], cell[3]))
                    }
                    layout(width, frameHeight) {
                        placeables.forEachIndexed { index, placeable ->
                            placeable.placeRelative(bounds[index][0], bounds[index][1])
                        }
                    }
                }
            }
        }
    }
}
