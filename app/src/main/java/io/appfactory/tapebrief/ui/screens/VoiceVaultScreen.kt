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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.BuildConfig
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.model.Citation
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.VaultUiState

private val SUGGESTED_QUESTION_RES =
    listOf(
        R.string.vault_suggestion_1,
        R.string.vault_suggestion_2,
        R.string.vault_suggestion_3,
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
            text = stringResource(R.string.vault_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.vault_stats_format, state.indexedTapeCount, state.indexedPassageCount),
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
            SUGGESTED_QUESTION_RES.forEach { suggestionRes ->
                val suggestion = stringResource(suggestionRes)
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
            label = { Text(stringResource(R.string.vault_input_label)) },
            placeholder = { Text(stringResource(R.string.vault_input_placeholder)) },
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
            Text(stringResource(R.string.vault_btn_search))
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
            text = stringResource(R.string.vault_answer_title),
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
            text = stringResource(R.string.vault_citations_title),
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
            text = stringResource(R.string.vault_gate_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.vault_gate_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onEnableProPreview,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.action_enable_pro_preview))
            }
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
