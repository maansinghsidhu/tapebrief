package io.appfactory.tapebrief.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.data.local.SegmentHit
import io.appfactory.tapebrief.domain.demo.DemoScripts
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.time.TimeCodes
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.MiniWaveformStrip
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.ReelToReelIllustration
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.DeckUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DeckScreen(
    state: DeckUiState,
    selectedTapeId: Long?,
    onSelectTape: (Long, Long?) -> Unit,
    onSetKindFilter: (TapeKind?) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onLoadDemoBench: () -> Unit,
    onRequestImportAudio: () -> Unit,
    onOpenStartRecorderSheet: () -> Unit,
    onProcessQueuedNow: () -> Unit,
    onDismissRecovered: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchVisible by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        DeckTopHeader(
            tier = state.tier,
            searchVisible = searchVisible,
            onToggleSearch = {
                searchVisible = !searchVisible
                if (!searchVisible) onSetSearchQuery("")
            },
            onImportClick = onRequestImportAudio,
            onLoadDemoClick = onLoadDemoBench,
        )

        AnimatedVisibility(visible = state.recoveredIds.isNotEmpty()) {
            RecoveryNoticeBanner(
                count = state.recoveredIds.size,
                onOpen = { onSelectTape(state.recoveredIds.first(), null) },
                onDismiss = onDismissRecovered,
            )
        }

        AnimatedVisibility(visible = searchVisible) {
            DeckSearchBar(
                query = state.searchQuery,
                onQueryChange = onSetSearchQuery,
            )
        }

        if (searchVisible && state.searchQuery.isNotBlank()) {
            SearchHitsList(
                hits = state.searchHits,
                onSelectHit = { hit -> onSelectTape(hit.tapeId, hit.startMs) },
            )
        } else if (state.tapes.isEmpty() && state.kindFilter == null) {
            EmptyDeckBench(
                isBusy = state.isBusy,
                onRecordClick = onOpenStartRecorderSheet,
                onLoadDemoBench = onLoadDemoBench,
                onImportAudio = onRequestImportAudio,
            )
        } else {
            DeckFilterAndQueueRow(
                selectedKind = state.kindFilter,
                queuedCount = state.queuedCount,
                onSelectKind = onSetKindFilter,
                onProcessQueuedNow = onProcessQueuedNow,
            )
            TapeCardsList(
                tapes = state.tapes,
                selectedTapeId = selectedTapeId,
                onSelectTape = { id -> onSelectTape(id, null) },
                onClearFilter = { onSetKindFilter(null) },
            )
        }
    }
}

@Composable
private fun DeckTopHeader(
    tier: AppTier,
    searchVisible: Boolean,
    onToggleSearch: () -> Unit,
    onImportClick: () -> Unit,
    onLoadDemoClick: () -> Unit,
) {
    val extras = LocalStudioExtras.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text =
                    stringResource(
                        if (DistributionInfo.IS_FOSS) R.string.deck_channel_foss else R.string.deck_channel_play,
                    ),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tier == AppTier.PRO) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, extras.brassBorder),
                    ) {
                        Text(
                            text = stringResource(R.string.deck_badge_pro_preview),
                            style = StudioMonoText.metric,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        IconButton(onClick = onToggleSearch, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                contentDescription =
                stringResource(
                    if (searchVisible) R.string.cd_close_search else R.string.cd_search_transcripts,
                ),
            )
        }
        IconButton(onClick = onImportClick, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.FileOpen,
                contentDescription = stringResource(R.string.cd_import_audio),
            )
        }
        IconButton(onClick = onLoadDemoClick, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = stringResource(R.string.cd_load_demo),
            )
        }
    }
}

@Composable
private fun RecoveryNoticeBanner(count: Int, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        ProBrassCard {
            Text(
                text =
                if (count == 1) {
                    stringResource(R.string.deck_recovery_title_one, count)
                } else {
                    stringResource(R.string.deck_recovery_title_other, count)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.deck_recovery_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_dismiss)) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = onOpen) { Text(stringResource(R.string.deck_btn_open_tape)) }
            }
        }
    }
}

@Composable
private fun DeckSearchBar(query: String, onQueryChange: (String) -> Unit) {
    var localQuery by rememberSaveable { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query.isEmpty() && localQuery.isNotEmpty()) {
            localQuery = ""
        }
    }
    OutlinedTextField(
        value = localQuery,
        onValueChange = { updated ->
            localQuery = updated
            onQueryChange(updated)
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        placeholder = { Text(stringResource(R.string.deck_search_placeholder)) },
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (localQuery.isNotEmpty()) {
                IconButton(
                    onClick = {
                        localQuery = ""
                        onQueryChange("")
                    },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        },
    )
}

@Composable
private fun SearchHitsList(hits: List<SegmentHit>, onSelectHit: (SegmentHit) -> Unit) {
    if (hits.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.deck_search_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(hits, key = { it.segmentId }) { hit ->
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSelectHit(hit) },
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
                            text = hit.tapeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TimecodeChip(positionMs = hit.startMs, onClick = { onSelectHit(hit) })
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = hit.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyDeckBench(
    isBusy: Boolean,
    onRecordClick: () -> Unit,
    onLoadDemoBench: () -> Unit,
    onImportAudio: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ReelToReelIllustration()
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.deck_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.deck_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        val extras = LocalStudioExtras.current
        Button(
            onClick = onRecordClick,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
            colors =
            ButtonDefaults.buttonColors(
                containerColor = extras.recLamp,
                contentColor = extras.recContent,
            ),
        ) {
            Icon(Icons.Rounded.Mic, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.deck_btn_record),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onLoadDemoBench,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.deck_btn_load_demo),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        TextButton(
            onClick = onImportAudio,
            enabled = !isBusy,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.FileOpen, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.deck_btn_import_audio))
        }
    }
}

@Composable
private fun DeckFilterAndQueueRow(
    selectedKind: TapeKind?,
    queuedCount: Int,
    onSelectKind: (TapeKind?) -> Unit,
    onProcessQueuedNow: () -> Unit,
) {
    Column {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedKind == null,
                onClick = { onSelectKind(null) },
                label = { Text(stringResource(R.string.deck_filter_all)) },
            )
            TapeKind.entries.forEach { kind ->
                FilterChip(
                    selected = selectedKind == kind,
                    onClick = { onSelectKind(if (selectedKind == kind) null else kind) },
                    label = { Text(stringResource(kind.labelRes)) },
                )
            }
        }
        if (queuedCount > 0) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.deck_queued_count, queuedCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onProcessQueuedNow) {
                        Text(stringResource(R.string.deck_btn_run_now))
                    }
                }
            }
        }
    }
}

@Composable
private fun TapeCardsList(
    tapes: List<Tape>,
    selectedTapeId: Long?,
    onSelectTape: (Long) -> Unit,
    onClearFilter: () -> Unit,
) {
    if (tapes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.deck_category_empty), style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onClearFilter) { Text(stringResource(R.string.deck_btn_show_all)) }
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(tapes, key = { it.id }) { tape ->
            TapeCardRow(
                tape = tape,
                selected = tape.id == selectedTapeId,
                onClick = { onSelectTape(tape.id) },
            )
        }
    }
}

@Composable
private fun TapeCardRow(tape: Tape, selected: Boolean, onClick: () -> Unit) {
    val extras = LocalStudioExtras.current
    val border =
        if (selected) {
            BorderStroke(1.5.dp, extras.playheadNeedle)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    val activeLocale = LocalConfiguration.current.locales[0]
    val dateLabel =
        remember(tape.createdAtMillis, activeLocale) {
            runCatching {
                Instant
                    .ofEpochMilli(tape.createdAtMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("MMM d · HH:mm", activeLocale))
            }.getOrDefault("")
        }

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = border,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            TapeCardHeader(tape = tape, dateLabel = dateLabel)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tape.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            MiniWaveformStrip(waveform = tape.waveform)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TapeStatusPill(status = tape.status)
                tape.engineLabel?.let { engine ->
                    Text(
                        text = engine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TapeCardHeader(tape: Tape, dateLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = stringResource(tape.kind.labelRes).uppercase(),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = dateLabel,
                style = StudioMonoText.metric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = TimeCodes.clock(tape.durationMs),
            style = StudioMonoText.timecode,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun TapeStatusPill(status: TapeStatus) {
    val container =
        when (status) {
            TapeStatus.TRANSCRIBED -> MaterialTheme.colorScheme.tertiaryContainer
            TapeStatus.RECOVERED, TapeStatus.QUEUED -> MaterialTheme.colorScheme.secondaryContainer
            TapeStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
            TapeStatus.RECORDING -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val ink =
        when (status) {
            TapeStatus.TRANSCRIBED -> MaterialTheme.colorScheme.onTertiaryContainer
            TapeStatus.RECOVERED, TapeStatus.QUEUED -> MaterialTheme.colorScheme.onSecondaryContainer
            TapeStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
            TapeStatus.RECORDING -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Surface(shape = MaterialTheme.shapes.extraSmall, color = container) {
        Text(
            text = stringResource(status.labelRes),
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartRecordingSheet(
    defaultKind: TapeKind = TapeKind.MEMO,
    onDismiss: () -> Unit,
    onStartMicRecording: (TapeKind, String) -> Unit,
    onStartBenchRecording: (TapeKind, String, String) -> Unit,
) {
    var selectedKind by rememberSaveable(defaultKind) { mutableStateOf(defaultKind) }
    var customTitle by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.sheet_record_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = stringResource(R.string.sheet_record_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TapeKind.entries.forEach { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(stringResource(kind.labelRes), maxLines = 1) },
                    )
                }
            }
            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.sheet_record_title_hint)) },
                singleLine = true,
            )
            val extras = LocalStudioExtras.current
            Button(
                onClick = { onStartMicRecording(selectedKind, customTitle) },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = extras.recLamp,
                    contentColor = extras.recContent,
                ),
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sheet_record_btn_mic), textAlign = TextAlign.Center)
            }
            val benchKey =
                when (selectedKind) {
                    TapeKind.LECTURE -> DemoScripts.lecture.key
                    TapeKind.MEETING -> DemoScripts.meeting.key
                    TapeKind.MEMO -> DemoScripts.memo.key
                }
            OutlinedButton(
                onClick = { onStartBenchRecording(selectedKind, customTitle, benchKey) },
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.sheet_record_btn_bench), textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
