package io.appfactory.tapebrief.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.stt.RamTierAdvisor
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.ModelAction
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onUpdatePreference: (
        themeMode: StudioThemeMode?,
        dynamicColor: Boolean?,
        skipSilence: Boolean?,
        overnightQueue: Boolean?,
        autoTranscribe: Boolean?,
        hapticsEnabled: Boolean?,
        defaultKind: TapeKind?,
    ) -> Unit,
    onModelAction: (SpeechModelSpec, ModelAction) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onSignOut: () -> Unit,
    onRequestAccountDeletion: () -> Unit,
    onReauthGoogleAndDelete: (Activity?) -> Unit,
    onReauthPasswordAndDelete: (String) -> Unit,
    onDismissRecentLoginPrompt: () -> Unit,
    onExportLocalBackup: () -> Unit,
    onClearTemporaryCache: () -> Unit,
    onUpdateByok: (Boolean?, String?) -> Unit,
    onOpenPolicyDocument: (StudioPolicyDocument) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteAccountStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }

    SettingsScrollableColumn(
        state = state,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onSetPreviewTier = onSetPreviewTier,
        onUpdatePreference = onUpdatePreference,
        onModelAction = onModelAction,
        onProcessQueuedNow = onProcessQueuedNow,
        onLoadDemoBench = onLoadDemoBench,
        onSyncNow = onSyncNow,
        onRestoreCloud = onRestoreCloud,
        onRequestSignOut = { showLogoutDialog = true },
        onRequestDeleteAccount = { deleteAccountStep = 1 },
        onExportLocalBackup = onExportLocalBackup,
        onRequestClearCache = { showClearCacheDialog = true },
        onUpdateByok = onUpdateByok,
        onOpenPolicyDocument = onOpenPolicyDocument,
        modifier = modifier,
    )

    SettingsConfirmationDialogs(
        state = state,
        showLogoutDialog = showLogoutDialog,
        deleteAccountStep = deleteAccountStep,
        showClearCacheDialog = showClearCacheDialog,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            onSignOut()
        },
        onDismissDelete = { deleteAccountStep = 0 },
        onProceedDeleteStepTwo = { deleteAccountStep = 2 },
        onConfirmDelete = {
            deleteAccountStep = 0
            onRequestAccountDeletion()
        },
        onDismissRecentLogin = onDismissRecentLoginPrompt,
        onVerifyWithGoogle = { onReauthGoogleAndDelete(activity) },
        onVerifyWithPassword = onReauthPasswordAndDelete,
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            onClearTemporaryCache()
        },
    )
}

@Composable
private fun SettingsScrollableColumn(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onUpdatePreference: (
        StudioThemeMode?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        TapeKind?,
    ) -> Unit,
    onModelAction: (SpeechModelSpec, ModelAction) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onExportLocalBackup: () -> Unit,
    onRequestClearCache: () -> Unit,
    onUpdateByok: (Boolean?, String?) -> Unit,
    onOpenPolicyDocument: (StudioPolicyDocument) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Studio Settings", style = MaterialTheme.typography.headlineLarge)

        SettingsAccountAndSyncCard(
            state = state,
            onOpenAuth = onOpenAuth,
            onSyncNow = onSyncNow,
            onRestoreCloud = onRestoreCloud,
            onRequestSignOut = onRequestSignOut,
            onRequestDeleteAccount = onRequestDeleteAccount,
            onExportLocalBackup = onExportLocalBackup,
        )

        SubscriptionSummaryCard(tier = state.tier, onManagePlan = onOpenSubscription)

        SpeechModelHubSection(state = state, onModelAction = onModelAction)

        StudioPreferencesSection(
            state = state,
            onUpdatePreference = onUpdatePreference,
            onProcessQueuedNow = onProcessQueuedNow,
            onLoadDemoBench = onLoadDemoBench,
        )

        DataAndPrivacySection(
            onExportBackup = onExportLocalBackup,
            onRequestClearCache = onRequestClearCache,
            onOpenPrivacy = { onOpenPolicyDocument(StudioPolicyDocument.PRIVACY) },
            onOpenTerms = { onOpenPolicyDocument(StudioPolicyDocument.TERMS) },
        )

        AboutAndGrowthSection(
            state = state,
            onOpenLicenses = { onOpenPolicyDocument(StudioPolicyDocument.LICENSES) },
            onUpdateByok = onUpdateByok,
        )

        DeveloperPreviewSection(
            tier = state.tier,
            sourceLabel = state.entitlementSource.name,
            onTogglePreview = { enabled -> onSetPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE) },
        )
    }
}

@Composable
private fun SettingsConfirmationDialogs(
    state: SettingsUiState,
    showLogoutDialog: Boolean,
    deleteAccountStep: Int,
    showClearCacheDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onDismissDelete: () -> Unit,
    onProceedDeleteStepTwo: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissRecentLogin: () -> Unit,
    onVerifyWithGoogle: () -> Unit,
    onVerifyWithPassword: (String) -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmationDialog(
            onDismiss = onDismissLogout,
            onConfirmLogout = onConfirmLogout,
        )
    }
    if (deleteAccountStep in 1..2) {
        DeleteAccountStepDialog(
            step = deleteAccountStep,
            onDismiss = onDismissDelete,
            onProceedStepTwo = onProceedDeleteStepTwo,
            onConfirmDelete = onConfirmDelete,
        )
    }
    if (state.requiresRecentLoginForDelete) {
        ReauthenticateForDeletionDialog(
            account = state.accountState as? AccountState.SignedIn,
            errorMessage = state.authError,
            isBusy = state.isAuthBusy,
            onDismiss = onDismissRecentLogin,
            onVerifyWithGoogle = onVerifyWithGoogle,
            onVerifyWithPassword = onVerifyWithPassword,
        )
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmationDialog(
            onDismiss = onDismissClearCache,
            onConfirmClear = onConfirmClearCache,
        )
    }
}

@Composable
private fun SpeechModelHubSection(state: SettingsUiState, onModelAction: (SpeechModelSpec, ModelAction) -> Unit) {
    val tierLabel = RamTierAdvisor.tierFor(state.totalRamMb).label
    val usedMb = state.storageUsedBytes / (1_024L * 1_024L)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Offline Speech Model Hub", style = MaterialTheme.typography.headlineSmall)
        Text(
            text = "Device RAM: ${state.totalRamMb} MB ($tierLabel) · Stored locally: $usedMb MB",
            style = StudioMonoText.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!state.isWhisperNativeAvailable) {
            Text(
                text =
                "Note: Vosk (Kaldi) runs natively on this build. Whisper GGML weights can be " +
                    "downloaded and stored for the optional whisper.cpp native module.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        state.models.forEach { spec ->
            ModelSpecRow(
                spec = spec,
                isInstalled = spec.id in state.installedIds,
                isActive = state.preferences.activeModelId == spec.id,
                fitsRam = RamTierAdvisor.fits(spec, state.totalRamMb),
                partialBytes = state.partialBytesById[spec.id] ?: 0L,
                downloadProgress = state.downloadProgressById[spec.id],
                onAction = { action -> onModelAction(spec, action) },
            )
        }
    }
}

@Composable
private fun ModelSpecRow(
    spec: SpeechModelSpec,
    isInstalled: Boolean,
    isActive: Boolean,
    fitsRam: Boolean,
    partialBytes: Long,
    downloadProgress: Float?,
    onAction: (ModelAction) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border =
        BorderStroke(
            width = 1.dp,
            color =
            if (isActive) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spec.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${spec.family.label} · ${spec.sizeMb} MB · ${spec.tier.label}",
                        style = StudioMonoText.metric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isActive) {
                    Text(
                        text = "ACTIVE",
                        style = StudioMonoText.metric,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Text(
                text = spec.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!fitsRam) {
                Text(
                    text = "Exceeds recommended RAM (${spec.minRamMb} MB)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            if (downloadProgress != null) {
                LinearProgressIndicator(progress = { downloadProgress }, modifier = Modifier.fillMaxWidth())
            }
            ModelSpecActionsRow(
                isInstalled = isInstalled,
                isActive = isActive,
                partialBytes = partialBytes,
                downloadProgress = downloadProgress,
                onAction = onAction,
            )
        }
    }
}

@Composable
private fun ModelSpecActionsRow(
    isInstalled: Boolean,
    isActive: Boolean,
    partialBytes: Long,
    downloadProgress: Float?,
    onAction: (ModelAction) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            downloadProgress != null -> {
                OutlinedButton(onClick = { onAction(ModelAction.CANCEL) }) { Text("Pause") }
            }
            isInstalled -> {
                if (!isActive) {
                    Button(onClick = { onAction(ModelAction.ACTIVATE) }) { Text("Set Active") }
                }
                OutlinedButton(onClick = { onAction(ModelAction.DELETE) }) { Text("Remove") }
            }
            else -> {
                Button(onClick = { onAction(ModelAction.DOWNLOAD) }) {
                    val partialMb = partialBytes / (1_024L * 1_024L)
                    Text(if (partialMb > 0) "Resume (${partialMb}MB)" else "Download")
                }
            }
        }
    }
}

@Composable
private fun StudioPreferencesSection(
    state: SettingsUiState,
    onUpdatePreference: (
        StudioThemeMode?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        TapeKind?,
    ) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Studio Preferences", style = MaterialTheme.typography.titleMedium)
            ThemeAndCategoryPreferences(state = state, onUpdatePreference = onUpdatePreference)
            StudioHairlineDivider()
            PlaybackAndQueuePreferences(
                state = state,
                onUpdatePreference = onUpdatePreference,
                onProcessQueuedNow = onProcessQueuedNow,
                onLoadDemoBench = onLoadDemoBench,
            )
        }
    }
}

@Composable
private fun ThemeAndCategoryPreferences(
    state: SettingsUiState,
    onUpdatePreference: (
        StudioThemeMode?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        TapeKind?,
    ) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioThemeMode.entries.forEach { mode ->
            FilterChip(
                selected = state.preferences.themeMode == mode,
                onClick = { onUpdatePreference(mode, null, null, null, null, null, null) },
                label = { Text(mode.label, maxLines = 1) },
            )
        }
    }
    ToggleSettingRow(
        title = "Material You dynamic colors",
        subtitle = "Off by default to preserve Analog Tape Obsidian + Vermilion identity",
        checked = state.preferences.dynamicColor,
        onCheckedChange = { onUpdatePreference(null, it, null, null, null, null, null) },
    )
    StudioHairlineDivider()
    Text("Default recording category", style = MaterialTheme.typography.bodyLarge)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TapeKind.entries.forEach { kind ->
            FilterChip(
                selected = state.preferences.defaultKind == kind,
                onClick = { onUpdatePreference(null, null, null, null, null, null, kind) },
                label = { Text(kind.label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun PlaybackAndQueuePreferences(
    state: SettingsUiState,
    onUpdatePreference: (
        StudioThemeMode?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        Boolean?,
        TapeKind?,
    ) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
) {
    ToggleSettingRow(
        title = "Auto-transcribe finished recordings",
        subtitle = "Runs offline speech recognition immediately after Stop & Save",
        checked = state.preferences.autoTranscribe,
        onCheckedChange = { onUpdatePreference(null, null, null, null, it, null, null) },
    )
    StudioHairlineDivider()
    ToggleSettingRow(
        title = "Overnight charging-only batch queue (Pro)",
        subtitle = "Defers transcription until device is charging & idle (${state.queuedCount} queued)",
        checked = state.preferences.overnightQueue,
        enabled = state.tier == AppTier.PRO,
        onCheckedChange = { onUpdatePreference(null, null, null, it, null, null, null) },
    )
    if (state.queuedCount > 0) {
        OutlinedButton(
            onClick = onProcessQueuedNow,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Text("Process ${state.queuedCount} Queued Tape(s) Now")
        }
    }
    StudioHairlineDivider()
    ToggleSettingRow(
        title = "Skip silence by default",
        subtitle = "Jumps over pauses longer than 1.2 s during playback",
        checked = state.preferences.skipSilence,
        onCheckedChange = { onUpdatePreference(null, null, it, null, null, null, null) },
    )
    StudioHairlineDivider()
    ToggleSettingRow(
        title = "Tactile waveform & bookmark haptics",
        subtitle = "Bookmark detent ticks and REC transport confirmation",
        checked = state.preferences.hapticsEnabled,
        onCheckedChange = { onUpdatePreference(null, null, null, null, null, it, null) },
    )
    StudioHairlineDivider()
    OutlinedButton(
        onClick = onLoadDemoBench,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Text("Load Demo Lecture, Meeting & Memo")
    }
}

@Composable
fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
        )
    }
}
