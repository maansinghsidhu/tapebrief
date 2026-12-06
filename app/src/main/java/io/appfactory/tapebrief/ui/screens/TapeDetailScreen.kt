package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.audio.SilenceSkipper
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.export.ExportFormat
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.domain.model.TapeStatus
import io.appfactory.tapebrief.domain.model.TranscriptSegment
import io.appfactory.tapebrief.domain.time.TimeCodes
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.components.NamedBookmarkDialog
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.components.WaveformScrubber
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.TapeDetailUiState

@Composable
fun TapeDetailScreen(
    state: TapeDetailUiState,
    showBack: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleSkipSilence: () -> Unit,
    onCycleSpeed: () -> Unit,
    onAddBookmark: (Long, Long, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onRenameTape: (Long, String) -> Unit,
    onDeleteTape: (Long) -> Unit,
    onTranscribeNow: (Long, Boolean) -> Unit,
    onGenerateBrief: (Long) -> Unit,
    onToggleActionItem: (Long, Int) -> Unit,
    onExport: (ExportFormat) -> Unit,
    onExportIcs: () -> Unit,
    onCopyAnkiTsv: (Int) -> Unit = {},
    onEnableProPreview: () -> Unit,
    onOpenModelHub: () -> Unit,
    onInTapeFilterChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
) {
    val tape = state.tape ?: return EmptyDetailPlaceholder(modifier)
    var selectedTab by rememberSaveable(tape.id) { mutableIntStateOf(0) }
    var showRenameDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var showBookmarkDialog by rememberSaveable { mutableStateOf(false) }
    val scrubberBars =
        remember(state.levels, tape.waveform) {
            if (state.levels.isNotEmpty()) WaveformMath.downsample(state.levels, 108) else tape.waveform
        }

    BoxWithConstraints(modifier = modifier.fillMaxSize().imePadding()) {
        val compactHeight = maxHeight < 580.dp
        Column(modifier = Modifier.fillMaxSize()) {
            DetailTopBar(tape, showBack, onBack, { showRenameDialog = true }, onExport, { showDeleteDialog = true })
            AudioTransportDeck(
                tape, scrubberBars, state.bookmarks, state.playback, onSeekTo, onTogglePlayPause,
                onToggleSkipSilence, onCycleSpeed,
                onQuickBookmark = { onAddBookmark(tape.id, state.playback.positionMs, "") },
                onCustomBookmark = { showBookmarkDialog = true },
                onDeleteBookmark = onDeleteBookmark,
                hapticsEnabled = hapticsEnabled,
                compact = compactHeight,
            )
            DetailWorkspaceTabs(
                selectedTab, { selectedTab = it }, state, tape, onInTapeFilterChange, onSeekTo,
                onTranscribeNow, onOpenModelHub, onEnableProPreview, onGenerateBrief, onToggleActionItem,
                onExportIcs, onCopyAnkiTsv,
            )
        }
    }

    DetailDialogs(
        tape = tape,
        positionMs = state.playback.positionMs,
        showRename = showRenameDialog,
        showDelete = showDeleteDialog,
        showBookmark = showBookmarkDialog,
        onDismissRename = { showRenameDialog = false },
        onConfirmRename = {
            onRenameTape(tape.id, it)
            showRenameDialog = false
        },
        onDismissDelete = { showDeleteDialog = false },
        onConfirmDelete = {
            showDeleteDialog = false
            onDeleteTape(tape.id)
        },
        onDismissBookmark = { showBookmarkDialog = false },
        onConfirmBookmark = {
            onAddBookmark(tape.id, state.playback.positionMs, it)
            showBookmarkDialog = false
        },
    )
}

@Composable
private fun EmptyDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(R.string.detail_empty_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailWorkspaceTabs(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    state: TapeDetailUiState,
    tape: Tape,
    onInTapeFilterChange: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTranscribeNow: (Long, Boolean) -> Unit,
    onOpenModelHub: () -> Unit,
    onEnableProPreview: () -> Unit,
    onGenerateBrief: (Long) -> Unit,
    onToggleActionItem: (Long, Int) -> Unit,
    onExportIcs: () -> Unit,
    onCopyAnkiTsv: (Int) -> Unit,
) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            text = { Text(stringResource(R.string.detail_tab_transcript, state.segments.size)) },
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            text = {
                Text(
                    stringResource(
                        if (state.tier == AppTier.PRO) R.string.detail_tab_brief else R.string.detail_tab_brief_pro,
                    ),
                )
            },
        )
    }
    if (selectedTab == 0) {
        TranscriptTabContent(
            tape = tape,
            segments = state.segments,
            positionMs = state.playback.positionMs,
            isPlaying = state.playback.isPlaying,
            filter = state.inTapeFilter,
            hasInstalledModel = state.hasInstalledModel,
            isPro = state.tier == AppTier.PRO,
            onFilterChange = onInTapeFilterChange,
            onSeekTo = onSeekTo,
            onTranscribeNow = { onTranscribeNow(tape.id, false) },
            onQueueOvernight = { onTranscribeNow(tape.id, true) },
            onOpenModelHub = onOpenModelHub,
        )
    } else {
        BriefTabContent(
            tape = tape,
            brief = state.brief,
            tier = state.tier,
            isBriefBusy = state.isBriefBusy,
            hasTranscript = state.segments.isNotEmpty(),
            onEnableProPreview = onEnableProPreview,
            onGenerateBrief = { onGenerateBrief(tape.id) },
            onToggleActionItem = { idx -> onToggleActionItem(tape.id, idx) },
            onExportIcs = onExportIcs,
            onCopyAnkiTsv = onCopyAnkiTsv,
            onSeekTo = onSeekTo,
        )
    }
}

@Composable
private fun DetailDialogs(
    tape: Tape,
    positionMs: Long,
    showRename: Boolean,
    showDelete: Boolean,
    showBookmark: Boolean,
    onDismissRename: () -> Unit,
    onConfirmRename: (String) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissBookmark: () -> Unit,
    onConfirmBookmark: (String) -> Unit,
) {
    if (showRename) {
        RenameTapeDialog(tape.title, onDismissRename, onConfirmRename)
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_body)) },
            confirmButton = { Button(onClick = onConfirmDelete) { Text(stringResource(R.string.action_delete)) } },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (showBookmark) {
        NamedBookmarkDialog(positionMs, onDismissBookmark, onConfirmBookmark)
    }
}

@Composable
private fun DetailTopBar(
    tape: Tape,
    showBack: Boolean,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onExport: (ExportFormat) -> Unit,
    onDelete: () -> Unit,
) {
    var exportExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_to_deck),
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(
                text = tape.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(tape.kind.labelRes).uppercase(),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TapeStatusPill(status = tape.status)
            }
        }
        IconButton(onClick = onRename, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_rename_tape))
        }
        Box {
            IconButton(onClick = { exportExpanded = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.cd_export_tape))
            }
            DropdownMenu(expanded = exportExpanded, onDismissRequest = { exportExpanded = false }) {
                ExportFormat.entries.forEach { format ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    R.string.detail_export_item_format,
                                    stringResource(format.labelRes),
                                    format.extension,
                                ),
                            )
                        },
                        onClick = {
                            exportExpanded = false
                            onExport(format)
                        },
                    )
                }
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_tape))
        }
    }
}

@Composable
private fun AudioTransportDeck(
    tape: Tape,
    scrubberBars: List<Float>,
    bookmarks: List<Bookmark>,
    playback: io.appfactory.tapebrief.platform.audio.PlaybackState,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleSkipSilence: () -> Unit,
    onCycleSpeed: () -> Unit,
    onQuickBookmark: () -> Unit,
    onCustomBookmark: () -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    hapticsEnabled: Boolean = true,
    compact: Boolean = false,
) {
    val savedMs = remember(playback.silences) { SilenceSkipper.savedMs(playback.silences) }
    val duration = maxOf(playback.durationMs, tape.durationMs)
    val nextBookmark = bookmarks.sortedBy { it.positionMs }.firstOrNull { it.positionMs > playback.positionMs + 500L }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (compact) 2.dp else 6.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 8.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
        ) {
            WaveformScrubber(
                waveform = scrubberBars,
                durationMs = duration,
                positionMs = playback.positionMs,
                bookmarks = bookmarks,
                silences = playback.silences,
                showSilenceMask = playback.skipSilence,
                onSeek = onSeekTo,
                hapticsEnabled = hapticsEnabled,
                height = if (compact) 44.dp else 84.dp,
            )

            TransportMetaChipsRow(
                positionMs = playback.positionMs,
                duration = duration,
                skipSilence = playback.skipSilence,
                savedMs = savedMs,
                speed = playback.speed,
                onToggleSkipSilence = onToggleSkipSilence,
                onCycleSpeed = onCycleSpeed,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransportButtonCluster(
                    duration = duration,
                    playback = playback,
                    hasNextBookmark = nextBookmark != null,
                    onSeekTo = onSeekTo,
                    onTogglePlayPause = onTogglePlayPause,
                    onNextBookmark = { nextBookmark?.let { onSeekTo(it.positionMs) } },
                    onQuickBookmark = onQuickBookmark,
                )
            }

            BookmarkChipsRail(
                bookmarks = bookmarks,
                onCustomBookmark = onCustomBookmark,
                onSeekTo = onSeekTo,
                onDeleteBookmark = onDeleteBookmark,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransportMetaChipsRow(
    positionMs: Long,
    duration: Long,
    skipSilence: Boolean,
    savedMs: Long,
    speed: Float,
    onToggleSkipSilence: () -> Unit,
    onCycleSpeed: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text =
            stringResource(
                R.string.detail_time_position_format,
                TimeCodes.clock(positionMs),
                TimeCodes.clock(duration),
            ),
            style = StudioMonoText.timecode,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = skipSilence,
                onClick = onToggleSkipSilence,
                label = {
                    val labelText =
                        if (savedMs >= 1_000L) {
                            stringResource(R.string.detail_skip_silence_saved, savedMs / 1_000L)
                        } else {
                            stringResource(R.string.detail_skip_silence)
                        }
                    Text(labelText)
                },
            )
            AssistChip(
                onClick = onCycleSpeed,
                label = { Text("$speed×", style = StudioMonoText.metric) },
            )
        }
    }
}

@Composable
private fun TransportButtonCluster(
    duration: Long,
    playback: io.appfactory.tapebrief.platform.audio.PlaybackState,
    hasNextBookmark: Boolean,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextBookmark: () -> Unit,
    onQuickBookmark: () -> Unit,
) {
    IconButton(
        onClick = { onSeekTo((playback.positionMs - 10_000L).coerceAtLeast(0L)) },
        modifier = Modifier.size(48.dp),
    ) {
        Icon(Icons.Rounded.FastRewind, contentDescription = stringResource(R.string.cd_rewind_10s))
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(52.dp).clickable(enabled = playback.isAudioReady, onClick = onTogglePlayPause),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription =
                stringResource(if (playback.isPlaying) R.string.cd_pause_playback else R.string.cd_play_audio),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
    IconButton(
        onClick = { onSeekTo((playback.positionMs + 10_000L).coerceAtMost(duration)) },
        modifier = Modifier.size(48.dp),
    ) {
        Icon(Icons.Rounded.FastForward, contentDescription = stringResource(R.string.cd_forward_10s))
    }
    IconButton(onClick = onNextBookmark, enabled = hasNextBookmark, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.cd_next_bookmark))
    }
    IconButton(onClick = onQuickBookmark, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.BookmarkAdd, contentDescription = stringResource(R.string.cd_add_bookmark))
    }
}

@Composable
private fun BookmarkChipsRail(
    bookmarks: List<Bookmark>,
    onCustomBookmark: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssistChip(onClick = onCustomBookmark, label = { Text(stringResource(R.string.detail_btn_label_bookmark)) })
        bookmarks.forEach { bm ->
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, LocalStudioExtras.current.brassBorder),
            ) {
                Row(
                    modifier = Modifier.clickable { onSeekTo(bm.positionMs) }.padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${TimeCodes.citation(bm.positionMs)} ${bm.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_delete_bookmark, bm.label),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptTabContent(
    tape: Tape,
    segments: List<TranscriptSegment>,
    positionMs: Long,
    isPlaying: Boolean,
    filter: String,
    hasInstalledModel: Boolean,
    isPro: Boolean,
    onFilterChange: (String) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTranscribeNow: () -> Unit,
    onQueueOvernight: () -> Unit,
    onOpenModelHub: () -> Unit,
) {
    val listState = rememberLazyListState()
    val activeIndex =
        remember(segments, positionMs) {
            segments.indexOfLast { positionMs >= it.startMs && positionMs <= it.endMs + 800L }
                .takeIf { it >= 0 }
                ?: segments.indexOfLast { positionMs >= it.startMs }
        }

    LaunchedEffect(activeIndex, isPlaying) {
        if (isPlaying && activeIndex >= 0 && filter.isBlank()) {
            listState.animateScrollToItem(activeIndex)
        }
    }

    if (segments.isEmpty()) {
        EmptyTranscriptPanel(
            tape = tape,
            hasInstalledModel = hasInstalledModel,
            isPro = isPro,
            onTranscribeNow = onTranscribeNow,
            onQueueOvernight = onQueueOvernight,
            onOpenModelHub = onOpenModelHub,
        )
        return
    }

    val displayed =
        remember(segments, filter) {
            if (filter.isBlank()) segments else segments.filter { it.text.contains(filter, ignoreCase = true) }
        }

    Column(modifier = Modifier.fillMaxSize()) {
        TranscriptFilterField(
            tapeId = tape.id,
            filter = filter,
            onFilterChange = onFilterChange,
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            itemsIndexed(displayed, key = { _, seg -> seg.id }) { _, seg ->
                val isActive = activeIndex >= 0 && segments.getOrNull(activeIndex)?.id == seg.id
                TranscriptLogbookRow(
                    segment = seg,
                    isActive = isActive,
                    onClick = { onSeekTo(seg.startMs) },
                )
                StudioHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun TranscriptFilterField(
    tapeId: Long,
    filter: String,
    onFilterChange: (String) -> Unit,
) {
    var localFilter by rememberSaveable(tapeId) { mutableStateOf(filter) }
    LaunchedEffect(filter) {
        if (filter.isEmpty() && localFilter.isNotEmpty()) {
            localFilter = ""
        }
    }
    OutlinedTextField(
        value = localFilter,
        onValueChange = { updated ->
            localFilter = updated
            onFilterChange(updated)
        },
        placeholder = { Text(stringResource(R.string.detail_filter_placeholder)) },
        singleLine = true,
        trailingIcon = {
            if (localFilter.isNotEmpty()) {
                IconButton(
                    onClick = {
                        localFilter = ""
                        onFilterChange("")
                    },
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
                }
            }
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
private fun TranscriptLogbookRow(segment: TranscriptSegment, isActive: Boolean, onClick: () -> Unit) {
    val extras = LocalStudioExtras.current
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                if (isActive) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            ).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier =
            Modifier
                .width(3.dp)
                .height(26.dp)
                .background(
                    if (isActive) extras.playheadNeedle else MaterialTheme.colorScheme.outlineVariant,
                ),
        )
        Spacer(modifier = Modifier.width(10.dp))
        TimecodeChip(
            positionMs = segment.startMs,
            onClick = onClick,
            highlighted = isActive,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = segment.text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EmptyTranscriptPanel(
    tape: Tape,
    hasInstalledModel: Boolean,
    isPro: Boolean,
    onTranscribeNow: () -> Unit,
    onQueueOvernight: () -> Unit,
    onOpenModelHub: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        tape.note?.let { note ->
            Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        }
        if (tape.status == TapeStatus.TRANSCRIBING) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(stringResource(R.string.detail_transcribing), style = MaterialTheme.typography.bodyMedium)
        } else if (hasInstalledModel || tape.isDemo) {
            Button(
                onClick = onTranscribeNow,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.detail_btn_transcribe_now))
            }
            if (isPro) {
                OutlinedButton(
                    onClick = onQueueOvernight,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.detail_btn_queue_overnight))
                }
            }
        } else {
            ProBrassCard {
                Text(stringResource(R.string.detail_no_model_title), style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.detail_no_model_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenModelHub,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.detail_btn_open_model_hub))
                }
            }
        }
    }
}

@Composable
private fun RenameTapeDialog(currentTitle: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by rememberSaveable(currentTitle) { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.detail_rename_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(stringResource(R.string.detail_rename_label)) },
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
