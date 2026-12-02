package io.appfactory.tapebrief.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.domain.model.SilenceSpan
import io.appfactory.tapebrief.domain.time.TimeCodes
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioPaletteExtras
import kotlin.math.abs

/**
 * Tactile acoustic waveform scrubber with mirrored bars, silence shading, phosphor-teal playhead needle,
 * and tape-oxide brass bookmark detents that swell and tick haptically as you scrub across them.
 */
@Composable
fun WaveformScrubber(
    waveform: List<Float>,
    durationMs: Long,
    positionMs: Long,
    bookmarks: List<Bookmark>,
    silences: List<SilenceSpan>,
    showSilenceMask: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    height: Dp = 84.dp,
) {
    val extras = LocalStudioExtras.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val haptic = LocalHapticFeedback.current

    val safeDuration = durationMs.coerceAtLeast(1L)
    val bars = remember(waveform) { if (waveform.isNotEmpty()) waveform else List(DEFAULT_BARS) { 0.14f } }

    var dragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableLongStateOf(positionMs) }
    val detentThresholdMs = (safeDuration / DETENT_DIVISOR).coerceIn(MIN_DETENT_MS, MAX_DETENT_MS)
    val displayedMs = if (dragging) dragPositionMs else positionMs.coerceIn(0L, safeDuration)
    val activeBookmark = bookmarks.firstOrNull { abs(it.positionMs - displayedMs) <= detentThresholdMs }
    val detentScale by animateFloatAsState(
        targetValue = if (activeBookmark != null) 1.55f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "bookmarkDetentSwell",
    )
    val nextBookmark = bookmarks.sortedBy { it.positionMs }.firstOrNull { it.positionMs > displayedMs + 250L }
    val fraction = (displayedMs.toFloat() / safeDuration).coerceIn(0f, 1f)

    val data =
        ScrubberData(
            bars = bars,
            safeDuration = safeDuration,
            fraction = fraction,
            bookmarks = bookmarks,
            activeBookmarkId = activeBookmark?.id,
        )
    val style =
        ScrubberStyle(
            detentScale = detentScale,
            silences = silences,
            showSilenceMask = showSilenceMask,
            outlineColor = outlineColor,
            extras = extras,
        )

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(height)
            .scrubberSemantics(displayedMs, safeDuration, fraction, nextBookmark, onSeek)
            .scrubberPointerInput(
                safeDuration = safeDuration,
                bookmarks = bookmarks,
                detentThresholdMs = detentThresholdMs,
                haptic = haptic,
                hapticsEnabled = hapticsEnabled,
                onSeek = onSeek,
                onDragState = { active, pos ->
                    dragging = active
                    dragPositionMs = pos
                },
            ),
    ) {
        drawScrubberTrack(data, style)
    }
}

private class ScrubberData(
    val bars: List<Float>,
    val safeDuration: Long,
    val fraction: Float,
    val bookmarks: List<Bookmark>,
    val activeBookmarkId: Long?,
)

private class ScrubberStyle(
    val detentScale: Float,
    val silences: List<SilenceSpan>,
    val showSilenceMask: Boolean,
    val outlineColor: Color,
    val extras: StudioPaletteExtras,
)

private fun Modifier.scrubberSemantics(
    displayedMs: Long,
    safeDuration: Long,
    fraction: Float,
    nextBookmark: Bookmark?,
    onSeek: (Long) -> Unit,
): Modifier = semantics {
    contentDescription = "Audio waveform scrubber"
    stateDescription = "${TimeCodes.clock(displayedMs)} of ${TimeCodes.clock(safeDuration)}"
    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
    if (nextBookmark != null) {
        customActions =
            listOf(
                CustomAccessibilityAction("Jump to next bookmark (${nextBookmark.label})") {
                    onSeek(nextBookmark.positionMs)
                    true
                },
            )
    }
}

@Composable
private fun Modifier.scrubberPointerInput(
    safeDuration: Long,
    bookmarks: List<Bookmark>,
    detentThresholdMs: Long,
    haptic: HapticFeedback,
    hapticsEnabled: Boolean,
    onSeek: (Long) -> Unit,
    onDragState: (Boolean, Long) -> Unit,
): Modifier {
    val latestDuration by rememberUpdatedState(safeDuration)
    val latestBookmarks by rememberUpdatedState(bookmarks)
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    var lastDetentId by remember { mutableLongStateOf(-1L) }

    return pointerInput(safeDuration, bookmarks) {
        detectTapGestures { offset ->
            val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
            val target = (ratio * latestDuration).toLong()
            val snapped = snapBookmark(target, latestBookmarks, detentThresholdMs)
            if (snapped != null) {
                if (latestHapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                latestOnSeek(snapped.positionMs)
            } else {
                latestOnSeek(target)
            }
        }
    }.pointerInput(safeDuration, bookmarks) {
        var latestPos = 0L
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                latestPos = (ratio * latestDuration).toLong()
                lastDetentId = -1L
                onDragState(true, latestPos)
            },
            onHorizontalDrag = { change, _ ->
                change.consume()
                val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                latestPos = (ratio * latestDuration).toLong()
                onDragState(true, latestPos)
                val hit = snapBookmark(latestPos, latestBookmarks, detentThresholdMs)
                if (hit != null && hit.id != lastDetentId) {
                    lastDetentId = hit.id
                    if (latestHapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                } else if (hit == null) {
                    lastDetentId = -1L
                }
                latestOnSeek(latestPos)
            },
            onDragEnd = {
                onDragState(false, latestPos)
                if (latestHapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                snapBookmark(latestPos, latestBookmarks, detentThresholdMs)?.let { latestOnSeek(it.positionMs) }
            },
            onDragCancel = { onDragState(false, latestPos) },
        )
    }
}

private fun DrawScope.drawScrubberTrack(data: ScrubberData, style: ScrubberStyle) {
    val midY = size.height / 2f
    val barAreaHeight = size.height * 0.68f
    if (style.showSilenceMask) {
        style.silences.forEach { span ->
            val startX = (span.startMs.toFloat() / data.safeDuration) * size.width
            val endX = (span.endMs.toFloat() / data.safeDuration) * size.width
            if (endX > startX) {
                drawRect(
                    color = style.extras.silenceMask,
                    topLeft = Offset(startX, size.height * 0.14f),
                    size = Size(endX - startX, barAreaHeight),
                )
            }
        }
    }
    drawLine(style.outlineColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
    val step = size.width / data.bars.size.coerceAtLeast(1)
    val barWidth = (step * 0.62f).coerceAtLeast(1.5.dp.toPx())
    data.bars.forEachIndexed { idx, amp ->
        val x = idx * step + (step - barWidth) / 2f
        val barColor =
            if ((idx + 0.5f) / data.bars.size <= data.fraction) {
                style.extras.waveformActive
            } else {
                style.extras.waveformBar
            }
        val halfH = (amp.coerceIn(0.05f, 1f) * barAreaHeight * 0.5f).coerceAtLeast(2.dp.toPx())
        drawRoundRect(barColor, Offset(x, midY - halfH), Size(barWidth, halfH * 2f), CornerRadius(1.dp.toPx()))
    }
    data.bookmarks.forEach { bm ->
        val bx = ((bm.positionMs.toFloat() / data.safeDuration).coerceIn(0f, 1f)) * size.width
        val isHighlighted = data.activeBookmarkId == bm.id
        val radius = (if (isHighlighted) 4.dp * style.detentScale else 3.5.dp).toPx()
        drawLine(
            color = style.extras.brassDetent.copy(alpha = if (isHighlighted) 1f else 0.72f),
            start = Offset(bx, 4.dp.toPx()),
            end = Offset(bx, size.height - 4.dp.toPx()),
            strokeWidth = (if (isHighlighted) 1.8.dp else 1.dp).toPx(),
        )
        drawCircle(style.extras.brassDetent, radius = radius, center = Offset(bx, 6.dp.toPx()))
    }
    val playheadX = (data.fraction * size.width).coerceIn(1.dp.toPx(), size.width - 1.dp.toPx())
    val needle = style.extras.playheadNeedle
    drawLine(needle, Offset(playheadX, 2.dp.toPx()), Offset(playheadX, size.height - 2.dp.toPx()), 2.dp.toPx())
    val capHalf = 4.dp.toPx()
    val capPath =
        Path().apply {
            moveTo(playheadX - capHalf, 0f)
            lineTo(playheadX + capHalf, 0f)
            lineTo(playheadX, 6.dp.toPx())
            close()
        }
    drawPath(capPath, color = needle)
}

private fun snapBookmark(positionMs: Long, bookmarks: List<Bookmark>, thresholdMs: Long): Bookmark? = bookmarks
    .minByOrNull { abs(it.positionMs - positionMs) }
    ?.takeIf { abs(it.positionMs - positionMs) <= thresholdMs }

private const val DEFAULT_BARS = 64
private const val DETENT_DIVISOR = 60L
private const val MIN_DETENT_MS = 450L
private const val MAX_DETENT_MS = 2_400L
