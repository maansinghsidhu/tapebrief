package io.appfactory.tapebrief.ui.screens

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.domain.model.Citation
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.VaultUiState

private val SUGGESTED_QUESTIONS =
    listOf(
        "What did the professor say about midterm grading?",
        "What blockers did Marcus flag for beta launch?",
        "What errands need to happen tomorrow morning?",
    )

@Composable
fun VoiceVaultScreen(
    state: VaultUiState,
    onQuestionChange: (String) -> Unit,
    onAsk: (String) -> Unit,
    onEnableProPreview: () -> Unit,
    onOpenCitation: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Voice Vault",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
            "${state.indexedTapeCount} tape(s) · ${state.indexedPassageCount} local semantic passage(s)",
            style = StudioMonoText.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.tier == AppTier.FREE) {
            ProVaultPreviewGate(onEnableProPreview = onEnableProPreview)
            return@Column
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SUGGESTED_QUESTIONS.forEach { suggestion ->
                AssistChip(
                    onClick = { onAsk(suggestion) },
                    label = { Text(suggestion, maxLines = 1) },
                )
            }
        }

        OutlinedTextField(
            value = state.question,
            onValueChange = onQuestionChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Ask across all recorded tapes") },
            placeholder = { Text("e.g. What did Priya agree to send tomorrow?") },
            maxLines = 3,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        )

        Button(
            onClick = { onAsk(state.question) },
            enabled = !state.isSearching && state.question.isNotBlank(),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Search Local Voice Vault")
        }

        if (state.isSearching) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        state.answer?.let { ans ->
            VaultAnswerSection(answer = ans, onOpenCitation = onOpenCitation)
        }
    }
}

@Composable
private fun VaultAnswerSection(
    answer: io.appfactory.tapebrief.domain.model.VaultAnswer,
    onOpenCitation: (Long, Long) -> Unit,
) {
    ProBrassCard {
        Text(
            text = "Grounded Answer",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = answer.answer,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    if (answer.citations.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Audio Citations (Tap to seek)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            answer.citations.forEach { citation ->
                VaultCitationCard(
                    citation = citation,
                    onClick = { onOpenCitation(citation.tapeId, citation.startMs) },
                )
            }
        }
    }
}

@Composable
private fun ProVaultPreviewGate(onEnableProPreview: () -> Unit) {
    ProBrassCard {
        Text(
            text = "Local Semantic Voice Vault (Pro)",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text =
            "Ask natural-language questions across every lecture, meeting, and memo in your local " +
                "vault—100% on-device with clickable [MM:SS] audio timestamp citations. " +
                "Keyword FTS search on the Deck tab remains free and unlimited.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = onEnableProPreview,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Text("Enable Pro Preview (Free)")
        }
    }
}

@Composable
private fun VaultCitationCard(citation: Citation, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = citation.tapeTitle,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                TimecodeChip(positionMs = citation.startMs, onClick = onClick)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = citation.snippet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
