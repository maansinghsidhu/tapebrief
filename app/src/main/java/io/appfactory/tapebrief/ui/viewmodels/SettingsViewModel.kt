package io.appfactory.tapebrief.ui.viewmodels

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import io.appfactory.tapebrief.data.preferences.UserPreferences
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.stt.ModelCatalog
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.EntitlementSource
import io.appfactory.tapebrief.platform.stt.WhisperCppEngine
import io.appfactory.tapebrief.platform.work.ModelDownloadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ModelAction {
    DOWNLOAD,
    CANCEL,
    ACTIVATE,
    DELETE,
}

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val byokSupported: Boolean = false,
    val byokEnabled: Boolean = false,
    val byokHasKey: Boolean = false,
    val models: List<SpeechModelSpec> = ModelCatalog.models,
    val installedIds: Set<String> = emptySet(),
    val partialBytesById: Map<String, Long> = emptyMap(),
    val downloadProgressById: Map<String, Float> = emptyMap(),
    val totalRamMb: Long = 4_096L,
    val storageUsedBytes: Long = 0L,
    val queuedCount: Int = 0,
    val isWhisperNativeAvailable: Boolean = WhisperCppEngine.isNativeAvailable,
    val message: String? = null,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val modelStoreTick = MutableStateFlow(0)
    private val message = MutableStateFlow<String?>(null)
    private val totalRamMb = deviceTotalRamMb(container.appContext)

    private val accountFlow =
        combine(
            container.entitlementRepository.tier,
            container.entitlementRepository.source,
            container.accountAuthRepository.accountState,
            container.byokBriefConfig.isEnabled,
            container.byokBriefConfig.hasApiKey,
        ) { tier, source, account, byokOn, byokKey ->
            AccountSnapshot(tier, source, account, byokOn, byokKey)
        }

    private val hubFlow =
        combine(
            container.workScheduler.observeModelDownloads(),
            container.tapeRepository.observeTapes(),
            modelStoreTick,
            message,
        ) { workInfos, tapes, _, msg ->
            HubSnapshot(workInfos, tapes.count { it.status == TapeStatus.QUEUED }, msg)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(container.preferencesRepository.preferences, accountFlow, hubFlow) { prefs, acct, hub ->
            val (installed, partials, usedBytes) =
                withContext(Dispatchers.IO) {
                    val store = container.modelStore
                    val installedIds = store.installed().map { it.id }.toSet()
                    val partialMap = ModelCatalog.models.associate { spec -> spec.id to store.partialBytes(spec) }
                    Triple(installedIds, partialMap, store.usedBytes())
                }
            val progressMap =
                hub.workInfos
                    .filter { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }
                    .mapNotNull { info ->
                        val id = info.progress.getString(ModelDownloadWorker.KEY_MODEL_ID) ?: return@mapNotNull null
                        val pct = info.progress.getFloat(ModelDownloadWorker.KEY_PROGRESS, 0f)
                        id to pct
                    }.toMap()
            SettingsUiState(
                preferences = prefs,
                tier = acct.tier,
                entitlementSource = acct.source,
                accountState = acct.account,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                byokSupported = container.byokBriefConfig.isSupported,
                byokEnabled = acct.byokEnabled,
                byokHasKey = acct.byokHasKey,
                installedIds = installed,
                partialBytesById = partials,
                downloadProgressById = progressMap,
                totalRamMb = totalRamMb,
                storageUsedBytes = usedBytes,
                queuedCount = hub.queuedCount,
                message = hub.message,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    fun setPreviewTier(tier: AppTier) {
        viewModelScope.launch {
            container.entitlementRepository.setPreviewTier(tier)
        }
    }

    fun updatePreference(
        themeMode: StudioThemeMode? = null,
        dynamicColor: Boolean? = null,
        skipSilence: Boolean? = null,
        overnightQueue: Boolean? = null,
        autoTranscribe: Boolean? = null,
    ) {
        viewModelScope.launch {
            val prefs = container.preferencesRepository
            themeMode?.let { prefs.setThemeMode(it) }
            dynamicColor?.let { prefs.setDynamicColor(it) }
            skipSilence?.let { prefs.setSkipSilence(it) }
            overnightQueue?.let { prefs.setOvernightQueue(it) }
            autoTranscribe?.let { prefs.setAutoTranscribe(it) }
        }
    }

    fun handleModelAction(spec: SpeechModelSpec, action: ModelAction) {
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                ModelAction.DOWNLOAD -> {
                    container.workScheduler.enqueueModelDownload(spec.id)
                    message.value = "Downloading ${spec.displayName} (${spec.sizeMb} MB)…"
                }
                ModelAction.CANCEL -> {
                    container.workScheduler.cancelModelDownload(spec.id)
                    message.value = "Paused ${spec.displayName}; partial download kept for resume."
                }
                ModelAction.ACTIVATE -> {
                    container.preferencesRepository.setActiveModel(spec.id)
                    message.value = "Active speech model: ${spec.displayName}."
                }
                ModelAction.DELETE -> {
                    container.workScheduler.cancelModelDownload(spec.id)
                    container.modelStore.delete(spec)
                    if (uiState.value.preferences.activeModelId == spec.id) {
                        val fallback = container.modelStore.installed().firstOrNull()?.id
                        container.preferencesRepository.setActiveModel(fallback)
                    }
                    message.value = "Removed ${spec.displayName}."
                }
            }
            modelStoreTick.value += 1
        }
    }

    fun processQueuedNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val tapes = container.database.tapeDao().tapesWithStatus(TapeStatus.QUEUED.name)
            tapes.forEach { t ->
                container.workScheduler.enqueueImmediateTranscription(t.id, container.recordingStore)
            }
            message.value =
                if (tapes.isEmpty()) "No queued tapes waiting." else "Started ${tapes.size} queued tape(s)."
        }
    }

    fun loadDemoBench() {
        viewModelScope.launch {
            container.demoBenchSeeder.loadDemoBench()
            container.preferencesRepository.setDemoBenchLoaded(true)
            message.value = "Demo lecture, meeting & memo loaded on Deck."
        }
    }

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            container.accountAuthRepository
                .signIn(activity)
                .onSuccess { signedIn -> message.value = "Signed in: ${signedIn.provider}" }
                .onFailure { err -> message.value = err.message ?: "Sign-in failed." }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            message.value = "Signed out."
        }
    }

    fun updateByok(enabled: Boolean? = null, apiKey: String? = null) {
        viewModelScope.launch {
            enabled?.let { container.byokBriefConfig.setEnabled(it) }
            apiKey?.let {
                container.byokBriefConfig.setApiKey(it)
                message.value = if (it.isBlank()) "Cleared Gemini API key." else "Saved BYOK Gemini API key."
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private data class AccountSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val account: AccountState,
        val byokEnabled: Boolean,
        val byokHasKey: Boolean,
    )

    private data class HubSnapshot(val workInfos: List<WorkInfo>, val queuedCount: Int, val message: String?)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
