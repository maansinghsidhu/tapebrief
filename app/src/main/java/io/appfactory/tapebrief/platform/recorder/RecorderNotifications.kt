package io.appfactory.tapebrief.platform.recorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import io.appfactory.tapebrief.MainActivity
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.time.TimeCodes

/** Builds notification channels and the ongoing studio-recorder notification with inline controls. */
object RecorderNotifications {
    const val CHANNEL_RECORDER = "tapebrief_recorder"
    const val CHANNEL_WORK = "tapebrief_work"
    const val NOTIFICATION_ID_RECORDER = 1001
    const val NOTIFICATION_ID_DOWNLOAD = 1002

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val recorderChannel =
            NotificationChannel(
                CHANNEL_RECORDER,
                context.getString(R.string.notif_channel_recorder),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notif_channel_recorder_desc)
                setShowBadge(false)
            }
        val workChannel =
            NotificationChannel(
                CHANNEL_WORK,
                context.getString(R.string.notif_channel_work),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notif_channel_work_desc)
                setShowBadge(false)
            }
        manager.createNotificationChannel(recorderChannel)
        manager.createNotificationChannel(workChannel)
    }

    fun buildRecorderNotification(
        context: Context,
        title: String,
        elapsedMs: Long,
        paused: Boolean,
        isBench: Boolean,
    ): Notification {
        ensureChannels(context)
        val openIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_RECORDER
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        val openPending =
            PendingIntent.getActivity(
                context,
                REQ_OPEN,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val bookmarkPending = servicePendingIntent(context, RecorderService.ACTION_BOOKMARK, REQ_BOOKMARK)
        val pausePending = servicePendingIntent(context, RecorderService.ACTION_PAUSE_RESUME, REQ_PAUSE)
        val stopPending = servicePendingIntent(context, RecorderService.ACTION_STOP, REQ_STOP)

        val stateLabel =
            when {
                paused -> context.getString(R.string.notif_status_paused)
                isBench -> context.getString(R.string.notif_status_bench)
                else -> context.getString(R.string.notif_status_recording)
            }
        val pauseActionTitle =
            if (paused) {
                context.getString(R.string.action_resume)
            } else {
                context.getString(R.string.action_pause)
            }

        return NotificationCompat
            .Builder(context, CHANNEL_RECORDER)
            .setSmallIcon(R.drawable.ic_notification_tape)
            .setContentTitle(title)
            .setContentText("$stateLabel · ${TimeCodes.live(elapsedMs)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .addAction(0, context.getString(R.string.action_add_bookmark), bookmarkPending)
            .addAction(0, pauseActionTitle, pausePending)
            .addAction(0, context.getString(R.string.action_stop_save), stopPending)
            .build()
    }

    private fun servicePendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, RecorderService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private const val REQ_OPEN = 10
    private const val REQ_BOOKMARK = 11
    private const val REQ_PAUSE = 12
    private const val REQ_STOP = 13
}
