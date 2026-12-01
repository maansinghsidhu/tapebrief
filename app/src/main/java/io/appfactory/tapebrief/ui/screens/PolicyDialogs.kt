package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.platform.DistributionInfo

enum class StudioPolicyDocument {
    PRIVACY,
    TERMS,
    LICENSES,
}

@Composable
fun PolicyDocumentDialog(document: StudioPolicyDocument, onDismiss: () -> Unit) {
    val title =
        when (document) {
            StudioPolicyDocument.PRIVACY -> "Privacy Policy"
            StudioPolicyDocument.TERMS -> "Terms of Service"
            StudioPolicyDocument.LICENSES -> "Open-Source Licenses"
        }
    val sections =
        when (document) {
            StudioPolicyDocument.PRIVACY -> privacySections()
            StudioPolicyDocument.TERMS -> termsSections()
            StudioPolicyDocument.LICENSES -> licenseSections()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { (heading, body) ->
                    Text(heading, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun ClearCacheConfirmationDialog(onDismiss: () -> Unit, onConfirmClear: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear Export & Temp Cache?") },
        text = {
            Text(
                "Removes temporary share files (.md, .srt, .txt, .ics, .json) and import scratch " +
                    "buffers. Your recordings, transcripts, and offline speech models stay untouched.",
            )
        },
        confirmButton = {
            Button(onClick = onConfirmClear) { Text("Clear Cache") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

private fun privacySections(): List<Pair<String, String>> = listOf(
    "On-Device Audio & Transcription" to
        "All microphone capture, 5-second crash-safe PCM chunks, waveform analysis, and Vosk/Whisper " +
        "speech transcription run strictly locally on your device. TapeBrief never uploads raw audio.",
    "Network Usage" to
        if (DistributionInfo.IS_FOSS) {
            "This FOSS build contains zero analytics, zero trackers, and zero Google Play Services. " +
                "Network access is used only when you explicitly download an offline speech model."
        } else {
            "On Google Play, optional Google or Email Sign-In backs up transcript text, bookmarks, and " +
                "AI briefs to an isolated TapeBrief cloud database when you tap Sync Now. " +
                "If you enable BYOK Gemini synthesis with your own key, transcript excerpts are sent directly " +
                "to the Gemini API."
        },
    "Account & Data Deletion" to
        "You can export all data as JSON anytime or delete your cloud account and synced backups " +
        "directly from Settings -> Account -> Delete Account.",
)

private fun termsSections(): List<Pair<String, String>> = listOf(
    "Local-First Ownership" to
        "You own 100% of your recordings, transcripts, bookmarks, and exported briefs. TapeBrief " +
        "provides tools for local capture, search, and organization with no lock-in.",
    "Acceptable Recording Notice" to
        "You are responsible for complying with local consent and privacy laws when recording " +
        "lectures, meetings, or conversations.",
    "Pro Features & Subscriptions" to
        "Core recording, offline transcription, FTS search, and standard exports are free. Optional " +
        "Pro Studio tools unlock AI briefs, Voice Vault Q&A, .ics calendar exports, and overnight queueing.",
)

private fun licenseSections(): List<Pair<String, String>> = listOf(
    "TapeBrief (Apache License 2.0)" to
        "Open-source Android application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, " +
        "WorkManager, and Jetpack Glance.",
    "Offline Speech & Fonts" to
        "Vosk / Kaldi Android (Apache-2.0), JNA (LGPL-2.1 / Apache-2.0), Instrument Serif, Inter, and " +
        "JetBrains Mono (SIL Open Font License 1.1).",
)
