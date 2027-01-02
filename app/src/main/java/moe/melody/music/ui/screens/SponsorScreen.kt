package moe.melody.music.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.melody.music.R
import moe.melody.music.ui.components.HyperSheet
import moe.melody.music.ui.components.SheetHeader
import moe.melody.music.ui.effects.glass.AuroraBackground
import moe.melody.music.ui.utils.horizontalContentPadding
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val SponsorUrl = "https://afdian.com/a/ahong56"

private enum class SponsorPayment(val title: String, val image: Int, val aspectRatio: Float) {
    WeChat("微信", R.drawable.sponsor_wechat, 1f),
}

@Composable
fun SponsorScreen(onBack: () -> Unit, backdrop: LayerBackdrop) {
    val context = LocalContext.current
    val scheme = MiuixTheme.colorScheme
    val horizontalPadding = horizontalContentPadding()
    val auroraBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerSpace = if (headerHeightPx > 0) {
        with(density) { headerHeightPx.toDp() }
    } else {
        284.dp
    }
    val collapseSpace = headerSpace + 126.dp
    val scrollProgress by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val spacer = info.visibleItemsInfo.firstOrNull { it.key == "sponsor-header" }
            if (spacer != null && spacer.size > 0) {
                (-spacer.offset.toFloat() / spacer.size).coerceIn(0f, 1f)
            } else {
                val passed = info.visibleItemsInfo.lastOrNull()?.index ?: listState.firstVisibleItemIndex
                if (passed > 1) 1f else 0f
            }
        }
    }
    val scope = rememberCoroutineScope()
    var payment by remember { mutableStateOf<SponsorPayment?>(null) }
    var showPayment by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    DetailPage(
        title = "赞助",
        compactTitle = true,
        autoHideTitle = true,
        onBack = onBack,
        backdrop = backdrop,
        hideWallpaper = true,
        activeBackdrop = auroraBackdrop,
        listState = listState,
        header = {},
        background = {
            Box(Modifier.fillMaxSize().layerBackdrop(auroraBackdrop)) {
                AuroraBackground(modifier = Modifier.fillMaxSize())
            }
        },
        overlay = {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .onSizeChanged { headerHeightPx = it.height }
                    .padding(top = 92.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(88.dp).graphicsLayer {
                        val iconProgress = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                        alpha = 1f - iconProgress
                        scaleX = 1f - iconProgress * 0.05f
                        scaleY = 1f - iconProgress * 0.05f
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    AboutLogoIcon(backdrop = auroraBackdrop, modifier = Modifier.size(82.dp))
                }
                AboutLogoTitle(
                    text = "Melody",
                    backdrop = auroraBackdrop,
                    modifier = Modifier.padding(top = 12.dp, bottom = 5.dp).graphicsLayer {
                        val titleProgress = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                        alpha = 1f - titleProgress
                        scaleX = 1f - titleProgress * 0.05f
                        scaleY = 1f - titleProgress * 0.05f
                    },
                )
                Text(
                    text = "让音乐继续陪伴\n感谢你支持项目的持续开发与维护",
                    fontSize = 14.sp,
                    color = scheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .graphicsLayer {
                            val summaryProgress = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                            alpha = 1f - summaryProgress
                            scaleX = 1f - summaryProgress * 0.05f
                            scaleY = 1f - summaryProgress * 0.05f
                        },
                )
            }
        },
        list = {
            item(key = "sponsor-header") { Spacer(Modifier.height(collapseSpace)) }
            item(key = "sponsor-methods") {
                Box(Modifier.padding(horizontal = horizontalPadding)) {
                    AboutSection(title = "赞助方式", backdrop = auroraBackdrop) {
                        ArrowPreference(
                            title = "爱发电",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SponsorUrl)))
                                }.onFailure {
                                    Toast.makeText(context, "无法打开爱发电，请稍后重试", Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                        SponsorPayment.entries.forEach { method ->
                            ArrowPreference(
                                title = method.title,
                                onClick = {
                                    payment = method
                                    showPayment = true
                                },
                            )
                        }
                    }
                }
            }
            item(key = "sponsor-thanks") {
                Text(
                    text = "赞助完全自愿，不影响 App 的正常使用。\n感谢每一份支持。",
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 28.dp, bottom = 16.dp),
                    style = MiuixTheme.textStyles.subtitle,
                    color = scheme.onBackgroundVariant,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )

    HyperSheet(
        visible = showPayment,
        onDismiss = { showPayment = false },
        onDismissFinished = { payment = null },
        backdrop = backdrop,
        bodyScroll = true,
    ) {
        payment?.let { method ->
            SheetHeader("${method.title}赞赏码", standardTitle = true)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(method.image),
                    contentDescription = "${method.title}赞赏码",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth()
                        .aspectRatio(method.aspectRatio)
                        .background(Color.White, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                )
                Text(
                    text = "保存赞赏码后，在${method.title}中打开扫一扫，从相册选择图片。",
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 14.sp,
                    color = scheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        saving = true
                        scope.launch {
                            try {
                                val saved = saveSponsorCode(context, method)
                                Toast.makeText(
                                    context,
                                    if (saved) "已保存${method.title}赞赏码到相册" else "保存失败，请重试",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) {
                    Text(text = if (saving) "保存中…" else "保存到相册", color = scheme.onPrimary)
                }
            }
        }
    }
}

private suspend fun saveSponsorCode(context: Context, payment: SponsorPayment): Boolean =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var uri: Uri? = null
        var saved = false
        try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Melody-${payment.title}-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Melody")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val target = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            uri = target
            context.resources.openRawResource(payment.image).use { input ->
                val output = resolver.openOutputStream(target) ?: return@withContext false
                output.use { input.copyTo(it) }
            }
            saved = resolver.update(
                target,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null,
            ) > 0
            saved
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        } finally {
            if (!saved) uri?.let { target ->
                val _ = runCatching { resolver.delete(target, null, null) }
            }
        }
    }
