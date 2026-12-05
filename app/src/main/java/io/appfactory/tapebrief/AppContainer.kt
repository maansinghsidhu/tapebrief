package io.appfactory.tapebrief

import android.content.Context
import io.appfactory.tapebrief.data.files.TapeFiles
import io.appfactory.tapebrief.data.local.TapeDatabase
import io.appfactory.tapebrief.data.preferences.UserPreferencesRepository
import io.appfactory.tapebrief.data.repository.BriefRepository
import io.appfactory.tapebrief.data.repository.DemoBenchSeeder
import io.appfactory.tapebrief.data.repository.RecordingStore
import io.appfactory.tapebrief.data.repository.StudioBackupRepository
import io.appfactory.tapebrief.data.repository.TapeRepository
import io.appfactory.tapebrief.data.repository.VaultSearchRepository
import io.appfactory.tapebrief.domain.brief.BriefGenerator
import io.appfactory.tapebrief.domain.search.SemanticVault
import io.appfactory.tapebrief.platform.AccountAuthRepository
import io.appfactory.tapebrief.platform.ByokBriefConfigRepository
import io.appfactory.tapebrief.platform.CloudSyncRepository
import io.appfactory.tapebrief.platform.EntitlementRepository
import io.appfactory.tapebrief.platform.InAppReviewHelper
import io.appfactory.tapebrief.platform.LocalPreviewEntitlementRepository
import io.appfactory.tapebrief.platform.PlatformProviders
import io.appfactory.tapebrief.platform.audio.AudioImporter
import io.appfactory.tapebrief.platform.audio.TapePlayer
import io.appfactory.tapebrief.platform.recorder.BenchCaptureRunner
import io.appfactory.tapebrief.platform.recorder.RecordingSession
import io.appfactory.tapebrief.platform.stt.ModelStore
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import io.appfactory.tapebrief.platform.work.TapeWorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** Lightweight manual dependency container anchored to application lifetime. */
class AppContainer(
    context: Context,
    private val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    val appContext: Context = context.applicationContext

    val database: TapeDatabase by lazy { TapeDatabase.getInstance(appContext) }
    val tapeFiles: TapeFiles by lazy { TapeFiles(File(appContext.filesDir, "tapes")) }
    val byokBriefConfig: ByokBriefConfigRepository by lazy {
        PlatformProviders.createByokBriefConfigRepository(appContext)
    }
    val briefEngine: BriefGenerator by lazy { PlatformProviders.createBriefGenerator(byokBriefConfig) }
    val tapeRepository: TapeRepository by lazy {
        TapeRepository(dao = database.tapeDao(), files = tapeFiles)
    }
    val recordingStore: RecordingStore by lazy {
        RecordingStore(dao = database.tapeDao(), files = tapeFiles)
    }
    val briefRepository: BriefRepository by lazy {
        BriefRepository(
            dao = database.tapeDao(),
            tapeRepository = tapeRepository,
            briefGenerator = briefEngine,
        )
    }
    val vaultSearchRepository: VaultSearchRepository by lazy {
        VaultSearchRepository(dao = database.tapeDao())
    }
    val demoBenchSeeder: DemoBenchSeeder by lazy {
        DemoBenchSeeder(dao = database.tapeDao(), files = tapeFiles)
    }
    val audioImporter: AudioImporter by lazy {
        AudioImporter(context = appContext, dao = database.tapeDao(), files = tapeFiles)
    }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val entitlementRepository: EntitlementRepository by lazy {
        LocalPreviewEntitlementRepository(appContext, appScope)
    }
    val accountAuthRepository: AccountAuthRepository by lazy {
        PlatformProviders.createAccountAuthRepository(appContext)
    }
    val cloudSyncRepository: CloudSyncRepository by lazy {
        PlatformProviders.createCloudSyncRepository(appContext)
    }
    val inAppReviewHelper: InAppReviewHelper by lazy {
        PlatformProviders.createInAppReviewHelper()
    }
    val studioBackupRepository: StudioBackupRepository by lazy {
        StudioBackupRepository(database = database)
    }
    val modelStore: ModelStore by lazy { ModelStore(appContext) }
    val recordingSession: RecordingSession by lazy { RecordingSession() }
    val benchCaptureRunner: BenchCaptureRunner by lazy {
        BenchCaptureRunner(context = appContext, container = this, scope = appScope)
    }
    val tapePlayer: TapePlayer by lazy { TapePlayer(appContext) }
    val semanticVault: SemanticVault by lazy { SemanticVault() }
    val workScheduler: TapeWorkScheduler by lazy { TapeWorkScheduler(appContext) }

    private val _recoveredTapeIds = MutableStateFlow<List<Long>>(emptyList())
    val recoveredTapeIds: StateFlow<List<Long>> = _recoveredTapeIds.asStateFlow()

    fun dismissRecoveredNotice() {
        _recoveredTapeIds.value = emptyList()
    }

    fun recoverInterruptedOnStart() {
        appScope.launch(Dispatchers.IO) {
            val activeIds = setOfNotNull(recordingSession.state.value.tapeId)
            val recoveredIds =
                runCatching { recordingStore.recoverInterrupted(excludeTapeIds = activeIds) }.getOrDefault(emptyList())
            if (recoveredIds.isNotEmpty()) {
                _recoveredTapeIds.value = recoveredIds
                recoveredIds.forEach { tapeId ->
                    runCatching {
                        workScheduler.enqueueTranscription(
                            tapeId = tapeId,
                            recordingStore = recordingStore,
                            prefsRepo = preferencesRepository,
                            entitlementRepo = entitlementRepository,
                        )
                    }
                }
                BriefBoardWidgetUpdater.refreshAll(appContext)
            }
        }
    }
}
