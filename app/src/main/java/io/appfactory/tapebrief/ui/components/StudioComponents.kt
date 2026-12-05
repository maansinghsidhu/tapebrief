package io.appfactory.tapebrief.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.domain.time.TimeCodes
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText

@Composable
fun StudioHairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

/** Compact mirrored waveform sparkline rendered on each tape card in the Deck. */
@Composable
fun MiniWaveformStrip(waveform: List<Float>, modifier: Modifier = Modifier) {
    val extras = LocalStudioExtras.current
    val outline = MaterialTheme.colorScheme.outlineVariant
    val bars = if (waveform.isNotEmpty()) waveform else List(40) { 0.14f }

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(28.dp),
    ) {
        val midY = size.height / 2f
        drawLine(
            color = outline,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 0.8.dp.toPx(),
        )
        val step = size.width / bars.size.coerceAtLeast(1)
        val barWidth = (step * 0.58f).coerceAtLeast(1.2.dp.toPx())
        bars.forEachIndexed { i, amp ->
            val x = i * step + (step - barWidth) / 2f
            val halfH = (amp.coerceIn(0.05f, 1f) * size.height * 0.44f).coerceAtLeast(1.5.dp.toPx())
            drawRoundRect(
                color = extras.waveformBar,
                topLeft = Offset(x, midY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }
    }
}

/** Bespoke reel-to-reel tape deck geometric illustration for the empty Deck bench. */
@Composable
fun ReelToReelIllustration(modifier: Modifier = Modifier) {
    val extras = LocalStudioExtras.current
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.size(width = 216.dp, height = 112.dp)) {
        val w = size.width
        val h = size.height
        val pad = 8.dp.toPx()

        // Brushed cassette housing
        drawRoundRect(
            color = surfaceHigh,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2, h - pad * 2),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(pad, pad),
            size = Size(w - pad * 2, h - pad * 2),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx()),
        )

        val reelY = h * 0.46f
        val leftReelX = w * 0.31f
        val rightReelX = w * 0.69f
        val outerR = 22.dp.toPx()
        val innerR = 7.dp.toPx()

        // Magnetic oxide ribbon connecting both reels
        drawLine(
            color = extras.brassDetent.copy(alpha = 0.72f),
            start = Offset(leftReelX, reelY + outerR - 3.dp.toPx()),
            end = Offset(rightReelX, reelY + outerR - 3.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
        )

        listOf(leftReelX, rightReelX).forEach { rx ->
            drawCircle(color = ink.copy(alpha = 0.14f), radius = outerR, center = Offset(rx, reelY))
            drawCircle(
                color = outline,
                radius = outerR,
                center = Offset(rx, reelY),
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(color = extras.brassDetent, radius = innerR, center = Offset(rx, reelY))
            drawCircle(color = surfaceHigh, radius = 3.dp.toPx(), center = Offset(rx, reelY))
        }

        // Single burnt-vermilion REC cue jewel at the capstan bridge
        drawCircle(
            color = extras.recLamp,
            radius = 4.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.80f),
        )
    }
}

/** Clickable JetBrains Mono [MM:SS] citation pill used across briefs, transcripts, and Voice Vault. */
@Composable
fun TimecodeChip(positionMs: Long, onClick: () -> Unit, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val extras = LocalStudioExtras.current
    val bg =
        if (highlighted) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    val fg =
        if (highlighted) {
            MaterialTheme.colorScheme.onTertiaryContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        }
    val borderColor = if (highlighted) extras.playheadNeedle else extras.brassBorder

    Box(
        modifier =
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraSmall,
            color = bg,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Text(
                text = TimeCodes.citation(positionMs),
                style = StudioMonoText.timecode,
                color = fg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/** Studio card with Pro brass hairline border (`secondary @ 40%`), never gradients. */
@Composable
fun ProBrassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val extras = LocalStudioExtras.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, extras.brassBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun NamedBookmarkDialog(positionMs: Long, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var label by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bookmark_dialog_title, TimeCodes.clock(positionMs))) },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(stringResource(R.string.bookmark_dialog_label)) },
                singleLine = true,
            )
        },
        confirmButton = {
            Button(onClick = { onSave(label) }) { Text(stringResource(R.string.bookmark_dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
