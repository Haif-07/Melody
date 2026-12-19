package moe.melody.music.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import moe.melody.music.music.UpdateChecker
import moe.melody.music.music.UpdateDownload
import moe.melody.music.music.UpdateInfo
import moe.melody.music.ui.viewmodels.StartupUpdateViewModel
import moe.melody.music.ui.effects.miuix.LocalAdvancedMaterialEnabled
import moe.melody.music.ui.effects.miuix.glassSurfaceMaterial
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun StartupUpdatePrompt(
    backdrop: Backdrop,
    canShow: Boolean,
    onOpenUpdates: () -> Unit,
) {
    val context = LocalContext.current
    val model: StartupUpdateViewModel = viewModel()
    val state by model.state.collectAsState()
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.pendingDownload?.let { UpdateDownload.start(context, it) }
        model.pendingDownload = null
    }
    SideEffect { model.checkOnce(context) }

    fun download(info: UpdateInfo) {
        model.dismiss()
        onOpenUpdates()
        val existing = UpdateDownload.state.value
        if (existing.downloading) return
        if (!UpdateChecker.isFlowTest(context) && existing.uri != null && existing.info?.downloadUrl == info.downloadUrl) {
            runCatching { UpdateDownload.install(context, existing.uri) }.onFailure {
                Toast.makeText(context, "无法打开安装程序，请从更新页重试", Toast.LENGTH_SHORT).show()
            }
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            model.pendingDownload = info
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else UpdateDownload.start(context, info)
    }

    val info = state.info
    val sizeText = info?.apkSizeBytes?.takeIf { it > 0 }?.let { " · %.1f MB".format(it / (1024f * 1024f)) }.orEmpty()
    GlassDialog(
        show = state.visible && canShow && lifecycleState.isAtLeast(Lifecycle.State.RESUMED),
        title = "发现新版本",
        summary = info?.let {
            if (UpdateChecker.isFlowTest(context)) "Melody ${it.version}$sizeText\n测试更新流程：下载真实安装包，完成后不会自动安装。"
            else "Melody ${it.version}$sizeText\n现在下载并更新应用？"
        },
        onDismissRequest = model::dismiss,
        backdrop = backdrop.takeIf { LocalAdvancedMaterialEnabled.current },
        material = glassSurfaceMaterial(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "下载",
                onClick = { info?.let(::download) },
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassDialogButton(
                    onClick = model::dismiss,
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("稍后", style = MiuixTheme.textStyles.button) }
                GlassDialogButton(
                    onClick = {
                        UpdateChecker.setStartupPromptEnabled(context, false)
                        model.dismiss()
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                ) { Text("永不提示", style = MiuixTheme.textStyles.button) }
            }
        }
    }
}
