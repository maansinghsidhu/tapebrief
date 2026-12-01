package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                onTranscribeNow, onOpenModelHub, onEnableProPreview, onGenerateBrief, onToggleActionItem, onExportIcs,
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
            text = "Select a tape from the Deck to inspect waveform, transcript, and AI brief.",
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
) {
    PrimaryTabRow(selectedTabIndex = selectedTab) {
        Tab(
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            text = { Text("Transcript (${state.segments.size})") },
        )
        Tab(
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            text = { Text(if (state.tier == AppTier.PRO) "Brief" else "Brief · Pro") },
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
            title = { Text("Delete tape?") },
            text = { Text("Removes audio, transcript, bookmarks, and brief from this device.") },
            confirmButton = { Button(onClick = onConfirmDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text("Cancel") } },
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
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Deck")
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
                    text = tape.kind.label.uppercase(),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TapeStatusPill(status = tape.status)
            }
        }
        IconButton(onClick = onRename, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = "Rename tape")
        }
        Box {
            IconButton(onClick = { exportExpanded = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Share, contentDescription = "Export transcript or audio")
            }
            DropdownMenu(expanded = exportExpanded, onDismissRequest = { exportExpanded = false }) {
                ExportFormat.entries.forEach { format ->
                    DropdownMenuItem(
                        text = { Text("${format.label} (.${format.extension})") },
                        onClick = {
                            exportExpanded = false
                            onExport(format)
                        },
                    )
                }
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete tape")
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${TimeCodes.clock(playback.positionMs)} / ${TimeCodes.clock(duration)}",
                    style = StudioMonoText.timecode,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = playback.skipSilence,
                        onClick = onToggleSkipSilence,
                        label = {
                            val savedText = if (savedMs >= 1_000L) " (-${savedMs / 1_000L}s)" else ""
                            Text("Skip silence$savedText")
                        },
                    )
                    AssistChip(
                        onClick = onCycleSpeed,
                        label = { Text("${playback.speed}×", style = StudioMonoText.metric) },
                    )
                }
            }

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
        Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind 10 seconds")
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(52.dp).clickable(enabled = playback.isAudioReady, onClick = onTogglePlayPause),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playback.isPlaying) "Pause playback" else "Play audio",
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
    IconButton(
        onClick = { onSeekTo((playback.positionMs + 10_000L).coerceAtMost(duration)) },
        modifier = Modifier.size(48.dp),
    ) {
        Icon(Icons.Rounded.FastForward, contentDescription = "Forward 10 seconds")
    }
    IconButton(onClick = onNextBookmark, enabled = hasNextBookmark, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.SkipNext, contentDescription = "Jump to next bookmark")
    }
    IconButton(onClick = onQuickBookmark, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Add bookmark at playhead")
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
        AssistChip(onClick = onCustomBookmark, label = { Text("+ Label bookmark") })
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
                            contentDescription = "Delete bookmark ${bm.label}",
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

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "transcript_filter") {
            OutlinedTextField(
                value = filter,
                onValueChange = onFilterChange,
                placeholder = { Text("Filter transcript lines…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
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
            Text("Transcribing offline on-device…", style = MaterialTheme.typography.bodyMedium)
        } else if (hasInstalledModel || tape.isDemo) {
            Button(
                onClick = onTranscribeNow,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Transcribe Locally Now")
            }
            if (isPro) {
                OutlinedButton(
                    onClick = onQueueOvernight,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Queue for Overnight Charging Batch (Pro)")
                }
            }
        } else {
            ProBrassCard {
                Text("No offline speech model installed yet", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text =
                    "Download a 40 MB Vosk offline model once in Model Hub to transcribe " +
                        "all recordings privately on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenModelHub,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Open Offline Model Hub")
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
        title = { Text("Rename Tape") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text("Title") },
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(text) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
