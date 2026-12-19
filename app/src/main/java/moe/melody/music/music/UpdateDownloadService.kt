package moe.melody.music.music

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.text.format.Formatter
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import moe.melody.music.ui.activities.MainActivity

internal class UpdateDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var downloadJob: Job? = null
    private val notifications by lazy {
        DownloadNotifications(this, CHANNEL_ID, "应用更新", "更新包下载进度与安装提醒")
    }
    private var lastStartId = 0
    private var downloadGeneration = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        if (downloadJob?.isActive == true) return START_NOT_STICKY
        val info = UpdateDownload.state.value.info
        if (intent == null || info == null || !UpdateDownload.state.value.downloading) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        try {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, progressNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } catch (_: Exception) {
            UpdateDownload.failed("无法启动更新下载，请重试")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val generation = ++downloadGeneration
        downloadJob = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val uri = UpdatePackageDownloader.download(
                    this@UpdateDownloadService,
                    info.downloadUrl,
                    info.apkName.ifBlank { "Melody-update.apk" },
                    info.apkSizeBytes,
                ) { downloaded, total ->
                    scope.launch {
                        if (generation == downloadGeneration && UpdateDownload.state.value.downloading) {
                            UpdateDownload.progress(downloaded, total)
                            notifications.post(NOTIFICATION_ID, progressNotification())
                        }
                    }
                }
                if (uri != null) {
                    UpdateDownload.completed(uri)
                } else {
                    UpdateDownload.failed("更新包下载失败，请重试")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (invalid: InvalidUpdatePackageException) {
                UpdateDownload.failed(invalid.message ?: "更新包无效，请重新下载")
            } catch (_: Exception) {
                UpdateDownload.failed("更新包下载失败，请重试")
            } finally {
                if (generation == downloadGeneration) {
                    if (UpdateDownload.state.value.downloading) UpdateDownload.failed("更新下载已中断，请重试")
                    downloadJob = null
                    stopForeground(STOP_FOREGROUND_DETACH)
                    notifications.post(NOTIFICATION_ID, resultNotification())
                    stopSelfResult(lastStartId)
                }
            }
        }
        downloadJob?.start()
        return START_NOT_STICKY
    }

    private fun openUpdatesIntent(): PendingIntent = PendingIntent.getActivity(
        this, NOTIFICATION_ID,
        Intent(this, MainActivity::class.java).setAction(UpdateDownload.ACTION_OPEN_UPDATES)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun builder(): NotificationCompat.Builder = notifications.builder(openUpdatesIntent())
        .setSubText(UpdateDownload.state.value.info?.version)

    private fun progressNotification(): Notification {
        val state = UpdateDownload.state.value
        val percent = state.progress?.let { (it * 100).toInt() }
        val downloaded = Formatter.formatShortFileSize(this, state.downloadedBytes)
        val detail = when {
            percent != null -> "$percent% · $downloaded / ${Formatter.formatShortFileSize(this, state.totalBytes)}"
            state.downloadedBytes > 0L -> "已下载 $downloaded"
            else -> "正在连接下载服务器"
        }
        val builder = builder()
            .setContentTitle("正在下载 Melody 更新")
            .setContentText(detail)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .liveDownloadProgress(notifications.manager, percent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        return builder.build()
    }

    private fun resultNotification(): Notification {
        val state = UpdateDownload.state.value
        val builder = builder().setOngoing(false).setAutoCancel(true)
        if (state.uri != null) {
            val install = PendingIntent.getActivity(
                this, NOTIFICATION_ID + 1, UpdateDownload.installIntent(state.uri),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setContentTitle("Melody 更新下载完成")
                .setContentText("点击安装 ${state.info?.version.orEmpty()}")
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setOngoing(true)
                .setAutoCancel(false)
                .liveDownloadProgress(notifications.manager, 100)
                .setContentIntent(install)
                .addAction(0, "安装更新", install)
            if (Build.VERSION.SDK_INT >= 36) builder.setShortCriticalText("下载完成")
        } else {
            builder.setContentTitle("Melody 更新下载失败")
                .setContentText(state.error ?: "点击返回更新页重试")
        }
        return builder.build()
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        UpdateDownload.failed("更新下载超时，请重试")
        downloadGeneration++
        downloadJob?.cancel()
        downloadJob = null
        stopForeground(STOP_FOREGROUND_DETACH)
        notifications.post(NOTIFICATION_ID, resultNotification())
        stopSelf(startId)
    }

    override fun onDestroy() {
        downloadGeneration++
        if (downloadJob != null && UpdateDownload.state.value.downloading) {
            UpdateDownload.failed("更新下载已中断，请重试")
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val CHANNEL_ID = DownloadNotifications.UPDATE_CHANNEL_ID
        const val NOTIFICATION_ID = 20261219
    }
}
