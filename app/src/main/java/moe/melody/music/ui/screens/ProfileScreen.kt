package moe.melody.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import moe.melody.music.music.ListeningPeriod
import moe.melody.music.music.ListeningDayActivity
import moe.melody.music.music.ListeningTotals
import moe.melody.music.music.ListeningStats
import moe.melody.music.music.ListeningTrack
import moe.melody.music.music.ListeningStatsStore
import moe.melody.music.music.PlaybackController
import moe.melody.music.music.Song
import moe.melody.music.ui.components.HyperSheet
import moe.melody.music.ui.components.GlassMenuOption
import moe.melody.music.ui.components.GlassMenuSection
import moe.melody.music.ui.components.GlassMenuSectionsPopup
import moe.melody.music.ui.components.TopBarIcon
import moe.melody.music.ui.components.RefreshIndicator
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.springAnimateToPage

private enum class ProfileTab(val title: String) { CALENDAR("日历"), STATISTICS("统计"), REPORT("报告") }
private enum class ProfileRange(val title: String) { WEEK("周"), MONTH("月"), YEAR("年") }
private data class ProfileSnapshot(val current: ListeningPeriod, val previous: ListeningTotals? = null,
    val range: ProfileRange = ProfileRange.WEEK, val offset: Int = 0, val title: String = "",
    val report: ProfileReportPeriod? = null)
private data class ProfileSpan(val start: LocalDate, val end: LocalDate, val title: String)

private fun profileSpan(mode: ProfileRange, offset: Int, today: LocalDate): ProfileSpan {
    val start = when (mode) {
        ProfileRange.WEEK -> today.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY)).plusWeeks(offset.toLong())
        ProfileRange.MONTH -> YearMonth.from(today).plusMonths(offset.toLong()).atDay(1)
        ProfileRange.YEAR -> today.withDayOfYear(1).plusYears(offset.toLong())
    }
    val periodEnd = when (mode) {
        ProfileRange.WEEK -> start.plusDays(6)
        ProfileRange.MONTH -> YearMonth.from(start).atEndOfMonth()
        ProfileRange.YEAR -> start.with(TemporalAdjusters.lastDayOfYear())
    }
    val end = minOf(today, periodEnd)
    val title = when (mode) {
        ProfileRange.WEEK -> "${start.format(DateTimeFormatter.ofPattern("M月d日"))} — ${periodEnd.format(DateTimeFormatter.ofPattern("M月d日"))}"
        ProfileRange.MONTH -> "${start.year}年${start.monthValue}月"
        ProfileRange.YEAR -> "${start.year}年"
    }
    return ProfileSpan(start, end, title)
}

private data class ProfileChart(val title: String, val values: List<Long>)

private fun profileChart(period: ListeningPeriod, range: ProfileRange): ProfileChart {
    val days = period.days.associateBy { it.date }
    return when (range) {
        ProfileRange.WEEK -> ProfileChart("每周听歌统计",
            (0..6).map { days[period.start.plusDays(it.toLong())]?.durationMs ?: 0L })
        ProfileRange.MONTH -> {
            val month = YearMonth.from(period.start)
            val dates = (1..month.lengthOfMonth()).toList()
            ProfileChart("每月听歌统计", dates.map { days[month.atDay(it)]?.durationMs ?: 0L })
        }
        ProfileRange.YEAR -> {
            val months = period.days.groupBy { it.date.monthValue }
            ProfileChart("每年听歌统计", (1..12).map { months[it]?.sumOf { day -> day.durationMs } ?: 0L })
        }
    }
}

@Composable
fun ProfileScreen(topInset: Dp, bottomInset: Dp, contentStartInset: Dp, contentEndInset: Dp,
    scrollBehavior: ScrollBehavior, active: Boolean, onPlaySong: (Song) -> Unit,
    onOpenAlbum: (Song) -> Unit, onOpenArtist: (String, Song?) -> Unit) {
    val scope = rememberCoroutineScope()
    val stats by ListeningStatsStore.stats.collectAsState()
    val today by produceState(LocalDate.now(), active) {
        if (active) while (true) { value = LocalDate.now(); delay(30_000L) }
    }
    val tabs = ProfileTab.entries
    val pager = rememberPagerState { tabs.size }
    val lists = List(tabs.size) { rememberLazyListState() }
    val advanced = LocalAdvancedMaterialEnabled.current
    // Only the scrolling pages are captured. The floating tabs never sample themselves.
    val backdrop = rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    var selectedDay by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(active, today) { if (active) ListeningStatsStore.refresh() }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize().layerBackdrop(backdrop), key = { tabs[it].name }) { page ->
            ProfilePage(tabs[page], today, stats, lists[page], backdrop,
                topInset + 62.dp, bottomInset, contentStartInset, contentEndInset, scrollBehavior,
                active = active, currentPage = page == pager.currentPage,
                onPlaySong = onPlaySong, onOpenAlbum = onOpenAlbum, onOpenArtist = onOpenArtist,
                onDay = { selectedDay = it })
        }
        GlassSegmentedTabRow(tabs = tabs.map { it.title }, selectedIndex = pager.targetPage,
            onSelect = { scope.launch { pager.springAnimateToPage(it) } }, backdrop = backdrop,
            surfaceAlpha = if (advanced && lists[pager.currentPage].canScrollBackward) 1f else 0f,
            shadow = null,
            modifier = Modifier.fillMaxWidth().padding(start = contentStartInset + 16.dp,
                end = contentEndInset + 16.dp, top = topInset + 6.dp, bottom = 12.dp))
    }
    ProfileDaySheet(selectedDay, stats, active, onDismiss = { selectedDay = null })
}

@Composable
private fun ProfilePage(tab: ProfileTab, today: LocalDate, stats: ListeningStats,
    listState: LazyListState, backdrop: Backdrop, topInset: Dp, bottomInset: Dp,
    contentStartInset: Dp, contentEndInset: Dp, scrollBehavior: ScrollBehavior,
    active: Boolean, currentPage: Boolean, onPlaySong: (Song) -> Unit, onOpenAlbum: (Song) -> Unit,
    onOpenArtist: (String, Song?) -> Unit, onDay: (LocalDate) -> Unit) {
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var reportType by rememberSaveable { mutableStateOf(ProfileReportType.MONTHLY) }
    var range by rememberSaveable { mutableStateOf(ProfileRange.WEEK) }
    var periodOffset by rememberSaveable { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    val pullState = rememberPullToRefreshState()
    var snapshot by remember { mutableStateOf<ProfileSnapshot?>(null) }
    var failed by remember { mutableStateOf(false) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())
    val reportPeriod = ProfileReportPeriod(reportType, month)
    val span = profileSpan(range, periodOffset, today)
    val key = when (tab) {
        ProfileTab.CALENDAR -> "calendar:$month:$today"
        ProfileTab.STATISTICS -> "stats:${span.start}:${span.end}:$range"
        ProfileTab.REPORT -> "report:$reportPeriod:$today"
    }
    val loadActive = active && currentPage
    // Pager precomposition prepares layout only; it must not query every
    // neighboring page each time playback publishes another checkpoint.
    LaunchedEffect(loadActive, stats, key, reload) {
        if (!loadActive) { refreshing = false; return@LaunchedEffect }
        failed = false
        try {
            snapshot = when (tab) {
                ProfileTab.CALENDAR -> {
                    val current = ListeningStatsStore.readPeriod(month.atDay(1), minOf(month.atEndOfMonth(), today), includeCovers = true)
                    ProfileSnapshot(current)
                }
                ProfileTab.STATISTICS -> {
                    val current = ListeningStatsStore.readPeriod(span.start, span.end, trackLimit = Int.MAX_VALUE)
                    val previous = run {
                        val prior = profileSpan(range, periodOffset - 1, today)
                        ListeningStatsStore.readPeriodTotals(prior.start, minOf(prior.end,
                            prior.start.plusDays(ChronoUnit.DAYS.between(span.start, span.end))))
                    }
                    ProfileSnapshot(current, previous, range = range, offset = periodOffset, title = span.title)
                }
                ProfileTab.REPORT -> ProfileSnapshot(ListeningStatsStore.readPeriod(reportPeriod.start, reportPeriod.end(today),
                    includeAlbums = true, includeNightEvent = true), report = reportPeriod)
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { failed = true }
        finally { if (currentCoroutineContext().isActive) refreshing = false }
    }
    val scrollModifier = if (currentPage) Modifier
        .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it }) else Modifier
    PullToRefresh(isRefreshing = refreshing, onRefresh = {
        if (active && currentPage && !refreshing) {
            refreshing = true
            ListeningStatsStore.refresh()
            reload++
        }
    }, modifier = Modifier.fillMaxSize(), pullToRefreshState = pullState,
        topAppBarScrollBehavior = scrollBehavior.takeIf { currentPage },
        contentPadding = PaddingValues(top = topInset),
        refreshTexts = listOf("下拉刷新记录", "松开刷新记录", "正在整理听歌记录",
            if (failed) "刷新失败，请重试" else "记录已更新"),
        refreshTextStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().then(scrollModifier),
            contentPadding = PaddingValues(start = contentStartInset, end = contentEndInset,
                top = topInset, bottom = bottomInset + 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (tab == ProfileTab.STATISTICS) 0.dp else 14.dp)) {
            val data = snapshot
            if (data == null) item(key = "loading", contentType = "loading") {
                ProfileCard {
                    if (failed) {
                        Text("记录加载失败", fontSize = 14.sp)
                        TextButton("重试", onClick = { reload++; ListeningStatsStore.refresh() })
                    } else RefreshIndicator(text = "正在整理听歌足迹")
                }
            } else when (tab) {
                ProfileTab.CALENDAR -> {
                    val shownMonth = YearMonth.from(data.current.start)
                    item(key = "calendar", contentType = "calendar") {
                        ProfileCalendar(shownMonth, data.current, today, active && currentPage,
                            onPrevious = { monthOffset-- }, onNext = { monthOffset++ }, onDay = onDay)
                    }
                    item(key = "month-summary", contentType = "month-summary") { ProfileMonthSummary(data.current) }
                }
                ProfileTab.STATISTICS -> {
                    item(key = "period", contentType = "period") {
                        Box(Modifier.padding(bottom = 14.dp)) {
                            ProfilePeriodNavigator(data.title, data.offset < 0,
                                onPrevious = { periodOffset-- }, onNext = { periodOffset++ },
                                trailing = { ProfileRangeMenu(data.range, backdrop) { range = it; periodOffset = 0 } })
                        }
                    }
                    item(key = "metrics", contentType = "metrics") {
                        Box(Modifier.padding(bottom = 14.dp)) {
                            ProfilePeriodMetrics(data.current, data.previous, listeningStreak(stats, today))
                        }
                    }
                    item(key = "trend", contentType = "trend") {
                        val chart = remember(data.current.days, data.current.start, data.range) {
                            profileChart(data.current, data.range)
                        }
                        Box(Modifier.padding(bottom = 14.dp)) {
                            ProfileBarsCard(chart.title, chart.values,
                                start = data.current.start, today = today, range = when (data.range) {
                                    ProfileRange.WEEK -> ListeningChartRange.WEEK
                                    ProfileRange.MONTH -> ListeningChartRange.MONTH
                                    ProfileRange.YEAR -> ListeningChartRange.YEAR
                                }, detail = "平均 ${compactListeningDuration(chart.values.sum() / chart.values.count { it > 0 }.coerceAtLeast(1))}")
                        }
                    }
                    item(key = "song-plays", contentType = "song-plays") {
                        Box(Modifier.padding(bottom = 14.dp)) {
                            ProfilePlayRankingCard(data.current, active && currentPage)
                        }
                    }
                    item(key = "taste", contentType = "taste") {
                        Box(Modifier.padding(bottom = 14.dp)) { ProfileTasteCard(data.current) }
                    }
                }
                ProfileTab.REPORT -> {
                    item(key = "listening-report", contentType = "listening-report") {
                        ProfileListeningReport(data.current, data.report ?: reportPeriod, active && currentPage,
                            today = today, backdrop = backdrop,
                            firstYear = minOf(month.year, stats.allDays.minOfOrNull { it.date.year } ?: today.year),
                            showOverview = true, showAlbums = true,
                            onPlaySong = onPlaySong, onOpenAlbum = onOpenAlbum, onOpenArtist = onOpenArtist,
                            onSwitchPeriod = { reportType = reportType.other() },
                            onSelectMonth = { selected ->
                                monthOffset = ChronoUnit.MONTHS.between(YearMonth.from(today), selected).toInt()
                            })
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRangeMenu(range: ProfileRange, backdrop: Backdrop, onSelect: (ProfileRange) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val anchor = rememberGlassPopupAnchor()
    IconButton(onClick = { expanded = true }, backgroundColor = Color.Transparent, minWidth = 44.dp, minHeight = 44.dp,
        modifier = Modifier.glassPopupAnchor(anchor, 22.dp, floating = true)) {
        TopBarIcon(MiuixIcons.Symbol.More, "统计范围，当前${range.title}",
            modifier = Modifier.glassPopupAnchorContent(anchor))
    }
    GlassMenuSectionsPopup(expanded = expanded, anchor = anchor, backdrop = backdrop,
        anchorContent = { TopBarIcon(MiuixIcons.Symbol.More, null) }, onDismiss = { expanded = false },
        sections = listOf(GlassMenuSection(ProfileRange.entries.map { option ->
            GlassMenuOption(option.title, selected = range == option) { onSelect(option) }
        })))
}

@Composable
private fun ProfileDaySheet(date: LocalDate?, stats: ListeningStats, active: Boolean, onDismiss: () -> Unit) {
    val pageSize = 20
    var tracks by remember(date) { mutableStateOf<List<ListeningTrack>>(emptyList()) }
    var offset by remember(date) { mutableIntStateOf(0) }
    var loading by remember(date) { mutableStateOf(true) }
    var hasMore by remember(date) { mutableStateOf(true) }
    var failed by remember(date) { mutableStateOf(false) }
    var reload by remember(date) { mutableIntStateOf(0) }
    var activity by remember(date) { mutableStateOf<ListeningDayActivity?>(null) }
    var activityFailed by remember(date) { mutableStateOf(false) }
    var activityReload by remember(date) { mutableIntStateOf(0) }
    val listState = remember(date) { LazyListState() }
    val listHeight = LocalConfiguration.current.screenHeightDp.dp * 0.70f
    val knownDay = stats.allDays.firstOrNull { it.date == date }
    // Daily details are queried only when a date is opened, independent of the visible month.
    LaunchedEffect(date, knownDay, active, activityReload) {
        if (date == null || !active) return@LaunchedEffect
        activityFailed = false
        try { activity = ListeningStatsStore.readDayActivity(date) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { activityFailed = true }
    }
    LaunchedEffect(date, offset, reload, active) {
        if (date == null || !active) return@LaunchedEffect
        loading = true
        failed = false
        try {
            val page = ListeningStatsStore.readDayTracks(date, offset, pageSize)
            tracks = (if (offset == 0) page else tracks + page).distinctBy { "${it.song.source}\u0000${it.song.id}" }
            hasMore = page.size == pageSize
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { failed = true }
        finally { if (currentCoroutineContext().isActive) loading = false }
    }
    LaunchedEffect(date, listState, active) {
        if (date == null || !active) return@LaunchedEffect
        snapshotFlow {
            !loading && !failed && hasMore && tracks.isNotEmpty() &&
                (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >=
                    tracks.size + 2 - 5
        }.collect { nearEnd ->
            if (nearEnd) { loading = true; offset += pageSize }
        }
    }
    HyperSheet(visible = date != null, title = date?.format(DateTimeFormatter.ofPattern("M月d日 · 听歌足迹")),
        onDismiss = onDismiss) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().heightIn(max = listHeight),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)) {
            item(key = "day-recap", contentType = "day-recap") {
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val daily = activity
                    if (daily != null) ProfileDayRecap(daily, active && date != null)
                    else if (!activityFailed) Column(Modifier.heightIn(min = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("${listeningDuration(knownDay?.durationMs ?: 0L)} · ${knownDay?.plays ?: 0L} 次播放", fontSize = 14.sp)
                        RefreshIndicator(text = "正在整理这一天的听歌足迹")
                    }
                    if (activityFailed) {
                        Text("听歌时段加载失败", fontSize = 14.sp)
                        TextButton("重试", onClick = { activityReload++ })
                    }
                }
            }
            item(key = "songs-heading", contentType = "songs-heading") {
                Text("这一天的歌", Modifier.padding(bottom = 8.dp),
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            itemsIndexed(tracks, key = { _, track -> "${track.song.source}\u0000${track.song.id}" },
                contentType = { _, _ -> "track" }) { index, track ->
                ProfileDaySongRow(track, active = active && date != null,
                    onClick = { PlaybackController.playSongs(tracks.map { it.song }, index) })
            }
            if (loading) item(key = "loading", contentType = "loading") { RefreshIndicator(text = "正在读取听歌记录") }
            else if (failed) item(key = "retry", contentType = "retry") {
                Text("记录加载失败", fontSize = 14.sp)
                TextButton("重试", onClick = { reload++ })
            } else if (tracks.isEmpty()) item(key = "empty", contentType = "empty") { ProfileEmptyStats() }
        }
    }
}
