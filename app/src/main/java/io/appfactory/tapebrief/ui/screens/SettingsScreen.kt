package io.appfactory.tapebrief.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.stt.RamTierAdvisor
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppLocaleManager
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.StudioPolicyDocument
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.ModelAction
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState
import io.appfactory.tapebrief.ui.viewmodels.StudioPreferencePatch

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onUpdatePreference: (StudioPreferencePatch) -> Unit,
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
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    SettingsScrollableColumn(
        state = state,
        onOpenAuth = onOpenAuth,
        onOpenSubscription = onOpenSubscription,
        onSetPreviewTier = onSetPreviewTier,
        onUpdatePreference = onUpdatePreference,
        onModelAction = onModelAction,
        onProcessQueuedNow = onProcessQueuedNow,
        onLoadDemoBench = onLoadDemoBench,
        onOpenLanguagePicker = { showLanguageDialog = true },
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
        showLanguageDialog = showLanguageDialog,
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
        onDismissLanguage = { showLanguageDialog = false },
    )
}

@Composable
private fun SettingsScrollableColumn(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onOpenSubscription: () -> Unit,
    onSetPreviewTier: (AppTier) -> Unit,
    onUpdatePreference: (StudioPreferencePatch) -> Unit,
    onModelAction: (SpeechModelSpec, ModelAction) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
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
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )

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

        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)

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
    showLanguageDialog: Boolean,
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
    onDismissLanguage: () -> Unit,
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
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = onDismissLanguage)
    }
}

@Composable
private fun SpeechModelHubSection(state: SettingsUiState, onModelAction: (SpeechModelSpec, ModelAction) -> Unit) {
    val tierLabel = stringResource(RamTierAdvisor.tierFor(state.totalRamMb).labelRes)
    val usedMb = state.storageUsedBytes / (1_024L * 1_024L)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.settings_model_hub_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.settings_model_hub_stats, state.totalRamMb, tierLabel, usedMb),
            style = StudioMonoText.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!state.isWhisperNativeAvailable) {
            Text(
                text = stringResource(R.string.settings_model_hub_whisper_note),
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
                        text = stringResource(spec.displayNameRes),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                        stringResource(
                            R.string.settings_model_meta_format,
                            stringResource(spec.family.labelRes),
                            spec.sizeMb,
                            stringResource(spec.tier.labelRes),
                        ),
                        style = StudioMonoText.metric,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isActive) {
                    Text(
                        text = stringResource(R.string.settings_model_active),
                        style = StudioMonoText.metric,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Text(
                text = stringResource(spec.notesRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!fitsRam) {
                Text(
                    text = stringResource(R.string.settings_model_ram_warning, spec.minRamMb),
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
                OutlinedButton(onClick = { onAction(ModelAction.CANCEL) }) {
                    Text(stringResource(R.string.action_pause))
                }
            }
            isInstalled -> {
                if (!isActive) {
                    Button(onClick = { onAction(ModelAction.ACTIVATE) }) {
                        Text(stringResource(R.string.settings_model_btn_activate))
                    }
                }
                OutlinedButton(onClick = { onAction(ModelAction.DELETE) }) {
                    Text(stringResource(R.string.settings_model_btn_remove))
                }
            }
            else -> {
                Button(onClick = { onAction(ModelAction.DOWNLOAD) }) {
                    val partialMb = partialBytes / (1_024L * 1_024L)
                    Text(
                        if (partialMb > 0) {
                            stringResource(R.string.settings_model_btn_resume, partialMb)
                        } else {
                            stringResource(R.string.settings_model_btn_download)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPreferencesSection(
    state: SettingsUiState,
    onUpdatePreference: (StudioPreferencePatch) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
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
private fun ThemeAndCategoryPreferences(state: SettingsUiState, onUpdatePreference: (StudioPreferencePatch) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StudioThemeMode.entries.forEach { mode ->
            FilterChip(
                selected = state.preferences.themeMode == mode,
                onClick = { onUpdatePreference(StudioPreferencePatch(themeMode = mode)) },
                label = { Text(stringResource(mode.labelRes), maxLines = 1) },
            )
        }
    }
    ToggleSettingRow(
        title = stringResource(R.string.settings_dynamic_color_title),
        subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
        checked = state.preferences.dynamicColor,
        onCheckedChange = { onUpdatePreference(StudioPreferencePatch(dynamicColor = it)) },
    )
    StudioHairlineDivider()
    Text(stringResource(R.string.settings_default_kind_label), style = MaterialTheme.typography.bodyLarge)
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TapeKind.entries.forEach { kind ->
            FilterChip(
                selected = state.preferences.defaultKind == kind,
                onClick = { onUpdatePreference(StudioPreferencePatch(defaultKind = kind)) },
                label = { Text(stringResource(kind.labelRes), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun PlaybackAndQueuePreferences(
    state: SettingsUiState,
    onUpdatePreference: (StudioPreferencePatch) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
) {
    ToggleSettingRow(
        title = stringResource(R.string.settings_auto_transcribe_title),
        subtitle = stringResource(R.string.settings_auto_transcribe_subtitle),
        checked = state.preferences.autoTranscribe,
        onCheckedChange = { onUpdatePreference(StudioPreferencePatch(autoTranscribe = it)) },
    )
    StudioHairlineDivider()
    ToggleSettingRow(
        title = stringResource(R.string.settings_overnight_queue_title),
        subtitle = stringResource(R.string.settings_overnight_queue_subtitle, state.queuedCount),
        checked = state.preferences.overnightQueue,
        enabled = state.tier == AppTier.PRO,
        onCheckedChange = { onUpdatePreference(StudioPreferencePatch(overnightQueue = it)) },
    )
    if (state.queuedCount > 0) {
        OutlinedButton(
            onClick = onProcessQueuedNow,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Text(stringResource(R.string.settings_btn_process_queued, state.queuedCount))
        }
    }
    StudioHairlineDivider()
    ToggleSettingRow(
        title = stringResource(R.string.settings_skip_silence_title),
        subtitle = stringResource(R.string.settings_skip_silence_subtitle),
        checked = state.preferences.skipSilence,
        onCheckedChange = { onUpdatePreference(StudioPreferencePatch(skipSilence = it)) },
    )
    StudioHairlineDivider()
    ToggleSettingRow(
        title = stringResource(R.string.settings_haptics_title),
        subtitle = stringResource(R.string.settings_haptics_subtitle),
        checked = state.preferences.hapticsEnabled,
        onCheckedChange = { onUpdatePreference(StudioPreferencePatch(hapticsEnabled = it)) },
    )
    StudioHairlineDivider()
    OutlinedButton(
        onClick = onLoadDemoBench,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Text(stringResource(R.string.settings_btn_load_demo))
    }
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onOpenLanguagePicker),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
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
