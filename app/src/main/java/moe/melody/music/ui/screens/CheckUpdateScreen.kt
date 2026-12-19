package moe.melody.music.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import moe.melody.music.ui.components.MelodyLogo
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.sqrt
import moe.melody.music.music.LocalRailContentInset
import moe.melody.music.music.UpdateCheckResult
import moe.melody.music.music.UpdateChecker
import moe.melody.music.music.UpdateDownload
import moe.melody.music.music.UpdateInfo
import moe.melody.music.ui.components.GlassMenuOption
import moe.melody.music.ui.components.GlassMenuSection
import moe.melody.music.ui.components.GlassMenuSectionsPopup
import moe.melody.music.ui.components.GlassTopBarBandDefaults
import moe.melody.music.ui.components.GlassTopBarBandHost
import moe.melody.music.ui.components.StableTopAppBarInset
import moe.melody.music.ui.components.stableTopAppBarHorizontalInsets
import moe.melody.music.ui.components.TopBarIcon
import moe.melody.music.ui.components.MarkdownText
import moe.melody.music.ui.effects.glass.AuroraBackground
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.utils.isAppDarkTheme
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun CheckUpdateScreen(
    onBack: () -> Unit,
    backdrop: LayerBackdrop,
) {
    val context = LocalContext.current
    val scheme = MiuixTheme.colorScheme
    val versionName = remember(context) { UpdateChecker.currentVersion(context) }
    val scrollBehavior = MiuixScrollBehavior()
    val cutoutPadding = WindowInsets.displayCutout.asPaddingValues()
    val contentStart = 24.dp + LocalRailContentInset.current() +
        cutoutPadding.calculateStartPadding(LayoutDirection.Ltr)
    val contentEnd = 24.dp + cutoutPadding.calculateEndPadding(LayoutDirection.Ltr)
    val haptic = LocalHapticFeedback.current
    val moreAnchor = rememberGlassPopupAnchor()
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var includePrerelease by remember { mutableStateOf(UpdateChecker.includePrerelease(context)) }
    var startupPromptEnabled by remember { mutableStateOf(UpdateChecker.startupPromptEnabled(context)) }
    val flowTest = remember(context) { UpdateChecker.isFlowTest(context) }
    var simulateUpdate by remember { mutableStateOf(UpdateChecker.simulateUpdate(context)) }

    val popupSourceBackdrop = rememberLayerBackdrop()

    var checking by remember { mutableStateOf(true) }
    var result by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var lastInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    val downloadState by UpdateDownload.state.collectAsState()
    val downloading = downloadState.downloading
    val progress = downloadState.progress
    var pendingDownload by remember { mutableStateOf<UpdateInfo?>(null) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingDownload?.let { UpdateDownload.start(context, it) }
        pendingDownload = null
    }

    var checkRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(versionName, includePrerelease, checkRequest, simulateUpdate) {
        checking = true
        result = null
        val checked = UpdateChecker.check(versionName, includePrerelease, simulateUpdate)
        if (checked is UpdateCheckResult.Available) lastInfo = checked.info
        result = checked
        checking = false
        if (checked is UpdateCheckResult.Failed) {
            Toast.makeText(context, "检查更新失败", Toast.LENGTH_SHORT).show()
        }
    }

    val available = result as? UpdateCheckResult.Available
        ?: downloadState.info?.let { UpdateCheckResult.Available(it) }
    val displayedInfo = available?.info ?: lastInfo
    val titleAlpha by animateFloatAsState(
        targetValue = if (available != null) 1f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "updateTitleAlpha",
    )

    val transition by animateFloatAsState(
        targetValue = if (available != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 32.31f / (2f * sqrt(322.2f)),
            stiffness = 322.2f,
        ),
        label = "updateTransition",
    )

    fun installUpdate() {
        downloadState.uri?.let { uri ->
            runCatching { UpdateDownload.install(context, uri) }.onFailure {
                Toast.makeText(context, "无法打开安装程序，请从下载目录安装", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(downloadState.error) {
        downloadState.error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    fun downloadUpdate(info: UpdateInfo) {
        if (downloading) return
        if (!flowTest && downloadState.uri != null && downloadState.info?.downloadUrl == info.downloadUrl) {
            installUpdate()
            return
        }
        if (info.downloadUrl.isBlank()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingDownload = info
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else UpdateDownload.start(context, info)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(popupSourceBackdrop),
    ) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(scheme.surface),
    )
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout),
        containerColor = scheme.surface,
        topBar = {
            GlassTopBarBandHost(
                backdrop = backdrop,
                advanced = LocalAdvancedMaterialEnabled.current,
                strength = { 1f },
            ) {
                StableTopAppBarInset {
                GlassTopAppBar(
                    title = if (available != null) "发现新版本" else "",
                    largeTitle = if (available != null) "发现新版本" else "",
                    contentModifier = Modifier
                        .stableTopAppBarHorizontalInsets()
                        .padding(start = LocalRailContentInset.current()),
                    subtitle = "",
                    expandable = true,
                    defaultWindowInsetsPadding = false,
                    isContentScrolled = false,
                    scrollBehavior = scrollBehavior,
                    backdrop = backdrop,
                    progressiveBlur = false,
                    bandBrush = GlassTopBarBandDefaults.TransparentBrush,
                    bandOverhang = 0.dp,
                    titleAlpha = { titleAlpha },
                    navigationIcon = {
                        GlassIconButton(onClick = onBack) {
                        TopBarIcon(
                            symbol = MiuixIcons.Symbol.ChevronBackward,
                            contentDescription = null,
                            tint = scheme.onSurface,
                        )
                        }
                    },
                    actions = {
                        GlassIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                moreMenuExpanded = !moreMenuExpanded
                            },
                            modifier = Modifier.glassPopupAnchor(
                                anchor = moreAnchor,
                                cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                floating = true,
                            ),
                        ) {
                            TopBarIcon(
                                symbol = MiuixIcons.Symbol.More,
                                contentDescription = null,
                                modifier = Modifier.glassPopupAnchorContent(moreAnchor),
                                tint = scheme.onSurface,
                            )
                        }
                    },
                )
                }
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            val areaWidth = maxWidth

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = contentStart, end = contentEnd)
                    .graphicsLayer { translationX = -areaWidth.toPx() * transition },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    MelodyLogo(
                        modifier = Modifier.size(82.dp),
                        colorFilter = ColorFilter.tint(scheme.onBackground),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Melody",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "版本 $versionName" + if (flowTest) " · 更新测试版" else "",
                        fontSize = 14.sp,
                        color = scheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            checking -> "正在检查更新…"
                            result is UpdateCheckResult.Failed -> "检查失败，请重试"
                            result is UpdateCheckResult.UpToDate -> "已经是最新版本"
                            result is UpdateCheckResult.Available -> "发现新版本"
                            else -> "点击下方检查更新"
                        },
                        fontSize = 14.sp,
                        color = scheme.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = { checkRequest++ },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = !checking,
                    colors = ButtonDefaults.buttonColors(),
                ) {
                    Text(text = "检查更新")
                }
                Spacer(Modifier.height(16.dp))
            }

            displayedInfo?.let { info ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = contentStart, end = contentEnd)
                        .graphicsLayer { translationX = areaWidth.toPx() * (1f - transition) },
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        UpdateCard(info = info)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { downloadUpdate(info) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        enabled = !downloading,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text(
                            text = when {
                                downloading && progress != null -> "下载更新 ${(progress * 100).toInt()}%"
                                downloading -> "正在下载更新…"
                                flowTest && downloadState.uri != null -> "重新测试下载"
                                flowTest -> "开始测试下载"
                                downloadState.uri != null && downloadState.info?.downloadUrl == info.downloadUrl -> "安装更新"
                                downloadState.error != null -> "重新下载更新"
                                else -> "下载更新"
                            },
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
    }

    GlassMenuSectionsPopup(
        expanded = moreMenuExpanded,
        anchor = moreAnchor,
        anchorContent = {
            TopBarIcon(
                symbol = MiuixIcons.Symbol.More,
                contentDescription = null,
                tint = scheme.onSurface,
            )
        },

        backdrop = popupSourceBackdrop,
        onDismiss = { moreMenuExpanded = false },
        sections = listOf(
            GlassMenuSection(
                options = listOfNotNull(
                    if (flowTest) GlassMenuOption(
                        label = "模拟有更新（测试）",
                        selected = simulateUpdate,
                    ) {
                        if (!downloading) {
                            simulateUpdate = !simulateUpdate
                            UpdateChecker.setSimulateUpdate(context, simulateUpdate)
                            UpdateDownload.clearFinished()
                            lastInfo = null
                        }
                    } else null,
                    GlassMenuOption(
                        label = "启动时提醒更新",
                        selected = startupPromptEnabled,
                    ) {
                        startupPromptEnabled = !startupPromptEnabled
                        UpdateChecker.setStartupPromptEnabled(context, startupPromptEnabled)
                    },
                    GlassMenuOption(
                        label = "获取测试版更新",
                        selected = includePrerelease,
                    ) {
                        val next = !includePrerelease
                        includePrerelease = next
                        UpdateChecker.setIncludePrerelease(context, next)
                    },
                ),
            ),
        ),
    )
}

@Composable
private fun UpdateCard(info: UpdateInfo) {
    val scheme = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)

    val cardText = if (isAppDarkTheme()) Color.White else scheme.onSurface
    val advanced = LocalAdvancedMaterialEnabled.current
    val cardBackdrop = rememberLayerBackdrop()
    val logoBlend = rememberCardLogoBlend()
    var showNotes by remember { mutableStateOf(false) }

    val cardMask: @Composable (RoundedCornerShape, List<BlendColorEntry>) -> Modifier =
        { maskShape, blendColors ->
            if (advanced) {
                Modifier.textureBlur(
                    backdrop = cardBackdrop,
                    shape = maskShape,
                    blurRadius = 150f,
                    colors = BlurDefaults.blurColors(blendColors = blendColors),
                    contentBlendMode = BlendMode.DstIn,
                )
            } else {
                Modifier
            }
        }

    Box(
        modifier = Modifier
            .fillMaxWidth()

            .height(516.dp)
            .clip(shape)
            .background(scheme.surface),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(cardBackdrop),
        ) {
            AuroraBackground(
                modifier = Modifier.fillMaxSize(),
                static = true,
                cardStyle = true,

                baseColor = if (isAppDarkTheme()) Color(0xFF352549) else null,
            )
        }
        Crossfade(
            targetState = showNotes,
            animationSpec = tween(240, easing = FastOutSlowInEasing),
            label = "updateCardState",
        ) { notesVisible ->
            if (notesVisible) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                ) {
                    Text(
                        text = "更新日志",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = cardText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    MarkdownText(text = info.notes, color = cardText)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MelodyLogo(
                        modifier = Modifier.size(82.dp)
                            .then(cardMask(RoundedCornerShape(24.dp), logoBlend)),
                        colorFilter = ColorFilter.tint(cardText),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Melody ${info.version}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = cardText,
                        textAlign = TextAlign.Center,

                        modifier = Modifier
                            .fillMaxWidth()
                            .then(cardMask(RoundedCornerShape(16.dp), logoBlend)),
                    )
                    Spacer(Modifier.height(8.dp))
                    val releaseType = if (info.isPrerelease) "测试版" else "正式版"
                    val sizeText = if (info.apkSizeBytes > 0L) {
                        "$releaseType | %.1f MB".format(info.apkSizeBytes / (1024f * 1024f))
                    } else {
                        releaseType
                    }
                    Text(
                        text = sizeText,
                        fontSize = 14.sp,
                        color = cardText.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NotesButton(onClick = { showNotes = true }, tint = cardText)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "点击查看更新日志",
                                fontSize = 14.sp,
                                color = cardText.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesButton(
    onClick: () -> Unit,
    tint: Color,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "notesButtonScale",
    )

    val circleColor = if (isAppDarkTheme()) Color.Black else Color.White
    Box(
        modifier = Modifier
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(circleColor.copy(alpha = 0.5f))
                .blur(12.dp),
        )
        Icon(
            imageVector = MiuixIcons.Symbol.ChevronForward.toImageVector(SymbolWeights.Demibold),
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = tint,
        )
    }
}

@Composable
private fun rememberCardLogoBlend(): List<BlendColorEntry> {
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    return remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }
}
