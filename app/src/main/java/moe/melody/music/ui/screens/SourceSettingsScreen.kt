package moe.melody.music.ui.screens

import android.content.Intent
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import moe.melody.music.music.MusicFreePlugin
import moe.melody.music.music.MusicFreePluginStore
import moe.melody.music.music.MusicFreeRuntime
import moe.melody.music.music.MusicFreeSourceTester
import moe.melody.music.music.MusicLibrary
import moe.melody.music.music.MusicSettings
import moe.melody.music.music.StreamApi
import moe.melody.music.ui.basic.AutoFocusImeEffect
import moe.melody.music.ui.basic.DialogTextField
import moe.melody.music.ui.basic.rememberNativeTextFieldHandle
import moe.melody.music.ui.components.ConfirmDialog
import moe.melody.music.ui.components.GlassDialog
import moe.melody.music.ui.components.GlassMenuOption
import moe.melody.music.ui.components.GlassMenuSection
import moe.melody.music.ui.components.GlassMenuSectionsPopup
import moe.melody.music.ui.components.LoadingDialog
import moe.melody.music.ui.components.ReorderGeom
import moe.melody.music.ui.components.SelectionAction
import moe.melody.music.ui.components.SelectionBarState
import moe.melody.music.ui.components.TopBarIcon
import moe.melody.music.ui.components.TopBarSlotGlassButton
import moe.melody.music.ui.components.dragReorderItem
import moe.melody.music.ui.components.dragReorderSurface
import moe.melody.music.ui.components.rememberDragReorderState
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.cardGlass
import moe.melody.music.ui.effects.miuix.cardGlassColors
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Install
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Playlist
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SourceSettingsScreen(
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
    onSelectionChange: (SelectionBarState?) -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val scheme = MiuixTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by MusicLibrary.settings.collectAsState()
    val plugins by MusicFreePluginStore.plugins.collectAsState()
    val progress by MusicFreeSourceTester.progress.collectAsState()
    val popupBackdrop: Backdrop? = backdrop.takeIf { LocalAdvancedMaterialEnabled.current }
    val toast: (String) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    var filter by rememberSaveable { mutableStateOf(SourceFilter.ALL) }
    var enabledFilter by rememberSaveable { mutableStateOf(SourceEnabledFilter.ALL) }
    var hostFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf(SourceListSort.PRIORITY) }
    var selecting by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var mutating by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var jsImporting by remember { mutableStateOf(false) }
    val addAnchor = rememberGlassPopupAnchor()
    var addExpanded by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var pendingDeleteIds by remember { mutableStateOf(emptySet<String>()) }
    var undoRemoved by remember { mutableStateOf(emptyList<MusicFreePlugin>()) }
    var renamePlugin by remember { mutableStateOf<MusicFreePlugin?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var detailsId by remember { mutableStateOf<String?>(null) }
    var showTestDialog by remember { mutableStateOf(false) }
    var testInitialScope by remember { mutableStateOf(SourceTestScope.ENABLED) }
    var pendingTestIds by remember { mutableStateOf<Set<String>?>(null) }
    var optionsSection by remember { mutableStateOf<SourceOptionsSection?>(null) }
    var showHelp by remember { mutableStateOf(false) }
    val moreAnchor = rememberGlassPopupAnchor()
    var moreExpanded by remember { mutableStateOf(false) }
    val testing = progress?.running == true
    val busy = testing || importing || jsImporting || mutating
    val jsImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        if (busy) { toast("请等待当前操作完成"); return@rememberLauncherForActivityResult }
        scope.launch {
            jsImporting = true
            val tally = ImportTally()
            try {
                for (uri in uris.distinct()) {
                    try {
                        val (fileName, text) = withContext(Dispatchers.IO) {
                            val name = sourceFileName(context, uri)
                            val code = context.contentResolver.openInputStream(uri)
                                ?.bufferedReader()
                                ?.use { it.readText() }
                                ?: throw IllegalStateException("无法读取该文件")
                            name to code
                        }
                        val handled = withContext(Dispatchers.IO) {
                            parseAndInstallRepository(text, "", tally,
                                fallbackName = pluginNameFromUrl(fileName))
                        }
                        if (!handled) tally.fail()
                    } catch (error: Exception) {
                        if (error is kotlinx.coroutines.CancellationException) throw error
                        tally.fail()
                        if (error is IllegalStateException) toast(error.message ?: "未找到可用音源")
                    }
                }
                if (tally.installed > 0) {
                    StreamApi.invalidateAutoOrder()
                    MusicFreeRuntime.reloadAll()
                }
                toast(if (tally.installed > 0) "已导入 ${tally.installed} 个音源" +
                    if (tally.failed > 0) "，${tally.failed} 个导入失败" else ""
                    else "未找到可用音源")
            } finally { jsImporting = false }
        }
    }
    val orderedPlugins = remember(plugins) { plugins.sortedBy { it.order } }
    val visiblePlugins = remember(orderedPlugins, selecting, filter, enabledFilter, hostFilter, sort) {
        if (selecting) orderedPlugins else filterSources(orderedPlugins, "", filter, enabledFilter, hostFilter, sort)
    }
    val picked = plugins.filter { it.id in selectedIds }
    val allSelected = visiblePlugins.isNotEmpty() && visiblePlugins.all { it.id in selectedIds }
    val reorderEnabled = selecting && !busy
    val listState = rememberLazyListState()
    val indexById = remember(orderedPlugins) { orderedPlugins.mapIndexed { index, plugin -> plugin.id to index }.toMap() }
    val dragState = rememberDragReorderState { from, to ->
        if (reorderEnabled) {
            MusicFreePluginStore.reorder(from, to)
            StreamApi.invalidateAutoOrder()
        }
    }
    fun pluginGeoms(): List<ReorderGeom> = listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
        val index = indexById[info.key] ?: return@mapNotNull null
        ReorderGeom(index, 0f, info.offset.toFloat(), 0f, info.size.toFloat())
    }
    fun exitSelection() { selecting = false; selectedIds = emptySet() }
    fun selectAll() {
        val visibleIds = visiblePlugins.map { it.id }.toSet()
        selectedIds = if (allSelected) selectedIds - visibleIds else selectedIds + visibleIds
    }
    fun reloadSources() {
        StreamApi.invalidateAutoOrder()
        scope.launch {
            mutating = true
            try { MusicFreeRuntime.reloadAll() } finally { mutating = false }
        }
    }
    fun requestDelete(ids: Set<String>) {
        if (busy) { toast("请等待当前操作完成"); return }
        if (ids.isEmpty()) return
        pendingDeleteIds = ids
        showDeleteDialog = true
    }
    fun requestTest(ids: Set<String>? = null) {
        if (busy) { toast("请等待当前操作完成"); return }
        pendingTestIds = ids
        testInitialScope = if (ids != null) SourceTestScope.SELECTED else SourceTestScope.ENABLED
        showTestDialog = true
    }
    fun setEnabled(ids: Set<String>, enabled: Boolean) {
        if (busy) { toast("请等待当前操作完成"); return }
        if (MusicFreePluginStore.setEnabled(ids, enabled)) {
            reloadSources()
            toast("已${if (enabled) "启用" else "停用"} ${ids.size} 个音源")
        } else toast("保存失败，请重试")
    }
    var showBatchState by remember { mutableStateOf(false) }
    LaunchedEffect(selecting, picked, busy) {
        onSelectionChange(if (!selecting) null else SelectionBarState(
            count = picked.size,
            actions = listOf(
                SelectionAction("测试", MiuixIcons.Symbol.Refresh.toImageVector(), enabled = picked.isNotEmpty() && !busy) {
                    requestTest(picked.map { it.id }.toSet())
                },
                SelectionAction("启用 / 停用", MiuixIcons.Symbol.SelectAll.toImageVector(), enabled = picked.isNotEmpty() && !busy) {
                    showBatchState = true
                },
                SelectionAction("删除", MiuixIcons.Symbol.Delete.toImageVector(), tint = scheme.error,
                    enabled = picked.isNotEmpty() && !busy) { requestDelete(picked.map { it.id }.toSet()) },
            ),
            onExit = { exitSelection() },
        ))
    }
    DisposableEffect(Unit) { onDispose { onSelectionChange(null) } }
    LaunchedEffect(plugins) { selectedIds = selectedIds.intersect(plugins.map { it.id }.toSet()) }
    val density = LocalDensity.current
    LaunchedEffect(dragState.isDragging) {
        if (!dragState.isDragging) return@LaunchedEffect
        val edge = with(density) { 96.dp.toPx() }
        val maxStep = with(density) { 16.dp.toPx() }
        while (isActive) {
            withFrameNanos { }
            val info = listState.layoutInfo
            val pointer = dragState.pointer.y
            val step = when {
                pointer < info.viewportStartOffset + edge -> -maxStep * ((info.viewportStartOffset + edge - pointer) / edge).coerceIn(0.15f, 1.6f)
                pointer > info.viewportEndOffset - edge -> maxStep * ((pointer - (info.viewportEndOffset - edge)) / edge).coerceIn(0.15f, 1.6f)
                else -> 0f
            }
            if (step != 0f) { listState.scrollBy(step); dragState.onViewportScrolled() }
        }
    }
    LaunchedEffect(Unit) {
        MusicFreePluginStore.load()
        MusicFreePluginStore.plugins.value.filter { it.author.isBlank() || it.version.isBlank() || it.version == "0.0.0" }
            .forEach { plugin ->
                val meta = MusicFreeRuntime.probeMeta(plugin.code) ?: return@forEach
                MusicFreePluginStore.refreshMeta(plugin.id, meta)
            }
    }
    DetailPage(
        title = "在线音源", subtitle = "${plugins.size} 个音源 · ${plugins.count { it.enabled }} 个已启用",
        onBack = onBack, backdrop = backdrop, header = {}, listState = listState,
        listModifier = Modifier.dragReorderSurface(dragState, reorderEnabled) { pluginGeoms() },
        endActionWidth = 96.dp, multiSelect = selecting, selectionCount = picked.size,
        onExitMultiSelect = { exitSelection() },
        endActionSelecting = {
            TopBarSlotGlassButton(onClick = { selectAll() }) {
                TopBarIcon(MiuixIcons.Symbol.SelectAll, if (allSelected) "取消全选" else "全选音源",
                    tint = if (allSelected) scheme.primary else scheme.onSurface)
            }
        },
        endAction = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TopBarSlotGlassButton(
                    onClick = { if (busy) toast("请等待当前操作完成") else addExpanded = true },
                    modifier = Modifier.glassPopupAnchor(addAnchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                ) {
                    TopBarIcon(MiuixIcons.Symbol.Add, "添加音源",
                        modifier = Modifier.glassPopupAnchorContent(addAnchor), tint = scheme.onSurface)
                }
                TopBarSlotGlassButton(
                    onClick = { moreExpanded = true },
                    modifier = Modifier.glassPopupAnchor(moreAnchor, GlassTopAppBarDefaults.ButtonSize / 2, floating = true),
                ) {
                    TopBarIcon(MiuixIcons.Symbol.More, "音源测试与播放设置",
                        modifier = Modifier.glassPopupAnchorContent(moreAnchor), tint = scheme.onSurface)
                }
            }
        },
    ) {
        item(key = "source-controls", contentType = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                SourceListControls(
                    filter = filter, onFilter = { filter = it },
                    enabled = enabledFilter, onEnabledFilter = { enabledFilter = it }, host = hostFilter,
                    hosts = plugins.map(::sourceHost).distinct().sorted(), onHostFilter = { hostFilter = it },
                    sort = sort, onSort = { sort = it },
                    summary = if (selecting) "长按拖动调整顺序 · ${visiblePlugins.size} 个" else "${sort.label} · ${visiblePlugins.size} 个",
                    selecting = selecting,
                    onClearFilters = { enabledFilter = SourceEnabledFilter.ALL; hostFilter = null }, backdrop = popupBackdrop,
                )
                progress?.let { SourceTestStatus(it) }
                if (undoRemoved.isNotEmpty()) Card(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).cardGlass(RoundedCornerShape(16.dp)),
                    insideMargin = PaddingValues(12.dp), colors = cardGlassColors(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("已删除 ${undoRemoved.size} 个音源", modifier = Modifier.weight(1f), fontSize = 13.sp)
                        TextButton("撤销", enabled = !busy, onClick = {
                            if (MusicFreePluginStore.restoreRemoved(undoRemoved)) {
                                undoRemoved = emptyList(); reloadSources(); toast("音源和配置已恢复")
                            } else toast("恢复失败，请重试")
                        })
                    }
                }
            }
        }
        if (visiblePlugins.isEmpty()) item(key = "source-empty", contentType = "empty") {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).cardGlass(RoundedCornerShape(20.dp)),
                insideMargin = PaddingValues(24.dp), colors = cardGlassColors(),
            ) {
                Text(if (plugins.isEmpty()) "尚未导入音源，点击右上角添加" else "没有匹配的音源",
                    fontSize = 14.sp, color = scheme.onSurfaceVariantSummary)
                if (plugins.isNotEmpty()) TextButton("清除筛选", onClick = {
                    filter = SourceFilter.ALL; enabledFilter = SourceEnabledFilter.ALL; hostFilter = null
                })
            }
        }
        itemsIndexed(visiblePlugins, key = { _, plugin -> plugin.id }, contentType = { _, _ -> "source" }) { index, plugin ->
            SourcePluginRow(
                plugin = plugin, priority = (indexById[plugin.id] ?: index) + 1,
                preferred = orderedPlugins.firstOrNull { it.enabled }?.id == plugin.id,
                selecting = selecting, selected = plugin.id in selectedIds, busy = busy, backdrop = popupBackdrop,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    .animateItem(fadeInSpec = tween(180), placementSpec = if (dragState.isDragging || dragState.settling || dragState.suppressPlacement) null
                        else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), fadeOutSpec = tween(180))
                    .dragReorderItem(plugin.id, indexById[plugin.id] ?: index, dragState, reorderEnabled) { pluginGeoms() },
                onSelect = { selectedIds = if (plugin.id in selectedIds) selectedIds - plugin.id else selectedIds + plugin.id },
                onDetails = { detailsId = plugin.id },
                onManage = {
                    selectedIds = setOf(plugin.id)
                    selecting = true
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                },
                onToggle = { setEnabled(setOf(plugin.id), !plugin.enabled) },
                onTest = { requestTest(setOf(plugin.id)) },
                onRename = { if (busy) toast("请等待当前操作完成") else { renamePlugin = plugin; showRenameDialog = true } },
                onShare = {
                    if (plugin.srcUrl.isBlank()) toast("该音源没有更新地址") else {
                        val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, plugin.srcUrl) }
                        runCatching { context.startActivity(Intent.createChooser(send, plugin.displayName)) }
                            .onFailure { toast("无法打开分享") }
                    }
                },
                onRefresh = {
                    if (busy) toast("请等待当前操作完成") else if (plugin.srcUrl.isBlank()) toast("该音源没有更新地址") else scope.launch {
                        mutating = true
                        try {
                            val code = MusicFreeRuntime.fetchScript(plugin.srcUrl)
                            val installed = code?.let {
                                MusicFreePluginStore.install(plugin.id, it, plugin.srcUrl, plugin.name, MusicFreeRuntime.probeMeta(it))
                            }
                            if (installed == null) toast("更新失败") else {
                                StreamApi.invalidateAutoOrder(); MusicFreeRuntime.reloadAll(); toast("更新成功，请重新测试")
                            }
                        } finally { mutating = false }
                    }
                },
                onPreferred = {
                    if (busy) toast("请等待当前操作完成") else {
                        if (!MusicFreePluginStore.setEnabled(setOf(plugin.id), true)) toast("保存失败，请重试") else {
                            MusicFreePluginStore.reorder(indexById[plugin.id] ?: index, 0)
                            if (MusicFreePluginStore.enabledPlugins().firstOrNull()?.id == plugin.id) {
                                reloadSources(); toast("已设为首选音源")
                            } else toast("优先级保存失败，请重试")
                        }
                    }
                },
                onDelete = { requestDelete(setOf(plugin.id)) },
            )
        }
    }
    GlassMenuSectionsPopup(
        expanded = addExpanded, anchor = addAnchor, backdrop = popupBackdrop,
        anchorContent = { TopBarIcon(MiuixIcons.Symbol.Add, null) }, onDismiss = { addExpanded = false },
        sections = listOf(GlassMenuSection(listOf(
            GlassMenuOption("链接导入", icon = MiuixIcons.Symbol.Link.toImageVector()) {
                addExpanded = false
                if (busy) toast("请等待当前操作完成") else showImport = true
            },
            GlassMenuOption("JS 文件导入", icon = MiuixIcons.Symbol.Install.toImageVector()) {
                addExpanded = false
                if (busy) toast("请等待当前操作完成") else runCatching {
                    jsImportLauncher.launch(arrayOf("application/javascript", "text/javascript", "text/plain",
                        "application/octet-stream", "*/*"))
                }.onFailure { toast("无法打开文件选择器") }
            },
        ))),
    )
    LoadingDialog(show = jsImporting, text = "正在导入 JS 音源文件……")
    GlassMenuSectionsPopup(
        expanded = moreExpanded, anchor = moreAnchor, backdrop = popupBackdrop,
        anchorContent = { TopBarIcon(MiuixIcons.Symbol.More, null) }, onDismiss = { moreExpanded = false },
        sections = listOf(
            GlassMenuSection(listOf(GlassMenuOption(if (testing) "停止测试" else "测试音源",
                icon = (if (testing) MiuixIcons.Symbol.Close1 else MiuixIcons.Symbol.Refresh).toImageVector()) {
                if (testing) MusicFreeSourceTester.stop() else requestTest()
            })),
            GlassMenuSection(listOf(
                GlassMenuOption("歌单偏好", icon = MiuixIcons.Symbol.Playlist.toImageVector()) { optionsSection = SourceOptionsSection.PLAYLIST },
                GlassMenuOption("播放设置", icon = MiuixIcons.Symbol.Settings.toImageVector()) { optionsSection = SourceOptionsSection.PLAYBACK },
                GlassMenuOption("使用说明", icon = MiuixIcons.Symbol.Info.toImageVector()) { showHelp = true },
            )),
        ),
    )
    val deleteTargets = plugins.filter { it.id in pendingDeleteIds }
    ConfirmDialog(
        show = showDeleteDialog, title = "删除 ${deleteTargets.size} 个音源？",
        summary = buildString {
            append(deleteTargets.take(8).joinToString("、") { "「${it.displayName}」" })
            if (deleteTargets.size > 8) append("等 ${deleteTargets.size} 个音源")
            append("。删除后将移除对应配置，可在本页撤销。")
            val enabledCount = deleteTargets.count { it.enabled }
            if (enabledCount > 0) append("其中 $enabledCount 个正在启用。")
            if (orderedPlugins.firstOrNull { it.enabled }?.id in pendingDeleteIds) append("包含首选音源，删除后将使用下一个已启用音源。")
        },
        onConfirm = {
            val removed = MusicFreePluginStore.removeAll(pendingDeleteIds)
            showDeleteDialog = false
            if (removed == null) toast("删除失败，请重试") else if (removed.isNotEmpty()) {
                undoRemoved = (undoRemoved + removed).associateBy { it.id }.values.toList()
                selectedIds = selectedIds - removed.map { it.id }.toSet()
                reloadSources(); toast("已删除 ${removed.size} 个音源")
            }
        },
        onDismiss = { showDeleteDialog = false }, onDismissFinished = { pendingDeleteIds = emptySet() },
        backdrop = popupBackdrop, destructive = true,
    )
    ConfirmDialog(
        show = showBatchState, title = "管理 ${picked.size} 个音源", summary = "设置只应用于已选音源。",
        confirmText = "全部启用", cancelText = "全部停用",
        onConfirm = { showBatchState = false; setEnabled(picked.map { it.id }.toSet(), true) },
        onCancel = { showBatchState = false; setEnabled(picked.map { it.id }.toSet(), false) },
        onDismiss = { showBatchState = false }, backdrop = popupBackdrop,
    )
    val testTargets = pendingTestIds?.let { ids -> plugins.filter { it.id in ids } } ?: picked
    SourceTestDialog(
        show = showTestDialog, initialScope = testInitialScope,
        counts = mapOf(SourceTestScope.ENABLED to plugins.count { it.enabled }, SourceTestScope.ALL to plugins.size,
            SourceTestScope.FILTERED to visiblePlugins.size, SourceTestScope.SELECTED to testTargets.size),
        backdrop = popupBackdrop, onDismiss = { showTestDialog = false },
        onStart = { testScope, keyword, searchOnly ->
            val targets = when (testScope) { SourceTestScope.ALL -> plugins; SourceTestScope.ENABLED -> plugins.filter { it.enabled }
                SourceTestScope.FILTERED -> visiblePlugins; SourceTestScope.SELECTED -> testTargets }
            if (MusicFreeSourceTester.start(targets, keyword, searchOnly)) showTestDialog = false else toast("当前范围没有可测试音源或测试正在进行")
        },
    )
    SourceDetailsDialog(plugins.firstOrNull { it.id == detailsId }, popupBackdrop,
        onDismiss = { detailsId = null }, onTest = { detailsId?.let { requestTest(setOf(it)) }; detailsId = null })
    renamePlugin?.let { plugin ->
        RenameSourceDialog(show = showRenameDialog, initialName = plugin.displayName, backdrop = popupBackdrop,
            onDismiss = { showRenameDialog = false }, onDismissFinished = { renamePlugin = null },
            onConfirm = { MusicFreePluginStore.rename(plugin.id, it); showRenameDialog = false })
    }
    SourceOptionsDialog(optionsSection, settings, popupBackdrop, onDismiss = { optionsSection = null })
    GlassDialog(show = showHelp, onDismissRequest = { showHelp = false }, backdrop = popupBackdrop,
        material = glassSurfaceMaterial(), title = "在线音源使用说明",
        summary = "全部音源默认展示，可按状态、启用状态、来源站点筛选。右上角菜单可测试音源。\n\n长按任一音源进入管理模式，展示全部音源的使用优先级。点击选择音源后可批量测试、启用、停用或删除；长按拖动可调整使用顺序。首个已启用音源作为首选音源。\n\n可用性测试只检查样本歌曲的搜索和播放地址；一次失败不代表永久不可用。") {
        GlassDialogButton(onClick = { showHelp = false }, modifier = Modifier.fillMaxWidth(), role = GlassDialogButtonRole.Normal) {
            Text("知道了", style = MiuixTheme.textStyles.button)
        }
    }
    SourceImportDialog(
        show = showImport, busy = importing, backdrop = popupBackdrop, onDismiss = { showImport = false },
        onLoad = { raw ->
            val urls = raw.split(SourceUrlSeparator).filter { it.isNotBlank() }
            if (urls.isEmpty()) toast("请输入仓库地址") else scope.launch {
                importing = true
                val tally = ImportTally()
                try {
                    val deadline = System.currentTimeMillis() + SourceImportBudgetMs
                    for (url in urls) {
                        if (System.currentTimeMillis() >= deadline) { tally.fail(); continue }
                        try {
                            if (withTimeoutOrNull(SourceImportItemTimeoutMs) { importSource(url, tally) } != true) tally.fail()
                        } catch (error: Throwable) {
                            if (error is kotlinx.coroutines.CancellationException) throw error
                            tally.fail()
                        }
                    }
                    if (tally.installed > 0) {
                        showImport = false
                        toast("已导入 ${tally.installed} 个音源" + if (tally.failed > 0) "，${tally.failed} 个导入失败" else "")
                        StreamApi.invalidateAutoOrder(); MusicFreeRuntime.reloadAll()
                    } else toast("未找到可用音源")
                } finally { importing = false }
            }
        },
    )
}


private enum class SourceOptionsSection { PLAYLIST, PLAYBACK }

@Composable
private fun SourceOptionsDialog(
    section: SourceOptionsSection?, settings: MusicSettings, backdrop: Backdrop?, onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var previousSection by remember { mutableStateOf(SourceOptionsSection.PLAYLIST) }
    LaunchedEffect(section) { if (section != null) previousSection = section }
    val shownSection = section ?: previousSection
    GlassDialog(
        show = section != null, onDismissRequest = onDismiss, backdrop = backdrop,
        material = glassSurfaceMaterial(),
        title = if (shownSection == SourceOptionsSection.PLAYLIST) "歌单偏好" else "播放设置",
    ) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            if (shownSection == SourceOptionsSection.PLAYLIST) {
                SettingsSection(title = "歌单偏好") {
                    SwitchPreference(
                        title = "启用偏好",
                        summary = "对部分音源可能无效",
                        checked = settings.playlistPreferenceEnabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            MusicLibrary.setPlaylistPreferenceEnabled(it)
                        },
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (settings.playlistPreferenceEnabled) 1f else PreferenceDisabledAlpha),
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                        ) {
                            val columns = if (maxWidth >= PreferenceTileMinWidth * 6 + PreferenceTileGap * 5) 6 else 3
                            val tileWidth = (maxWidth - PreferenceTileGap * (columns - 1)) / columns.toFloat()
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(PreferenceTileGap),
                            ) {
                                MusicSettings.PLAYLIST_PREFERENCES.indices
                                    .chunked(columns)
                                    .forEach { indices ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(PreferenceTileGap),
                                        ) {
                                            indices.forEach { index ->
                                                val name = MusicSettings.PLAYLIST_PREFERENCES[index]
                                                PreferenceTile(
                                                    title = name,
                                                    selected = name in settings.playlistPreferences,
                                                    enabled = settings.playlistPreferenceEnabled,
                                                    modifier = Modifier.width(tileWidth),
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                        val next = if (name in settings.playlistPreferences) {
                                                            settings.playlistPreferences - name
                                                        } else {
                                                            settings.playlistPreferences + name
                                                        }
                                                        MusicLibrary.setPlaylistPreferences(next)
                                                    },
                                                )
                                            }
                                        }
                                    }
                            }
                        }
                    }
                }
            } else {
                SettingsSection(title = "更多选项") {
                    val waitOptions = MusicSettings.BUFFER_WAIT_OPTIONS
                    SliderPreference(
                        title = "缓冲等待时间",
                        value = waitOptions.indexOf(settings.bufferWaitSeconds)
                            .coerceAtLeast(0)
                            .toFloat(),
                        onValueChange = { index ->
                            val target = waitOptions[index.toInt().coerceIn(waitOptions.indices)]
                            if (target != settings.bufferWaitSeconds) {
                                MusicLibrary.setBufferWaitSeconds(target)
                            }
                        },
                        valueText = "${settings.bufferWaitSeconds} 秒",
                        valueRange = 0f..(waitOptions.lastIndex).toFloat(),
                        steps = (waitOptions.size - 2).coerceAtLeast(0),
                        keyPoints = waitOptions.indices.map { it.toFloat() },
                        showKeyPoints = true,
                    )
                    SwitchPreference(
                        title = "显示音源标签",
                        checked = settings.showSourceTags,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            MusicLibrary.setShowSourceTags(it)
                        },
                    )
                    SwitchPreference(
                        title = "播放失败时尝试更换音源",
                        checked = settings.fallbackSourceOnFailure,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            MusicLibrary.setFallbackSourceOnFailure(it)
                        },
                    )
                    SwitchPreference(
                        title = "自动跳过30秒音频",
                        checked = settings.skipShortPreview,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            MusicLibrary.setSkipShortPreview(it)
                        },
                    )
                }
            }
        }
        GlassDialogButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), role = GlassDialogButtonRole.Normal) {
            Text("完成", style = MiuixTheme.textStyles.button)
        }
    }
}

@Composable
private fun PreferenceTile(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.aspectRatio(2f),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.primary else colors.secondaryContainer,
        contentColor = if (selected) colors.onPrimary else colors.onSecondaryContainer,
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.subtitle,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SourceImportDialog(
    show: Boolean,
    busy: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onLoad: (String) -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var link by remember { mutableStateOf("") }
    var imeEnabled by remember { mutableStateOf(true) }
    val fieldHandle = rememberNativeTextFieldHandle()
    LaunchedEffect(show) {
        if (show) {
            link = ""
            imeEnabled = true
        }
    }

    AutoFocusImeEffect(fieldHandle, show && !busy && imeEnabled)

    val hideIme: () -> Unit = {
        imeEnabled = false
        fieldHandle.hideIme()
        keyboard?.hide()
        focusManager.clearFocus()
    }
    val dismiss: () -> Unit = {
        hideIme()
        onDismiss()
    }

    GlassDialog(
        title = "获取音源",
        show = show,
        onDismissRequest = { if (!busy) dismiss() },
        backdrop = backdrop?.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DialogTextField(
                value = link,
                onValueChange = { link = it },
                hint = "在这里输入 MusicFree 音源链接...",
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = scheme.onSurface,
                ),
                handle = fieldHandle,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        dismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                TextButton(
                    text = "获取",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        hideIme()
                        onLoad(link.trim())
                    },
                    modifier = Modifier.weight(1f),
                    enabled = link.isNotBlank() && !busy,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }

        LoadingDialog(show = busy, text = "正在导入音源......")
    }
}

@Composable
private fun RenameSourceDialog(
    show: Boolean,
    initialName: String,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    onDismissFinished: (() -> Unit)?,
    onConfirm: (String) -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var name by remember { mutableStateOf("") }
    var imeEnabled by remember { mutableStateOf(true) }
    val fieldHandle = rememberNativeTextFieldHandle()
    LaunchedEffect(show, initialName) {
        if (show) {
            name = initialName
            imeEnabled = true
        }
    }

    AutoFocusImeEffect(fieldHandle, show && imeEnabled)

    val hideIme: () -> Unit = {
        imeEnabled = false
        fieldHandle.hideIme()
        keyboard?.hide()
        focusManager.clearFocus()
    }

    GlassDialog(
        title = "自定义名称",
        show = show,
        onDismissRequest = {
            hideIme()
            onDismiss()
        },
        onDismissFinished = onDismissFinished,
        backdrop = backdrop?.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            DialogTextField(
                value = name,
                onValueChange = { name = it },
                hint = "请输入音源名称",
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = scheme.onSurface,
                ),
                handle = fieldHandle,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        hideIme()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) {
                    Text("取消", style = MiuixTheme.textStyles.button)
                }
                TextButton(
                    text = "确定",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        hideIme()
                        onConfirm(name.trim())
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

private class ImportTally {
    var installed = 0
        private set
    var failed = 0
        private set

    fun pass() {
        installed++
    }

    fun fail() {
        failed++
    }
}

private val PreferenceDisabledAlpha = 0.35f
private val PreferenceTileGap = 8.dp
private val PreferenceTileMinWidth = 92.dp

private const val SourceImportItemTimeoutMs = 90_000L
private const val SourceImportBudgetMs = 150_000L
private const val SourceImportConcurrency = 8

private suspend fun importSource(url: String, tally: ImportTally): Boolean {
    val body = MusicFreeRuntime.fetchScript(url) ?: return false
    return withContext(Dispatchers.IO) { parseAndInstallRepository(body, url, tally) }
}

private suspend fun parseAndInstallRepository(
    body: String,
    srcUrl: String,
    tally: ImportTally,
    fallbackName: String = "",
): Boolean {
    val text = body.trim()
    if (text.isEmpty()) return false
    if (text.startsWith("<")) return false
    if (text.startsWith("[")) {
        val arr = runCatching { org.json.JSONArray(text) }.getOrNull() ?: return false
        installFromArray(arr, tally)
        return true
    }
    if (text.startsWith("{")) {
        val root = runCatching { org.json.JSONObject(text) }.getOrNull()
        if (root != null) {
            val before = tally.installed + tally.failed
            val keys = listOf("plugins", "sites", "sources", "data")
            for (key in keys) {
                val arr = root.optJSONArray(key) ?: continue
                installFromArray(arr, tally)
            }
            root.optJSONObject("musicfree")?.optJSONArray("plugins")?.let { installFromArray(it, tally) }
            if (tally.installed + tally.failed > before || root.has("plugins")) return true
        }
    }
    val static = MusicFreeRuntime.parseMeta(text)
    val meta = if (static.name.isBlank()) MusicFreeRuntime.probeMeta(text) else static
    val name = meta?.name?.trim().orEmpty()
        .ifBlank { fallbackName }
        .ifBlank { pluginNameFromUrl(srcUrl) }
        .ifBlank { "自定义音源" }
    val sourceUrl = srcUrl.ifBlank { meta?.srcUrl.orEmpty() }
    if (MusicFreePluginStore.install(
            "repo_plugin",
            text,
            sourceUrl,
            displayName = name,
            meta = meta,
            seed = sourceUrl.ifBlank { fallbackName },
        ) != null
    ) {
        tally.pass()
    } else {
        tally.fail()
    }
    return true
}

private val SourceUrlSeparator = Regex("\\s+")

private fun sourceFileName(context: Context, uri: Uri): String {
    val queried = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    return queried?.trim().orEmpty().ifBlank {
        uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':').orEmpty()
    }
}

private fun pluginNameFromUrl(url: String): String {
    val path = url.substringBefore('#').substringBefore('?').trimEnd('/')
    val last = path.substringAfterLast('/')
    if (last.isBlank()) return ""
    val decoded = runCatching { java.net.URLDecoder.decode(last, "UTF-8") }.getOrDefault(last)
    return decoded.removeSuffix(".js").substringBefore('_').trim()
}

private suspend fun installFromArray(arr: org.json.JSONArray, tally: ImportTally) {
    val items = ArrayList<org.json.JSONObject>()
    for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i)
        if (item == null) {
            tally.fail()
            continue
        }
        if (itemUrl(item).isBlank()) {
            tally.fail()
            continue
        }
        items += item
    }
    if (items.isEmpty()) return
    val gate = Semaphore(SourceImportConcurrency)
    val codes = coroutineScope {
        items.map { item ->
            async(Dispatchers.IO) { gate.withPermit { fetchScriptWithRetry(itemUrl(item)) } }
        }.awaitAll()
    }
    for ((index, item) in items.withIndex()) {
        val code = codes[index]
        if (code == null) {
            tally.fail()
            continue
        }
        val url = itemUrl(item)
        val id = item.optString("name").ifBlank { item.optString("platform") }
        val displayName = id
        val indexVersion = item.optString("version").trim()
        val probed = if (displayName.isBlank() || indexVersion.isBlank()) {
            MusicFreeRuntime.probeMeta(code)
        } else {
            null
        }
        val meta = MusicFreePluginStore.Meta(
            name = displayName.ifBlank { probed?.name.orEmpty() },
            version = indexVersion.ifBlank { probed?.version.orEmpty() },
            author = probed?.author.orEmpty(),
            srcUrl = url,
            searchTypes = probed?.searchTypes.orEmpty(),
        )
        if (MusicFreePluginStore.install(id, code, url, displayName, meta) != null) {
            tally.pass()
        } else {
            tally.fail()
        }
    }
}

private fun itemUrl(item: org.json.JSONObject): String =
    item.optString("url").ifBlank { item.optString("srcUrl") }.trim()

private suspend fun fetchScriptWithRetry(url: String): String? =
    MusicFreeRuntime.fetchScript(url) ?: MusicFreeRuntime.fetchScript(url)
