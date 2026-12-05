package io.appfactory.tapebrief

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.ui.AppRoot
import io.appfactory.tapebrief.ui.LaunchCommand

class MainActivity : ComponentActivity() {
    private var launchCommand by mutableStateOf<LaunchCommand?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            launchCommand = parseLaunchCommand(intent)
        }
        val container = (application as? TapeBriefApplication)?.appContainer

        setContent {
            AppRoot(
                container = container,
                launchCommand = launchCommand,
                onConsumeLaunchCommand = {
                    launchCommand = null
                    intent?.action = null
                    intent?.data = null
                    intent?.removeExtra(Intent.EXTRA_STREAM)
                    intent?.removeExtra(EXTRA_TAPE_ID)
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchCommand = parseLaunchCommand(intent)
    }

    private fun parseLaunchCommand(intent: Intent?): LaunchCommand? {
        if (intent == null) return null
        return when (intent.action) {
            ACTION_START_MEMO -> LaunchCommand.StartInstantMemo
            ACTION_ASK_VAULT -> LaunchCommand.OpenVault
            ACTION_OPEN_TAPE -> {
                val id = intent.getLongExtra(EXTRA_TAPE_ID, -1L)
                if (id > 0L) LaunchCommand.OpenTape(id) else null
            }
            Intent.ACTION_SEND -> extractStreamUri(intent)?.let { LaunchCommand.ImportAudio(it) }
            Intent.ACTION_VIEW -> intent.data?.let { LaunchCommand.ImportAudio(it) }
            else -> null
        }
    }

    private fun extractStreamUri(intent: Intent): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    companion object {
        const val ACTION_START_MEMO = "io.appfactory.tapebrief.action.START_MEMO"
        const val ACTION_OPEN_RECORDER = "io.appfactory.tapebrief.action.OPEN_RECORDER"
        const val ACTION_OPEN_TAPE = "io.appfactory.tapebrief.action.OPEN_TAPE"
        const val ACTION_ASK_VAULT = "io.appfactory.tapebrief.action.ASK_VAULT"
        const val EXTRA_TAPE_ID = "extra_tape_id"
    }
}
