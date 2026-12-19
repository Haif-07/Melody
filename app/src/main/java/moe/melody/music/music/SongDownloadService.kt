package moe.melody.music.music

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.IBinder
import android.text.format.Formatter
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import moe.melody.music.ui.activities.MainActivity
import org.json.JSONObject

internal class SongDownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val queue = ArrayDeque<Song>()
    private val progress = MutableStateFlow(Downloader.Progress())
    private val notifications by lazy {
        DownloadNotifications(this, CHANNEL_ID, "歌曲下载", "歌曲下载进度与完成提醒")
    }
    private var workerGeneration = 0
    private var currentSong: Song? = null
    private var worker: Job? = null
    private var lastStartId = 0
    private var foregroundStarted = false

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            progress.collect { if (currentSong != null) postProgress() }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val song = intent?.getStringExtra(EXTRA_SONG)?.let { raw ->
            runCatching { songFromJson(JSONObject(raw)) }.getOrNull()
        }?.takeIf { it.id.isNotBlank() }
        if (song == null) {
            if (worker?.isActive != true) stopSelf(startId)
            return START_NOT_STICKY
        }
        if (currentSong?.downloadKey == song.downloadKey || queue.any { it.downloadKey == song.downloadKey }) {
            Toast.makeText(this, "这首歌曲已在下载队列中", Toast.LENGTH_SHORT).show()
            return START_NOT_STICKY
        }
        queue.addLast(song)
        if (!foregroundStarted) {
            try {
                ServiceCompat.startForeground(
                    this, PROGRESS_ID, progressNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
                foregroundStarted = true
            } catch (_: Exception) {
                queue.clear()
                postResult(song, Downloader.Result.Failure("无法启动歌曲下载，请重试"))
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
        if (worker?.isActive == true) {
            postProgress()
        } else {
            val generation = ++workerGeneration
            worker = scope.launch(start = CoroutineStart.LAZY) {
                try {
                    while (queue.isNotEmpty()) {
                        val next = queue.removeFirst()
                        currentSong = next
                        progress.value = Downloader.Progress()
                        postProgress()
                        val result = try {
                            Downloader.download(this@SongDownloadService, next) { update ->
                                scope.launch {
                                    if (generation == workerGeneration && currentSong?.downloadKey == next.downloadKey) {
                                        progress.value = update
                                    }
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            Downloader.Result.Failure("下载失败，请重试")
                        }
                        postResult(next, result)
                        currentSong = null
                    }
                } finally {
                    if (generation == workerGeneration) {
                        currentSong = null
                        worker = null
                        stopDownloadForeground()
                        stopSelfResult(lastStartId)
                    }
                }
            }
            worker?.start()
        }
        return START_NOT_STICKY
    }

    private fun openLibraryIntent(): PendingIntent = PendingIntent.getActivity(
        this, PROGRESS_ID,
        Intent(this, MainActivity::class.java).setAction(ACTION_OPEN_LOCAL_SONGS)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun builder(): NotificationCompat.Builder = notifications.builder(openLibraryIntent())

    private fun progressNotification(): Notification {
        val song = currentSong ?: queue.firstOrNull()
        val state = if (currentSong == null) Downloader.Progress() else progress.value
        val percent = state.percent.takeIf { state.stage == Downloader.Stage.DOWNLOADING }
        val downloaded = Formatter.formatShortFileSize(this, state.downloadedBytes)
        val detail = when (state.stage) {
            Downloader.Stage.CONNECTING -> "正在获取下载地址"
            Downloader.Stage.SAVING -> "正在写入歌曲信息并保存"
            Downloader.Stage.DOWNLOADING -> if (percent != null) {
                "$percent% · $downloaded / ${Formatter.formatShortFileSize(this, state.totalBytes)}"
            } else {
                "已下载 $downloaded"
            }
        }
        val status = when (state.stage) {
            Downloader.Stage.CONNECTING -> "准备中"
            Downloader.Stage.SAVING -> "保存中"
            Downloader.Stage.DOWNLOADING -> "下载中"
        }
        val waiting = queue.size - if (currentSong == null && queue.isNotEmpty()) 1 else 0
        return builder()
            .setContentTitle(song?.name ?: "歌曲下载")
            .setContentText(detail)
            .setSubText(if (waiting > 0) "歌曲下载 · $waiting 首等待" else "歌曲下载")
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .liveDownloadProgress(notifications.manager, percent, status)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun postProgress() = notifications.post(PROGRESS_ID, progressNotification())

    private fun postResult(song: Song, result: Downloader.Result) {
        val builder = builder().setOngoing(false).setAutoCancel(true)
        val message = when (result) {
            is Downloader.Result.Success -> {
                builder.setContentTitle("${song.name} · 下载完成")
                    .setContentText(result.path)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(result.path))
                "下载完成"
            }
            is Downloader.Result.Failure -> {
                val retry = PendingIntent.getForegroundService(
                    this, RESULT_ID,
                    downloadIntent(this, song).setData(Uri.Builder()
                        .scheme("melody").authority("song-download").appendPath(song.downloadKey).build()),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.setContentTitle("${song.name} · 下载失败")
                    .setContentText(result.message)
                    .addAction(0, "重试", retry)
                result.message
            }
        }
        notifications.post(RESULT_ID, builder.build())
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun stopDownloadForeground() {
        if (!foregroundStarted) return
        foregroundStarted = false
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        currentSong?.let { postResult(it, Downloader.Result.Failure("下载超时，请重试")) }
        queue.clear()
        workerGeneration++
        worker?.cancel()
        worker = null
        currentSong = null
        stopDownloadForeground()
        stopSelf(startId)
    }

    override fun onDestroy() {
        workerGeneration++
        queue.clear()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_OPEN_LOCAL_SONGS = "moe.melody.music.action.OPEN_LOCAL_SONGS"
        private const val EXTRA_SONG = "song"
        private const val CHANNEL_ID = DownloadNotifications.SONG_CHANNEL_ID
        private const val PROGRESS_ID = 20261220
        private const val RESULT_ID = 20261221
        private val Song.downloadKey: String get() = "$source\u0000$id"

        private fun downloadIntent(context: Context, song: Song): Intent =
            Intent(context, SongDownloadService::class.java).putExtra(EXTRA_SONG, song.toJson().toString())

        fun enqueue(context: Context, song: Song): Boolean = try {
            ContextCompat.startForegroundService(context, downloadIntent(context, song))
            true
        } catch (_: Exception) {
            false
        }
    }
}
