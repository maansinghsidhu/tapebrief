package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.BuildConfig
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.model.ActionItem
import io.appfactory.tapebrief.domain.model.Flashcard
import io.appfactory.tapebrief.domain.model.LectureBrief
import io.appfactory.tapebrief.domain.model.Tape
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.components.TimecodeChip
import io.appfactory.tapebrief.ui.theme.InstrumentSerifFamily
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun BriefTabContent(
    tape: Tape,
    brief: LectureBrief?,
    tier: AppTier,
    isBriefBusy: Boolean,
    hasTranscript: Boolean,
    onEnableProPreview: () -> Unit,
    onGenerateBrief: () -> Unit,
    onToggleActionItem: (Int) -> Unit,
    onExportIcs: () -> Unit,
    onCopyAnkiTsv: (Int) -> Unit = {},
    onSeekTo: (Long) -> Unit,
) {
    if (tier == AppTier.FREE) {
        ProBriefPreviewGate(onEnableProPreview = onEnableProPreview)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BriefHeaderControls(brief, isBriefBusy, hasTranscript, onGenerateBrief) }
        if (brief == null) {
            item { EmptyBriefCard(tape.title, hasTranscript) }
            return@LazyColumn
        }
        if (brief.executiveSummary.isNotEmpty()) item { ExecutiveSummarySection(brief, onSeekTo) }
        if (brief.actionItems.isNotEmpty()) {
            item { ActionItemsSection(brief, onExportIcs, onToggleActionItem, onSeekTo) }
        }
        if (brief.chapters.isNotEmpty()) item { ChaptersSection(brief, onSeekTo) }
        if (brief.flashcards.isNotEmpty()) item { FlashcardsSection(brief, onCopyAnkiTsv, onSeekTo) }
    }
}

@Composable
private fun EmptyBriefCard(title: String, hasTranscript: Boolean) {
    ProBrassCard {
        Text(
            text =
            if (hasTranscript) {
                stringResource(R.string.brief_empty_ready, title)
            } else {
                stringResource(R.string.brief_empty_needs_transcript)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ProBriefPreviewGate(onEnableProPreview: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        ProBrassCard {
            Text(stringResource(R.string.brief_gate_title), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.brief_gate_body),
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
}

@Composable
private fun BriefHeaderControls(
    brief: LectureBrief?,
    isBriefBusy: Boolean,
    hasTranscript: Boolean,
    onGenerateBrief: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onGenerateBrief,
            enabled = !isBriefBusy && hasTranscript,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(
                    if (brief ==
                        null
                    ) {
                        R.string.brief_btn_generate
                    } else {
                        R.string.brief_btn_regenerate
                    },
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        brief?.let {
            Text(
                text = it.engineLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (isBriefBusy) {
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ExecutiveSummarySection(brief: LectureBrief, onSeekTo: (Long) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BriefSectionHeading(stringResource(R.string.brief_section_summary))
        Spacer(modifier = Modifier.height(6.dp))
        ProBrassCard {
            brief.executiveSummary.forEachIndexed { idx, point ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    TimecodeChip(positionMs = point.sourceMs, onClick = { onSeekTo(point.sourceMs) })
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(point.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
                if (idx < brief.executiveSummary.lastIndex) {
                    StudioHairlineDivider(modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionItemsSection(
    brief: LectureBrief,
    onExportIcs: () -> Unit,
    onToggleActionItem: (Int) -> Unit,
    onSeekTo: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
        ) {
            BriefSectionHeading(stringResource(R.string.brief_section_actions))
            OutlinedButton(onClick = onExportIcs, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.brief_btn_export_ics))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        ProBrassCard {
            brief.actionItems.forEachIndexed { index, item ->
                ActionItemRow(
                    item = item,
                    onToggle = { onToggleActionItem(index) },
                    onSeek = { onSeekTo(item.sourceMs) },
                )
                if (index < brief.actionItems.lastIndex) {
                    StudioHairlineDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun ChaptersSection(brief: LectureBrief, onSeekTo: (Long) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BriefSectionHeading(stringResource(R.string.brief_section_chapters))
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            brief.chapters.forEach { chapter ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onSeekTo(chapter.startMs) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TimecodeChip(positionMs = chapter.startMs, onClick = { onSeekTo(chapter.startMs) })
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(chapter.title, style = MaterialTheme.typography.titleMedium)
                        }
                        if (chapter.gist.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = chapter.gist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardsSection(brief: LectureBrief, onCopyAnkiTsv: (Int) -> Unit, onSeekTo: (Long) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copiedCount by remember(brief.flashcards) { mutableStateOf<Int?>(null) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BriefSectionHeading(
                text = stringResource(R.string.brief_section_flashcards),
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = {
                    val tsv = brief.flashcards.joinToString("\n") { "${it.term}\t${it.definition}" }
                    clipboard.setText(AnnotatedString(tsv))
                    copiedCount = brief.flashcards.size
                    onCopyAnkiTsv(brief.flashcards.size)
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.brief_btn_copy_anki))
            }
        }
        copiedCount?.let { count ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.msg_anki_copied, count),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            brief.flashcards.forEach { card ->
                FlashcardItemCard(card = card, onSeek = { onSeekTo(card.sourceMs) })
            }
        }
    }
}

@Composable
private fun BriefSectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style =
        MaterialTheme.typography.headlineSmall.copy(
            fontFamily = InstrumentSerifFamily,
            fontStyle = FontStyle.Italic,
        ),
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ActionItemRow(item: ActionItem, onToggle: () -> Unit, onSeek: () -> Unit) {
    val activeLocale = LocalConfiguration.current.locales[0]
    val dueLabel =
        item.dueEpochDay?.let { epoch ->
            runCatching {
                LocalDate.ofEpochDay(epoch).format(DateTimeFormatter.ofPattern("EEE, MMM d", activeLocale))
            }.getOrNull()
        }
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Checkbox(checked = item.done, onCheckedChange = { onToggle() })
        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimecodeChip(positionMs = item.sourceMs, onClick = onSeek)
                item.owner?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
                dueLabel?.let {
                    Text(
                        stringResource(R.string.brief_action_due_format, it),
                        style = StudioMonoText.metric,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlashcardItemCard(card: Flashcard, onSeek: () -> Unit) {
    var revealed by remember { mutableStateOf(true) }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { revealed = !revealed },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, LocalStudioExtras.current.brassBorder),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(card.term, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TimecodeChip(positionMs = card.sourceMs, onClick = onSeek)
            }
            if (revealed) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = card.definition,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
