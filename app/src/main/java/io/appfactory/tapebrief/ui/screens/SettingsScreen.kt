package io.appfactory.tapebrief.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.BuildConfig
import io.appfactory.tapebrief.data.preferences.StudioThemeMode
import io.appfactory.tapebrief.domain.stt.RamTierAdvisor
import io.appfactory.tapebrief.domain.stt.SpeechModelSpec
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.ModelAction
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSetPreviewTier: (AppTier) -> Unit,
    onUpdatePreference: (
        themeMode: StudioThemeMode?,
        dynamicColor: Boolean?,
        skipSilence: Boolean?,
        overnightQueue: Boolean?,
        autoTranscribe: Boolean?,
    ) -> Unit,
    onModelAction: (SpeechModelSpec, ModelAction) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
    onSignIn: (Activity?) -> Unit,
    onSignOut: () -> Unit,
    onUpdateByok: (Boolean?, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity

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

        ProPreviewSwitcherCard(
            tier = state.tier,
            sourceLabel = state.entitlementSource.name,
            onToggle = { enabled -> onSetPreviewTier(if (enabled) AppTier.PRO else AppTier.FREE) },
        )

        SpeechModelHubSection(
            state = state,
            onModelAction = onModelAction,
        )

        BatchAndPlaybackSection(
            state = state,
            onUpdatePreference = onUpdatePreference,
            onProcessQueuedNow = onProcessQueuedNow,
            onLoadDemoBench = onLoadDemoBench,
        )

        AppearanceSection(
            state = state,
            onUpdatePreference = onUpdatePreference,
        )

        AccountAndByokSection(
            state = state,
            onSignIn = { onSignIn(activity) },
            onSignOut = onSignOut,
            onUpdateByok = onUpdateByok,
        )
    }
}

@Composable
private fun ProPreviewSwitcherCard(tier: AppTier, sourceLabel: String, onToggle: (Boolean) -> Unit) {
    ProBrassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Pro Studio Preview", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Billing live: ${BuildConfig.BILLING_ENABLED} · $sourceLabel",
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = tier == AppTier.PRO,
                onCheckedChange = onToggle,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text =
            "Free: unlimited 5s crash-safe recording, Vosk/Whisper transcription, FTS search, " +
                "silence skip, and MD/SRT/TXT/WAV export.\n" +
                "Pro: AI Briefs (.ics, chapters, flashcards), Voice Vault Q&A, and overnight batching.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Text(spec.displayName, style = MaterialTheme.typography.titleMedium)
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
private fun BatchAndPlaybackSection(
    state: SettingsUiState,
    onUpdatePreference: (StudioThemeMode?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onProcessQueuedNow: () -> Unit,
    onLoadDemoBench: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Transcription & Playback", style = MaterialTheme.typography.titleMedium)
            ToggleSettingRow(
                title = "Auto-transcribe finished recordings",
                subtitle = "Runs offline speech recognition immediately after Stop & Save",
                checked = state.preferences.autoTranscribe,
                onCheckedChange = { onUpdatePreference(null, null, null, null, it) },
            )
            StudioHairlineDivider()
            ToggleSettingRow(
                title = "Overnight charging-only batch queue (Pro)",
                subtitle = "Defers transcription until device is charging & idle (${state.queuedCount} queued)",
                checked = state.preferences.overnightQueue,
                enabled = state.tier == AppTier.PRO,
                onCheckedChange = { onUpdatePreference(null, null, null, it, null) },
            )
            if (state.queuedCount > 0) {
                OutlinedButton(onClick = onProcessQueuedNow, modifier = Modifier.fillMaxWidth()) {
                    Text("Process ${state.queuedCount} Queued Tape(s) Now")
                }
            }
            StudioHairlineDivider()
            ToggleSettingRow(
                title = "Skip silence by default",
                subtitle = "Jumps over pauses longer than 1.2 s during playback",
                checked = state.preferences.skipSilence,
                onCheckedChange = { onUpdatePreference(null, null, it, null, null) },
            )
            StudioHairlineDivider()
            OutlinedButton(onClick = onLoadDemoBench, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Load Demo Lecture, Meeting & Memo")
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    state: SettingsUiState,
    onUpdatePreference: (StudioThemeMode?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Studio Appearance", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.preferences.themeMode == mode,
                        onClick = { onUpdatePreference(mode, null, null, null, null) },
                        label = { Text(mode.label) },
                    )
                }
            }
            ToggleSettingRow(
                title = "Material You dynamic colors",
                subtitle = "Off by default to preserve Analog Tape Obsidian + Vermilion identity",
                checked = state.preferences.dynamicColor,
                onCheckedChange = { onUpdatePreference(null, it, null, null, null) },
            )
        }
    }
}

@Composable
private fun AccountAndByokSection(
    state: SettingsUiState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateByok: (Boolean?, String?) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Privacy, Sync & Flavor", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Distribution: ${DistributionInfo.CHANNEL}",
                style = StudioMonoText.metric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (DistributionInfo.IS_FOSS) {
                Text(
                    text =
                    "100% Open-Source FOSS build: zero Google Play Services, zero Firebase, " +
                        "zero analytics. Network is used solely when you trigger a speech model download.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text =
                    if (state.isFirebaseConfigured) {
                        "Firebase Google Sign-In ready (optional; core studio stays 100% offline)."
                    } else {
                        "Local Preview sign-in mode active until Firebase config is initialized."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when (val acct = state.accountState) {
                AccountState.SignedOut -> {
                    OutlinedButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(if (DistributionInfo.IS_FOSS) "Sign in (Local Profile)" else "Sign in with Google")
                    }
                }
                is AccountState.SignedIn -> {
                    Text(
                        text = "${acct.displayName} (${acct.email}) · ${acct.provider}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("Sign out")
                    }
                }
            }

            if (state.byokSupported) {
                ByokGeminiCard(
                    enabled = state.byokEnabled,
                    hasKey = state.byokHasKey,
                    onUpdateByok = onUpdateByok,
                )
            }
        }
    }
}

@Composable
private fun ByokGeminiCard(enabled: Boolean, hasKey: Boolean, onUpdateByok: (Boolean?, String?) -> Unit) {
    var apiKeyInput by remember { mutableStateOf("") }
    StudioHairlineDivider()
    ToggleSettingRow(
        title = "Optional BYOK Gemini brief refinement",
        subtitle =
        if (hasKey) {
            "API key saved locally for Play brief synthesis"
        } else {
            "Optional on Play flavor; falls back to local engine offline"
        },
        checked = enabled,
        onCheckedChange = { onUpdateByok(it, null) },
    )
    OutlinedTextField(
        value = apiKeyInput,
        onValueChange = { apiKeyInput = it },
        label = { Text("Gemini API key (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                onUpdateByok(null, apiKeyInput)
                apiKeyInput = ""
            },
            enabled = apiKeyInput.isNotBlank(),
        ) { Text("Save Key") }
        if (hasKey) {
            TextButton(onClick = { onUpdateByok(false, "") }) { Text("Clear Key") }
        }
    }
}

@Composable
private fun ToggleSettingRow(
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
