package io.appfactory.tapebrief

import android.app.Application
import io.appfactory.tapebrief.platform.recorder.RecorderNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class TapeBriefApplication : Application() {
    val applicationScope: CoroutineScope by lazy {
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    val appContainer: AppContainer by lazy {
        AppContainer(applicationContext, applicationScope)
    }

    override fun onCreate() {
        super.onCreate()
        RecorderNotifications.ensureChannels(this)
        appContainer.recoverInterruptedOnStart()
    }
}
