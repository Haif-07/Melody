package moe.melody.music.ui.screens

import android.net.Uri
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.melody.music.music.MusicFreePlugin
import moe.melody.music.music.SourceCheckState
import moe.melody.music.music.SourceHealth
import moe.melody.music.music.SourceTestProgress
import moe.melody.music.ui.basic.DialogTextField
import moe.melody.music.ui.basic.OverlayDropdownMenu
import moe.melody.music.ui.basic.rememberNativeTextFieldHandle
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.components.GlassMenuOption
import moe.melody.music.ui.components.GlassMenuSection
import moe.melody.music.ui.components.GlassMenuSectionsPopup
import moe.melody.music.ui.components.TopBarSlotGlassButton
import moe.melody.music.ui.components.TopBarIconDefaults
import moe.melody.music.ui.components.SectionTitleHorizontalPadding
import moe.melody.music.ui.components.toTopBarVector
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import moe.melody.music.ui.effects.miuix.rememberSquircleShape
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Favorites
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.TimeLapse
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal enum class SourceFilter(val label: String, val health: SourceHealth?) {
    ALL("全部", null), AVAILABLE("可用", SourceHealth.AVAILABLE),
    ISSUE("异常", SourceHealth.ISSUE), UNTESTED("待测", SourceHealth.UNTESTED),
}

internal enum class SourceListSort(val label: String) {
    PRIORITY("使用优先级"), LATENCY("测试耗时"), NAME("音源名称"), RECENT_TEST("最近测试"),
}

internal enum class SourceEnabledFilter(val label: String) {
    ALL("全部启用状态"), ENABLED("已启用"), DISABLED("已停用"),
}

internal enum class SourceTestScope(val label: String) {
    ENABLED("已启用音源"), ALL("全部音源"), FILTERED("当前筛选"), SELECTED("已选音源"),
}

internal fun sourceHost(plugin: MusicFreePlugin): String =
    runCatching { Uri.parse(plugin.srcUrl).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: "无更新地址"

internal fun filterSources(
    plugins: List<MusicFreePlugin>, query: String, filter: SourceFilter,
    enabled: SourceEnabledFilter, host: String?, sort: SourceListSort,
): List<MusicFreePlugin> {
    val keyword = query.trim()
    val matching = plugins.filter { plugin ->
        (keyword.isEmpty() || listOf(plugin.displayName, plugin.name, plugin.author, plugin.srcUrl)
            .any { it.contains(keyword, ignoreCase = true) }) &&
            (filter.health == null || (plugin.lastTest?.health ?: SourceHealth.UNTESTED) == filter.health) &&
            (enabled == SourceEnabledFilter.ALL || plugin.enabled == (enabled == SourceEnabledFilter.ENABLED)) &&
            (host == null || sourceHost(plugin) == host)
    }
    return when (sort) {
        SourceListSort.PRIORITY -> matching.sortedBy { it.order }
        SourceListSort.LATENCY -> matching.sortedWith(compareBy<MusicFreePlugin> {
            if (it.lastTest?.health == SourceHealth.AVAILABLE) it.lastTest.durationMs else Long.MAX_VALUE
        }.thenBy { it.order })
        SourceListSort.NAME -> matching.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
        SourceListSort.RECENT_TEST -> matching.sortedWith(compareByDescending<MusicFreePlugin> {
            it.lastTest?.checkedAt ?: 0L
        }.thenBy { it.order })
    }
}

@Composable
private fun sourceHealthColor(health: SourceHealth): Color = when (health) {
    SourceHealth.AVAILABLE -> MiuixTheme.colorScheme.primary
    SourceHealth.ISSUE -> MiuixTheme.colorScheme.error
    SourceHealth.UNTESTED -> MiuixTheme.colorScheme.onSurfaceVariantSummary
}

private val SourceRowPadding = 12.dp
private val SourceRankWidth = 24.dp
private val SourceColumnGap = 12.dp

@Composable
internal fun SourceListControls(
    filter: SourceFilter, onFilter: (SourceFilter) -> Unit,
    enabled: SourceEnabledFilter, onEnabledFilter: (SourceEnabledFilter) -> Unit,
    host: String?, hosts: List<String>, onHostFilter: (String?) -> Unit,
    sort: SourceListSort, onSort: (SourceListSort) -> Unit,
    summary: String, selecting: Boolean,
    onClearFilters: () -> Unit, backdrop: Backdrop?,
) {
    val filterAnchor = rememberGlassPopupAnchor()
    val sortAnchor = rememberGlassPopupAnchor()
    var showFilters by remember { mutableStateOf(false) }
    var showSort by remember { mutableStateOf(false) }
    val iconSize = TopBarIconDefaults.Size - 4.dp
    val titleStart = SectionTitleHorizontalPadding - 12.dp
    val filterTint = if (enabled != SourceEnabledFilter.ALL || host != null) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
    val sortTint = if (sort != SourceListSort.PRIORITY) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = 12.dp)) {
        if (!selecting) GlassTabRow(
            tabs = SourceFilter.entries.map { it.label }, selectedIndex = filter.ordinal,
            onSelect = { onFilter(SourceFilter.entries[it]) }, backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(), colors = GlassTabRowDefaults.primaryColors(),
        )
        Row(modifier = Modifier.fillMaxWidth().padding(start = titleStart, end = SourceRowPadding), verticalAlignment = Alignment.CenterVertically) {
            Text(summary, modifier = Modifier.weight(1f), fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            if (!selecting) {
                IconButton(
                    onClick = { showFilters = true },
                    backgroundColor = Color.Transparent,
                    minWidth = 44.dp, minHeight = 44.dp,
                    modifier = Modifier.glassPopupAnchor(filterAnchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                ) {
                    Icon(MiuixIcons.Symbol.Tune.toTopBarVector(), "筛选启用状态和来源站点",
                        modifier = Modifier.size(iconSize).glassPopupAnchorContent(filterAnchor), tint = filterTint)
                }
                IconButton(
                    onClick = { showSort = true },
                    backgroundColor = Color.Transparent,
                    minWidth = 44.dp, minHeight = 44.dp,
                    modifier = Modifier.glassPopupAnchor(sortAnchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                ) {
                    Icon(MiuixIcons.Symbol.Sort1.toTopBarVector(), "排序音源",
                        modifier = Modifier.size(iconSize).glassPopupAnchorContent(sortAnchor), tint = sortTint)
                }
            }
        }
        if (!selecting && (enabled != SourceEnabledFilter.ALL || host != null)) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = titleStart, end = SourceRowPadding), verticalAlignment = Alignment.CenterVertically) {
                Text(listOfNotNull(enabled.takeUnless { it == SourceEnabledFilter.ALL }?.label, host).joinToString(" · "),
                    modifier = Modifier.weight(1f), fontSize = 12.sp, color = MiuixTheme.colorScheme.primary)
                TextButton("清除筛选", onClick = onClearFilters)
            }
        }
    }
    GlassMenuSectionsPopup(
        expanded = showFilters, anchor = filterAnchor, backdrop = backdrop,
        anchorContent = { Icon(MiuixIcons.Symbol.Tune.toTopBarVector(), null, modifier = Modifier.size(iconSize), tint = filterTint) },
        onDismiss = { showFilters = false },
        sections = listOf(
            GlassMenuSection(SourceEnabledFilter.entries.map { option ->
                GlassMenuOption(option.label, icon = when (option) {
                    SourceEnabledFilter.ALL -> MiuixIcons.Symbol.SelectAll
                    SourceEnabledFilter.ENABLED -> MiuixIcons.Symbol.Play
                    SourceEnabledFilter.DISABLED -> MiuixIcons.Symbol.Close1
                }.toImageVector(), selected = enabled == option) { onEnabledFilter(option) }
            }),
            GlassMenuSection(listOf(GlassMenuOption("全部来源站点", icon = MiuixIcons.Symbol.Link.toImageVector(),
                selected = host == null) { onHostFilter(null) }) +
                hosts.map { option -> GlassMenuOption(option, icon = MiuixIcons.Symbol.Link.toImageVector(),
                    selected = host == option) { onHostFilter(option) } }),
        ),
    )
    GlassMenuSectionsPopup(
        expanded = showSort, anchor = sortAnchor, backdrop = backdrop,
        anchorContent = { Icon(MiuixIcons.Symbol.Sort1.toTopBarVector(), null, modifier = Modifier.size(iconSize), tint = sortTint) },
        onDismiss = { showSort = false },
        sections = listOf(GlassMenuSection(SourceListSort.entries.map { option ->
            GlassMenuOption(option.label, icon = when (option) {
                SourceListSort.PRIORITY -> MiuixIcons.Symbol.Sort1
                SourceListSort.LATENCY -> MiuixIcons.Symbol.TimeLapse
                SourceListSort.NAME -> MiuixIcons.Symbol.Edit
                SourceListSort.RECENT_TEST -> MiuixIcons.Symbol.Refresh
            }.toImageVector(), selected = sort == option) { onSort(option) }
        })),
    )
}

@Composable
internal fun SourcePluginRow(
    plugin: MusicFreePlugin, priority: Int, preferred: Boolean,
    selecting: Boolean, selected: Boolean, busy: Boolean, modifier: Modifier,
    backdrop: Backdrop?, onSelect: () -> Unit, onDetails: () -> Unit, onManage: () -> Unit,
    onToggle: () -> Unit, onTest: () -> Unit, onRename: () -> Unit,
    onRefresh: () -> Unit, onShare: () -> Unit, onPreferred: () -> Unit, onDelete: () -> Unit,
) {
    val anchor = rememberGlassPopupAnchor()
    var expanded by remember { mutableStateOf(false) }
    val health = plugin.lastTest?.health ?: SourceHealth.UNTESTED
    val cardShape = rememberSquircleShape(20.dp)
    Card(
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth().cardGlass(cardShape).clip(cardShape)
            .combinedClickable(
                onClick = { if (selecting) onSelect() else onDetails() },
                onLongClick = if (selecting) null else onManage,
                onLongClickLabel = if (selecting) null else "管理音源",
                hapticFeedbackEnabled = false,
            ),
        insideMargin = PaddingValues(SourceRowPadding), colors = cardGlassColors(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SourceColumnGap)) {
            if (selecting) {
                Checkbox(
                    state = if (selected) ToggleableState.On else ToggleableState.Off,
                    onClick = onSelect, modifier = Modifier.size(44.dp).semantics { contentDescription = "选择 ${plugin.displayName}" },
                )
            } else {
                Text(priority.toString().padStart(2, '0'), modifier = Modifier.width(SourceRankWidth),
                    color = if (preferred) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 12.sp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(plugin.displayName, modifier = Modifier.weight(1f, fill = false), fontSize = 16.sp,
                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (preferred) Text("首选", color = MiuixTheme.colorScheme.primary, fontSize = 12.sp)
                }
                Text(listOf(plugin.author.takeIf { it.isNotBlank() }, "v${plugin.version}",
                    "已停用".takeUnless { plugin.enabled }).filterNotNull().joinToString(" · "),
                    fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                val result = plugin.lastTest
                Text(
                    text = if (result == null) "未测试" else result.summary +
                        if (result.health == SourceHealth.AVAILABLE) " · ${result.durationMs} ms" else "",
                    fontSize = 12.sp, color = sourceHealthColor(health), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (selecting) {
                Text(if (plugin.enabled) "启用" else "停用", fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            } else {
                Switch(checked = plugin.enabled, onCheckedChange = { onToggle() }, enabled = !busy)
                TopBarSlotGlassButton(
                    onClick = { expanded = true },
                    modifier = Modifier.glassPopupAnchor(anchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                ) {
                    Icon(MiuixIcons.Symbol.More.toImageVector(), "${plugin.displayName}更多操作",
                        modifier = Modifier.size(20.dp).glassPopupAnchorContent(anchor))
                }
            }
        }
    }
    GlassMenuSectionsPopup(
        expanded = expanded, anchor = anchor, backdrop = backdrop,
        anchorContent = { Icon(MiuixIcons.Symbol.More.toImageVector(), null, modifier = Modifier.size(20.dp)) },
        onDismiss = { expanded = false },
        sections = listOf(
            GlassMenuSection(listOf(
                GlassMenuOption("测试音源", icon = MiuixIcons.Symbol.Refresh.toImageVector(), onClick = onTest),
                GlassMenuOption("自定义名称", icon = MiuixIcons.Symbol.Edit.toImageVector(), onClick = onRename),
                GlassMenuOption("更新音源", icon = MiuixIcons.Symbol.Refresh.toImageVector(), onClick = onRefresh),
                GlassMenuOption("分享音源", icon = MiuixIcons.Symbol.Share.toImageVector(), onClick = onShare),
                GlassMenuOption("设为首选", icon = MiuixIcons.Symbol.Favorites.toImageVector(), selected = preferred, onClick = onPreferred),
            )),
            GlassMenuSection(listOf(GlassMenuOption("删除音源", icon = MiuixIcons.Symbol.Delete.toImageVector(), onClick = onDelete))),
        ),
    )
}

@Composable
internal fun SourceTestStatus(progress: SourceTestProgress) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).cardGlass(RoundedCornerShape(20.dp)),
        insideMargin = PaddingValues(16.dp), colors = cardGlassColors(),
    ) {
        Text(
            text = when { progress.running -> "正在测试 ${progress.completed}/${progress.total}"
                progress.stopped -> "已停止 · 完成 ${progress.completed}/${progress.total}"
                else -> "已测试 ${progress.completed} 个音源" },
            fontSize = 14.sp, fontWeight = FontWeight.Medium,
        )
        Text("${progress.available} 个可用 · ${progress.issues} 个异常 · ${progress.incomplete} 个未完成检测",
            fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 4.dp))
        if (progress.activeNames.isNotEmpty()) Text(progress.activeNames.joinToString("、"),
            fontSize = 12.sp, color = MiuixTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
        if (progress.saveFailures > 0) Text("${progress.saveFailures} 个结果未能保存，请重测",
            fontSize = 12.sp, color = MiuixTheme.colorScheme.error, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun SourceTestDialog(
    show: Boolean, initialScope: SourceTestScope, counts: Map<SourceTestScope, Int>,
    backdrop: Backdrop?, onDismiss: () -> Unit, onStart: (SourceTestScope, String, Boolean) -> Unit,
) {
    var testScope by remember(show, initialScope) { mutableStateOf(initialScope) }
    var keyword by remember(show) { mutableStateOf("周杰伦") }
    var searchOnly by remember(show) { mutableStateOf(false) }
    val handle = rememberNativeTextFieldHandle()
    GlassDialog(
        show = show, onDismissRequest = onDismiss, backdrop = backdrop, material = glassSurfaceMaterial(),
        title = "测试音源", summary = "检测歌曲搜索、播放地址解析与音频连通性。单次失败可重测，不会自动删除音源。",
    ) {
        OverlayDropdownMenu(
            title = "测试范围", backdrop = backdrop,
            entry = DropdownEntry(items = SourceTestScope.entries.map { option ->
                DropdownItem(text = "${option.label}（${counts[option] ?: 0}）", selected = testScope == option,
                    icon = { modifier -> Icon(MiuixIcons.Symbol.SelectAll.toImageVector(), null, modifier.size(24.dp)) },
                    onClick = { testScope = option })
            }),
        )
        DialogTextField(value = keyword, onValueChange = { keyword = it }, handle = handle,
            hint = "测试搜索关键词", modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
        SwitchPreference(title = "仅检测搜索", summary = "关闭后最多尝试 3 首歌曲的播放地址",
            checked = searchOnly, onCheckedChange = { searchOnly = it })
        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassDialogButton(onClick = { handle.hideIme(); onDismiss() }, modifier = Modifier.weight(1f), role = GlassDialogButtonRole.Normal) {
                Text("取消", style = MiuixTheme.textStyles.button)
            }
            TextButton(text = "开始测试", enabled = keyword.isNotBlank() && (counts[testScope] ?: 0) > 0,
                onClick = { handle.hideIme(); onStart(testScope, keyword, searchOnly) }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary())
        }
    }
}

@Composable
internal fun SourceDetailsDialog(plugin: MusicFreePlugin?, backdrop: Backdrop?, onDismiss: () -> Unit, onTest: () -> Unit) {
    val result = plugin?.lastTest
    GlassDialog(
        show = plugin != null, onDismissRequest = onDismiss, backdrop = backdrop, material = glassSurfaceMaterial(),
        title = plugin?.displayName, summary = plugin?.let { "${it.author.ifBlank { "未知作者" }} · v${it.version}" },
    ) {
        if (plugin != null) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("来源：${sourceHost(plugin)}", fontSize = 14.sp)
                Text("更新于 ${formatSourceTestTime(plugin.updatedAt)}", fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Text(result?.summary ?: "尚未测试", fontSize = 14.sp,
                    color = sourceHealthColor(result?.health ?: SourceHealth.UNTESTED))
                if (result != null) {
                    Text("搜索：${checkLabel(result.search)}\n播放地址：${checkLabel(result.playback)}\n检测时间：${formatSourceTestTime(result.checkedAt)}\n检测耗时：${result.durationMs} ms",
                        fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(onClick = onDismiss, modifier = Modifier.weight(1f), role = GlassDialogButtonRole.Normal) {
                        Text("关闭", style = MiuixTheme.textStyles.button)
                    }
                    TextButton("重新测试", onClick = onTest, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }
}

private fun checkLabel(state: SourceCheckState): String = when (state) {
    SourceCheckState.NOT_TESTED -> "未测试"
    SourceCheckState.PASSED -> "通过"
    SourceCheckState.FAILED -> "失败"
    SourceCheckState.UNSUPPORTED -> "不支持"
    SourceCheckState.INCONCLUSIVE -> "无结果，需重测"
}

internal fun formatSourceTestTime(time: Long): String =
    if (time <= 0) "未知" else SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(time))
