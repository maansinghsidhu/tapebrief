package io.appfactory.tapebrief.ui.viewmodels

import android.app.Activity
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import io.appfactory.tapebrief.data.preferences.UserPreferences
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.stt.ModelCatalog
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.AuthFailureReason
import io.appfactory.tapebrief.platform.AuthFlowException
import io.appfactory.tapebrief.platform.EntitlementSource
import io.appfactory.tapebrief.platform.export.ShareExportHelper
import io.appfactory.tapebrief.platform.stt.WhisperCppEngine
import io.appfactory.tapebrief.platform.widget.BriefBoardWidgetUpdater
import io.appfactory.tapebrief.platform.work.ModelDownloadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_CLOUD_BACKUP_BYTES = 524_288

enum class ModelAction {
    DOWNLOAD,
    CANCEL,
    ACTIVATE,
    DELETE,
}

data class StudioPreferencePatch(
    val themeMode: StudioThemeMode? = null,
    val dynamicColor: Boolean? = null,
    val skipSilence: Boolean? = null,
    val overnightQueue: Boolean? = null,
    val autoTranscribe: Boolean? = null,
    val hapticsEnabled: Boolean? = null,
    val defaultKind: TapeKind? = null,
)

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val supportsEmailPasswordAuth: Boolean = false,
    val isCloudSyncSupported: Boolean = false,
    val isAuthBusy: Boolean = false,
    val isSyncBusy: Boolean = false,
    val authError: String? = null,
    val requiresRecentLoginForDelete: Boolean = false,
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

@Suppress("TooManyFunctions")
class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val modelStoreTick = MutableStateFlow(0)
    private val message = MutableStateFlow<String?>(null)
    private val authStatus = MutableStateFlow(AuthStatusSnapshot())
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
            authStatus,
        ) { workInfos, tapes, _, msg, auth ->
            HubSnapshot(workInfos, tapes.count { it.status == TapeStatus.QUEUED }, msg, auth)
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
                isBillingLive = container.entitlementRepository.isBillingLive,
                accountState = acct.account,
                isFirebaseConfigured = container.accountAuthRepository.isFirebaseConfigured,
                supportsEmailPasswordAuth = container.accountAuthRepository.supportsEmailPasswordAuth,
                isCloudSyncSupported = container.cloudSyncRepository.isCloudSyncSupported,
                isAuthBusy = hub.auth.isAuthBusy,
                isSyncBusy = hub.auth.isSyncBusy,
                authError = hub.auth.authError,
                requiresRecentLoginForDelete = hub.auth.requiresRecentLogin,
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

    fun restorePurchases() {
        viewModelScope.launch {
            container.entitlementRepository.refreshEntitlements()
            val current = container.entitlementRepository.tier.value
            message.value =
                if (current == AppTier.PRO) {
                    str(R.string.msg_restore_pro_confirmed)
                } else {
                    str(R.string.msg_restore_no_purchase)
                }
        }
    }

    fun updatePreference(patch: StudioPreferencePatch) {
        viewModelScope.launch {
            val prefs = container.preferencesRepository
            patch.themeMode?.let { prefs.setThemeMode(it) }
            patch.dynamicColor?.let { prefs.setDynamicColor(it) }
            patch.skipSilence?.let { prefs.setSkipSilence(it) }
            patch.overnightQueue?.let { prefs.setOvernightQueue(it) }
            patch.autoTranscribe?.let { prefs.setAutoTranscribe(it) }
            patch.hapticsEnabled?.let { prefs.setHapticsEnabled(it) }
            patch.defaultKind?.let { prefs.setDefaultKind(it) }
        }
    }

    fun handleModelAction(spec: SpeechModelSpec, action: ModelAction) {
        viewModelScope.launch(Dispatchers.IO) {
            val localizedSpecName = str(spec.displayNameRes)
            when (action) {
                ModelAction.DOWNLOAD -> {
                    container.workScheduler.enqueueModelDownload(spec.id)
                    message.value = str(R.string.msg_model_downloading, localizedSpecName, spec.sizeMb)
                }
                ModelAction.CANCEL -> {
                    container.workScheduler.cancelModelDownload(spec.id)
                    message.value = str(R.string.msg_model_paused, localizedSpecName)
                }
                ModelAction.ACTIVATE -> {
                    container.preferencesRepository.setActiveModel(spec.id)
                    message.value = str(R.string.msg_model_activated, localizedSpecName)
                }
                ModelAction.DELETE -> {
                    container.workScheduler.cancelModelDownload(spec.id)
                    container.modelStore.delete(spec)
                    if (uiState.value.preferences.activeModelId == spec.id) {
                        val fallback = container.modelStore.installed().firstOrNull()?.id
                        container.preferencesRepository.setActiveModel(fallback)
                    }
                    message.value = str(R.string.msg_model_removed, localizedSpecName)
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
                if (tapes.isEmpty()) str(R.string.msg_no_queued_tapes) else str(R.string.msg_started_queued, tapes.size)
        }
    }

    fun loadDemoBench() {
        viewModelScope.launch {
            container.demoBenchSeeder.loadDemoBench()
            container.preferencesRepository.setDemoBenchLoaded(true)
            BriefBoardWidgetUpdater.refreshAll(container.appContext)
            message.value = str(R.string.msg_demo_loaded_settings)
        }
    }

    fun signInWithGoogle(activity: Activity?, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess = onSuccess) {
            container.accountAuthRepository.signIn(activity)
        }
    }

    fun signInWithEmail(email: String, password: String, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess = onSuccess) {
            container.accountAuthRepository.signInWithEmail(email, password)
        }
    }

    fun signUpWithEmail(displayName: String, email: String, password: String, onSuccess: () -> Unit = {}) {
        runAuthAction(onSuccess = onSuccess) {
            container.accountAuthRepository.signUpWithEmail(displayName, email, password)
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isAuthBusy = true, authError = null)
            container.accountAuthRepository
                .sendPasswordReset(email)
                .onSuccess {
                    message.value = str(R.string.msg_password_reset_sent, email.trim())
                }.onFailure { err ->
                    authStatus.value =
                        authStatus.value.copy(authError = err.message ?: str(R.string.msg_password_reset_failed))
                }
            authStatus.value = authStatus.value.copy(isAuthBusy = false)
        }
    }

    fun clearAuthError() {
        authStatus.value = authStatus.value.copy(authError = null)
    }

    fun signOut() {
        viewModelScope.launch {
            container.accountAuthRepository.signOut()
            container.preferencesRepository.setSyncStatus(0L, null)
            message.value = str(R.string.msg_signed_out)
        }
    }

    fun syncNow() {
        val account = uiState.value.accountState
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isSyncBusy = true)
            val result =
                container.studioBackupRepository
                    .buildJsonBackup(maxBytes = MAX_CLOUD_BACKUP_BYTES)
                    .mapCatching { (json, count) ->
                        val prefsMap =
                            mapOf(
                                "themeMode" to prefs.themeMode.name,
                                "dynamicColor" to prefs.dynamicColor,
                                "skipSilence" to prefs.skipSilence,
                                "autoTranscribe" to prefs.autoTranscribe,
                                "overnightQueue" to prefs.overnightQueue,
                            )
                        container.cloudSyncRepository
                            .syncStudioBackup(account, json, count, prefsMap)
                            .getOrThrow()
                    }
            result
                .onSuccess { outcome ->
                    container.preferencesRepository.setSyncStatus(outcome.syncedAtMs, outcome.summary)
                    message.value = outcome.summary
                }.onFailure { err ->
                    message.value = err.message ?: str(R.string.msg_sync_failed)
                }
            authStatus.value = authStatus.value.copy(isSyncBusy = false)
        }
    }

    fun restoreFromCloud() {
        val account = uiState.value.accountState
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isSyncBusy = true)
            val result =
                container.cloudSyncRepository
                    .restoreStudioBackup(account)
                    .mapCatching { rawJson ->
                        if (rawJson.isNullOrBlank()) {
                            0
                        } else {
                            container.studioBackupRepository.restoreFromJson(rawJson).getOrThrow()
                        }
                    }
            result
                .onSuccess { restored ->
                    BriefBoardWidgetUpdater.refreshAll(container.appContext)
                    message.value =
                        if (restored > 0) {
                            str(R.string.msg_restore_tapes, restored)
                        } else {
                            str(R.string.msg_restore_up_to_date)
                        }
                }.onFailure { err ->
                    message.value = err.message ?: str(R.string.msg_restore_failed)
                }
            authStatus.value = authStatus.value.copy(isSyncBusy = false)
        }
    }

    fun requestAccountDeletion() {
        viewModelScope.launch {
            executeDeleteAccountFlow()
        }
    }

    fun reauthenticateAndDeleteWithGoogle(activity: Activity?) {
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isAuthBusy = true, authError = null)
            val reauth = container.accountAuthRepository.reauthenticateWithGoogle(activity)
            reauth
                .onSuccess {
                    authStatus.value = authStatus.value.copy(requiresRecentLogin = false)
                    executeDeleteAccountFlow()
                }.onFailure { err ->
                    authStatus.value =
                        authStatus.value.copy(
                            isAuthBusy = false,
                            authError = err.message ?: str(R.string.msg_google_verify_failed),
                        )
                }
        }
    }

    fun reauthenticateAndDeleteWithPassword(password: String) {
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isAuthBusy = true, authError = null)
            val reauth = container.accountAuthRepository.reauthenticateWithPassword(password)
            reauth
                .onSuccess {
                    authStatus.value = authStatus.value.copy(requiresRecentLogin = false)
                    executeDeleteAccountFlow()
                }.onFailure { err ->
                    authStatus.value =
                        authStatus.value.copy(
                            isAuthBusy = false,
                            authError = err.message ?: str(R.string.msg_password_verify_failed),
                        )
                }
        }
    }

    fun dismissRecentLoginPrompt() {
        authStatus.value = authStatus.value.copy(requiresRecentLogin = false, authError = null)
    }

    fun exportLocalBackup() {
        viewModelScope.launch {
            val result =
                container.studioBackupRepository
                    .buildJsonBackup(maxBytes = null)
                    .mapCatching { (json, _) ->
                        withContext(Dispatchers.IO) {
                            ShareExportHelper
                                .shareStudioBackupJson(container.appContext, container.tapeFiles, json)
                                .getOrThrow()
                        }
                    }
            result
                .onSuccess { message.value = str(R.string.msg_backup_prepared) }
                .onFailure { err -> message.value = err.message ?: str(R.string.msg_backup_failed) }
        }
    }

    fun clearTemporaryCache() {
        viewModelScope.launch {
            val count =
                withContext(Dispatchers.IO) {
                    ShareExportHelper.clearTemporaryCache(container.appContext, container.tapeFiles)
                }
            message.value =
                if (count > 0) {
                    str(R.string.msg_cache_cleared, count)
                } else {
                    str(R.string.msg_cache_already_clean)
                }
        }
    }

    fun updateByok(enabled: Boolean? = null, apiKey: String? = null) {
        viewModelScope.launch {
            enabled?.let { container.byokBriefConfig.setEnabled(it) }
            apiKey?.let {
                container.byokBriefConfig.setApiKey(it)
                message.value = str(if (it.isBlank()) R.string.msg_byok_cleared else R.string.msg_byok_saved)
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private fun runAuthAction(onSuccess: () -> Unit, block: suspend () -> Result<AccountState.SignedIn>) {
        viewModelScope.launch {
            authStatus.value = authStatus.value.copy(isAuthBusy = true, authError = null)
            block()
                .onSuccess { signedIn ->
                    authStatus.value = authStatus.value.copy(isAuthBusy = false, authError = null)
                    message.value = str(R.string.msg_signed_in_as, signedIn.displayName)
                    onSuccess()
                }.onFailure { err ->
                    val flowErr = err as? AuthFlowException
                    val msg =
                        if (flowErr?.reason == AuthFailureReason.CANCELLED) {
                            null
                        } else {
                            err.message ?: str(R.string.msg_auth_failed)
                        }
                    authStatus.value = authStatus.value.copy(isAuthBusy = false, authError = msg)
                }
        }
    }

    private suspend fun executeDeleteAccountFlow() {
        authStatus.value = authStatus.value.copy(isAuthBusy = true, authError = null)
        val result =
            container.accountAuthRepository.deleteAccount { uid ->
                container.cloudSyncRepository.deleteUserCloudData(uid)
            }
        result
            .onSuccess {
                container.preferencesRepository.setSyncStatus(0L, null)
                authStatus.value =
                    authStatus.value.copy(
                        isAuthBusy = false,
                        requiresRecentLogin = false,
                        authError = null,
                    )
                message.value = str(R.string.msg_account_deleted)
            }.onFailure { err ->
                val needsRecent = (err as? AuthFlowException)?.reason == AuthFailureReason.RECENT_LOGIN_REQUIRED
                authStatus.value =
                    authStatus.value.copy(
                        isAuthBusy = false,
                        requiresRecentLogin = needsRecent,
                        authError = if (needsRecent) null else (err.message ?: str(R.string.msg_account_delete_failed)),
                    )
                if (!needsRecent) {
                    message.value = err.message ?: str(R.string.msg_account_delete_failed)
                }
            }
    }

    private fun str(@StringRes id: Int, vararg args: Any): String =
        AppLocaleManager.wrapContext(container.appContext).getString(id, *args)

    private data class AuthStatusSnapshot(
        val isAuthBusy: Boolean = false,
        val isSyncBusy: Boolean = false,
        val authError: String? = null,
        val requiresRecentLogin: Boolean = false,
    )

    private data class AccountSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val account: AccountState,
        val byokEnabled: Boolean,
        val byokHasKey: Boolean,
    )

    private data class HubSnapshot(
        val workInfos: List<WorkInfo>,
        val queuedCount: Int,
        val message: String?,
        val auth: AuthStatusSnapshot,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
