package moe.melody.music.music

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import moe.melody.music.R

/** Shared channel, permission handling and presentation for both download services. */
internal class DownloadNotifications(
    private val context: Context,
    private val channelId: String,
    channelName: String,
    description: String,
) {
    companion object {
        const val SONG_CHANNEL_ID = "song_download"
        const val UPDATE_CHANNEL_ID = "app_update_download"
    }

    val manager: NotificationManagerCompat = NotificationManagerCompat.from(context)

    init {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT).apply {
                this.description = description
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
    }

    fun builder(contentIntent: PendingIntent): NotificationCompat.Builder =
        NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_melody)
            .setContentIntent(contentIntent)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setColorized(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

    fun post(id: Int, notification: Notification) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        try {
            manager.notify(id, notification)
        } catch (_: SecurityException) {
            // A permission change must not interrupt the file transfer.
        }
    }
}

internal fun NotificationCompat.Builder.liveDownloadProgress(
    notifications: NotificationManagerCompat,
    percent: Int?,
    status: String = "下载中",
): NotificationCompat.Builder = apply {
    setProgress(100, percent ?: 0, percent == null)
    if (Build.VERSION.SDK_INT >= 36) {
        setStyle(
            NotificationCompat.ProgressStyle()
                .addProgressSegment(NotificationCompat.ProgressStyle.Segment(100))
                .setProgress(percent ?: 0)
                .setProgressIndeterminate(percent == null),
        )
        setShortCriticalText(percent?.let { "$it%" } ?: status)
        if (notifications.canPostPromotedNotifications()) setRequestPromotedOngoing(true)
    }
}
