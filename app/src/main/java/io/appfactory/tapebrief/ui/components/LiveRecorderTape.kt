package io.appfactory.tapebrief.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.domain.audio.WaveformMath
import io.appfactory.tapebrief.domain.model.Bookmark
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras

/** Breathing burnt-vermilion REC jewel that pulses at 1.2 s while actively recording. */
@Composable
fun RecLampIndicator(active: Boolean, paused: Boolean, modifier: Modifier = Modifier) {
    val extras = LocalStudioExtras.current
    val transition = rememberInfiniteTransition(label = "recLampPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1200), repeatMode = RepeatMode.Reverse),
        label = "recAlpha",
    )

    val lampColor = if (paused) extras.brassDetent else extras.recLamp
    val alpha = if (active && !paused) pulse else 0.75f

    Box(modifier = modifier.size(16.dp)) {
        Canvas(modifier = Modifier.size(16.dp)) {
            if (active && !paused) {
                drawCircle(
                    color = lampColor.copy(alpha = alpha * 0.28f),
                    radius = size.minDimension * 0.50f,
                )
            }
            drawCircle(
                color = lampColor.copy(alpha = alpha),
                radius = size.minDimension * 0.30f,
            )
        }
    }
}

/**
 * Right-to-left scrolling acoustic tape canvas showing hairline VU ticks, live voice bars,
 * and brass bookmark detents moving across the active 12-second tape window.
 */
@Composable
fun LiveRecorderTape(
    recentLevels: List<Float>,
    elapsedMs: Long,
    bookmarks: List<Bookmark>,
    paused: Boolean,
    modifier: Modifier = Modifier,
) {
    val extras = LocalStudioExtras.current
    val outline = MaterialTheme.colorScheme.outline
    val slotCount = VISIBLE_SLOTS
    val windowMs = slotCount * WaveformMath.LEVEL_FRAME_MS

    Canvas(
        modifier =
        modifier
            .fillMaxWidth()
            .height(128.dp),
    ) {
        val midY = size.height / 2f

        // Hairline VU grid lines
        listOf(0.20f, 0.50f, 0.80f).forEach { frac ->
            val y = size.height * frac
            drawLine(
                color = outline.copy(alpha = if (frac == 0.50f) 0.85f else 0.35f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Scrolling bars (newest samples appear adjacent to the recording head)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val step = size.width / slotCount
        val barWidth = (step * 0.62f).coerceAtLeast(1.5.dp.toPx())
        val visible = recentLevels.takeLast(slotCount)
        val startSlot = slotCount - visible.size
        val barColor = if (paused) extras.waveformBar else extras.recLamp.copy(alpha = 0.88f)

        visible.forEachIndexed { i, level ->
            val slot = startSlot + i
            val rawX = slot * step + (step - barWidth) / 2f
            val x = if (isRtl) size.width - rawX - barWidth else rawX
            val halfH = (level.coerceIn(0.04f, 1f) * size.height * 0.42f).coerceAtLeast(2.dp.toPx())
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, midY - halfH),
                size = Size(barWidth, halfH * 2f),
                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
            )
        }

        // Moving brass bookmark ticks inside the visible 12 s window
        val windowStart = (elapsedMs - windowMs).coerceAtLeast(0L)
        bookmarks.forEach { bm ->
            if (bm.positionMs in windowStart..elapsedMs) {
                val ageMs = elapsedMs - bm.positionMs
                val rawX = size.width - (ageMs.toFloat() / windowMs) * size.width
                val directedX = if (isRtl) size.width - rawX else rawX
                val x = directedX.coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                drawLine(
                    color = extras.brassDetent,
                    start = Offset(x, 6.dp.toPx()),
                    end = Offset(x, size.height - 6.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx(),
                )
                drawCircle(
                    color = extras.brassDetent,
                    radius = 4.dp.toPx(),
                    center = Offset(x, 8.dp.toPx()),
                )
            }
        }

        // Stationary recording head line on the trailing edge
        val headX = if (isRtl) 2.dp.toPx() else size.width - 2.dp.toPx()
        drawLine(
            color = extras.playheadNeedle,
            start = Offset(headX, 0f),
            end = Offset(headX, size.height),
            strokeWidth = 2.dp.toPx(),
        )
    }
}

private const val VISIBLE_SLOTS = 120
