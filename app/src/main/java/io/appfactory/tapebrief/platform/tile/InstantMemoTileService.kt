package io.appfactory.tapebrief.platform.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.appfactory.tapebrief.MainActivity
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.TapeBriefApplication

/**
 * Quick Settings Tile "Instant Private Memo" — launches the crash-safe local recorder in one tap
 * from the notification shade or lockscreen.
 */
class InstantMemoTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val container = (application as? TapeBriefApplication)?.appContainer
        val active = container?.recordingSession?.state?.value?.active == true
        qsTile?.apply {
            state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = getString(R.string.tile_instant_memo)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle =
                    if (active) {
                        getString(R.string.tile_recording_live)
                    } else {
                        getString(R.string.tile_tap_to_record)
                    }
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent =
            Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_START_MEMO
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent =
                PendingIntent.getActivity(
                    this,
                    REQUEST_CODE_TILE,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private companion object {
        const val REQUEST_CODE_TILE = 2001
    }
}
