package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.domain.time.TimeCodes
import io.appfactory.tapebrief.platform.recorder.RecordingState
import io.appfactory.tapebrief.ui.components.LiveRecorderTape
import io.appfactory.tapebrief.ui.components.NamedBookmarkDialog
import io.appfactory.tapebrief.ui.components.RecLampIndicator
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.theme.StudioMonoText

/**
 * Full-screen Analog Tape Studio deck displayed whenever foreground recording is live.
 */
@Composable
fun LiveRecorderScreen(
    state: RecordingState,
    onUpdateMetadata: (String, TapeKind) -> Unit,
    onDropBookmark: (String?) -> Unit,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    var showBookmarkDialog by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            LiveHeaderSection(state = state, onUpdateMetadata = onUpdateMetadata)
            LiveWaveformSection(state = state)
            LiveTransportDock(
                paused = state.paused,
                onQuickBookmark = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDropBookmark(null)
                },
                onNamedBookmark = { showBookmarkDialog = true },
                onTogglePause = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePause()
                },
                onStopAndSave = {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onStopAndSave()
                },
            )
        }
    }

    if (showBookmarkDialog) {
        NamedBookmarkDialog(
            positionMs = state.elapsedMs,
            onDismiss = { showBookmarkDialog = false },
            onSave = { label ->
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onDropBookmark(label)
                showBookmarkDialog = false
            },
        )
    }
}

@Composable
private fun LiveHeaderSection(state: RecordingState, onUpdateMetadata: (String, TapeKind) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LiveStatusBar(state)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val baseSp = if (maxWidth < 340.dp) 44f else 56f
            val targetSp = (baseSp / fontScale.coerceAtLeast(1f) * fontScale.coerceAtMost(1.15f)).sp
            Text(
                text = TimeCodes.live(state.elapsedMs),
                style = StudioMonoText.liveRecorderCounter.copy(fontSize = targetSp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
        OutlinedTextField(
            value = state.title,
            onValueChange = { onUpdateMetadata(it, state.kind) },
            label = { Text(stringResource(R.string.recorder_title_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TapeKind.entries.forEach { kind ->
                FilterChip(
                    selected = state.kind == kind,
                    onClick = { onUpdateMetadata(state.title, kind) },
                    label = { Text(stringResource(kind.labelRes)) },
                )
            }
        }
    }
}

@Composable
private fun LiveWaveformSection(state: RecordingState) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            LiveRecorderTape(
                recentLevels = state.recentLevels,
                elapsedMs = state.elapsedMs,
                bookmarks = state.bookmarks,
                paused = state.paused,
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            )
        }
        if (state.bookmarks.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.bookmarks.takeLast(6).forEach { bm ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TimecodeChip(positionMs = bm.positionMs, onClick = {})
                        Text(
                            text = bm.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStatusBar(state: RecordingState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RecLampIndicator(active = state.active, paused = state.paused)
            val status =
                stringResource(
                    when {
                        state.paused -> R.string.recorder_status_paused
                        state.isBench -> R.string.recorder_status_bench
                        else -> R.string.recorder_status_rec
                    },
                )
            Text(
                text = status,
                style = StudioMonoText.metric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                text = stringResource(R.string.recorder_format_badge),
                style = StudioMonoText.metric,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun LiveTransportDock(
    paused: Boolean,
    onQuickBookmark: () -> Unit,
    onNamedBookmark: () -> Unit,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onQuickBookmark,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 52.dp),
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.action_add_bookmark))
            }
            OutlinedButton(
                onClick = onNamedBookmark,
                modifier = Modifier.defaultMinSize(minHeight = 52.dp),
            ) {
                Text(stringResource(R.string.recorder_btn_label))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onTogglePause,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 54.dp),
            ) {
                Icon(
                    imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(if (paused) R.string.action_resume else R.string.action_pause))
            }
            val extras = io.appfactory.tapebrief.ui.theme.LocalStudioExtras.current
            Button(
                onClick = onStopAndSave,
                modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 54.dp),
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = extras.recLamp,
                    contentColor = extras.recContent,
                ),
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.recorder_btn_stop_save), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
