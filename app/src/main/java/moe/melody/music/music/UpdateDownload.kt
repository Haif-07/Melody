package moe.melody.music.music

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal data class UpdateDownloadState(
    val info: UpdateInfo? = null,
    val downloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val uri: Uri? = null,
    val error: String? = null,
) {
    val progress: Float?
        get() = when {
            uri != null -> 1f
            totalBytes > 0L -> (downloadedBytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 0.99f)
            else -> null
        }
}

/** One update task shared by the page and its foreground notification. */
internal object UpdateDownload {
    const val ACTION_OPEN_UPDATES = "moe.melody.music.action.OPEN_UPDATES"
    private val mutableState = MutableStateFlow(UpdateDownloadState())
    val state: StateFlow<UpdateDownloadState> = mutableState

    fun start(context: Context, info: UpdateInfo) {
        if (state.value.downloading || info.downloadUrl.isBlank()) return
        mutableState.value = UpdateDownloadState(info = info, downloading = true, totalBytes = info.apkSizeBytes)
        try {
            ContextCompat.startForegroundService(context, Intent(context, UpdateDownloadService::class.java))
        } catch (_: Exception) {
            failed("无法启动更新下载，请重试")
        }
    }

    fun progress(downloaded: Long, total: Long) {
        mutableState.update {
            if (it.downloading) it.copy(downloadedBytes = downloaded, totalBytes = total) else it
        }
    }

    fun completed(uri: Uri) {
        mutableState.update { it.copy(downloading = false, uri = uri, error = null) }
    }

    fun failed(message: String) {
        mutableState.update { it.copy(downloading = false, uri = null, error = message) }
    }

    fun clearFinished() {
        mutableState.update { if (it.downloading) it else UpdateDownloadState() }
    }

    fun installIntent(uri: Uri): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun install(context: Context, uri: Uri) {
        if (context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(installIntent(uri))
        } else {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }
}
