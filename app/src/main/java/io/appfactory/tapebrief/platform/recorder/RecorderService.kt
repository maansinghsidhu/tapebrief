package io.appfactory.tapebrief.platform.recorder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.TapeBriefApplication
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.platform.AppLocaleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Crash-safe foreground recording service. Flushes PCM chunks and level frames to disk every 5 seconds
 * so a killed process never loses more than the last unflushed interval.
 */
class RecorderService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var captureJob: Job? = null

    @Volatile private var paused = false

    @Volatile private var stopRequested = false

    @Volatile private var activeTapeId: Long? = null

    @Volatile private var activeTitle: String = ""

    @Volatile private var currentElapsedMs: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> handleStart(intent)
            ACTION_PAUSE_RESUME -> handlePauseResume()
            ACTION_BOOKMARK -> handleBookmark(intent.getStringExtra(EXTRA_BOOKMARK_LABEL))
            ACTION_STOP -> stopRequested = true
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        if (captureJob?.isActive == true) return
        val container = (application as? TapeBriefApplication)?.appContainer
        if (container == null) {
            stopSelf()
            return
        }
        val kind =
            runCatching { TapeKind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: TapeKind.MEMO.name) }
                .getOrDefault(TapeKind.MEMO)
        val title = resolveTitle(intent.getStringExtra(EXTRA_TITLE), kind)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            container.recordingSession.fail(
                AppLocaleManager.getString(this, R.string.msg_mic_permission_required),
            )
            stopSelf()
            return
        }

        val notification =
            RecorderNotifications.buildRecorderNotification(this, title, 0L, paused = false, isBench = false)
        if (!startForegroundCompat(notification)) {
            container.recordingSession.fail(
                AppLocaleManager.getString(this, R.string.msg_recorder_start_failed),
            )
            stopSelf()
            return
        }

        paused = false
        stopRequested = false
        activeTitle = title
        currentElapsedMs = 0L
        val loop =
            CaptureLoopCoordinator(
                context = this,
                container = container,
                acquireWakeLock = true,
                isPaused = { paused },
                isStopRequested = { stopRequested },
                onTick = { elapsed, notifyNow, titleNow ->
                    currentElapsedMs = elapsed
                    if (notifyNow) {
                        activeTitle = titleNow
                        updateNotification(titleNow, elapsed, paused = false)
                    }
                },
            )
        captureJob =
            serviceScope.launch {
                try {
                    loop.run(kind, title, isBench = false, benchKey = "") { id -> activeTapeId = id }
                } finally {
                    ServiceCompat.stopForeground(this@RecorderService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
    }

    private fun resolveTitle(rawTitle: String?, kind: TapeKind): String {
        val custom = rawTitle?.trim().orEmpty()
        if (custom.isNotBlank()) return custom
        val localizedKind = AppLocaleManager.getString(this, kind.labelRes)
        val locale = AppLocaleManager.wrapContext(this).resources.configuration.locales[0] ?: Locale.getDefault()
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, HH:mm", locale))
        return AppLocaleManager.getString(this, R.string.recorded_tape_title_format, localizedKind, stamp)
    }

    private fun handlePauseResume() {
        val session = (application as? TapeBriefApplication)?.appContainer?.recordingSession ?: return
        if (!session.state.value.active) return
        paused = !paused
        session.setPaused(paused)
        updateNotification(activeTitle, currentElapsedMs, paused = paused)
    }

    private fun handleBookmark(customLabel: String?) {
        val container = (application as? TapeBriefApplication)?.appContainer ?: return
        val tapeId = activeTapeId ?: return
        val pos = currentElapsedMs
        val index = container.recordingSession.state.value.bookmarks.size + 1
        val label =
            customLabel?.trim()?.takeIf { it.isNotEmpty() }
                ?: AppLocaleManager.getString(this, R.string.msg_bookmark_default, index)
        serviceScope.launch(Dispatchers.IO) {
            runCatching {
                val id = container.recordingStore.addBookmark(tapeId, pos, label)
                container.recordingSession.addBookmark(
                    Bookmark(id = id, tapeId = tapeId, positionMs = pos, label = label),
                )
            }
        }
    }

    private fun updateNotification(title: String, elapsedMs: Long, paused: Boolean) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            RecorderNotifications.NOTIFICATION_ID_RECORDER,
            RecorderNotifications.buildRecorderNotification(this, title, elapsedMs, paused, isBench = false),
        )
    }

    private fun startForegroundCompat(notification: Notification): Boolean {
        val fgType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
        return runCatching {
            ServiceCompat.startForeground(this, RecorderNotifications.NOTIFICATION_ID_RECORDER, notification, fgType)
        }.isSuccess
    }

    override fun onDestroy() {
        stopRequested = true
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "io.appfactory.tapebrief.recorder.START"
        const val ACTION_PAUSE_RESUME = "io.appfactory.tapebrief.recorder.PAUSE_RESUME"
        const val ACTION_BOOKMARK = "io.appfactory.tapebrief.recorder.BOOKMARK"
        const val ACTION_STOP = "io.appfactory.tapebrief.recorder.STOP"

        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BOOKMARK_LABEL = "extra_bookmark_label"

        fun startIntent(context: Context, kind: TapeKind, title: String = ""): Intent =
            Intent(context, RecorderService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_KIND, kind.name)
                putExtra(EXTRA_TITLE, title)
            }

        fun commandIntent(context: Context, action: String): Intent =
            Intent(context, RecorderService::class.java).apply { this.action = action }
    }
}
