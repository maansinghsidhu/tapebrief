package io.appfactory.tapebrief.domain.audio

import io.appfactory.tapebrief.domain.model.SilenceSpan
import kotlin.math.sqrt

/** Pure-Kotlin acoustic helpers shared by the live recorder, scrubber and silence-skipping player. */
object WaveformMath {
    const val SAMPLE_RATE = 16_000
    const val BYTES_PER_SAMPLE = 2
    const val LEVEL_FRAME_MS = 100L
    const val DEFAULT_SILENCE_THRESHOLD = 0.045f
    const val DEFAULT_MIN_SILENCE_MS = 1_200L
    private const val FULL_SCALE = 32_768f
    private const val VISUAL_GAIN = 3.2f

    /** Root-mean-square level of [count] PCM16 samples normalised to 0..1 (with gentle visual gain). */
    fun level(samples: ShortArray, count: Int = samples.size): Float {
        if (count <= 0) return 0f
        var sum = 0.0
        for (i in 0 until count) {
            val v = samples[i] / FULL_SCALE
            sum += v * v
        }
        return (sqrt(sum / count).toFloat() * VISUAL_GAIN).coerceIn(0f, 1f)
    }

    /** Down-samples a level stream to [buckets] peaks for the scrubber, preserving loud transients. */
    fun downsample(levels: List<Float>, buckets: Int): List<Float> {
        if (levels.isEmpty() || buckets <= 0) return emptyList()
        if (levels.size <= buckets) return levels
        val step = levels.size.toFloat() / buckets
        return List(buckets) { b ->
            val from = (b * step).toInt()
            val to = ((b + 1) * step).toInt().coerceAtMost(levels.size).coerceAtLeast(from + 1)
            var peak = 0f
            for (i in from until to) peak = maxOf(peak, levels[i])
            peak
        }
    }

    /**
     * Detects silent stretches in a per-frame level stream. A span is reported only when it lasts at least
     * [minSilenceMs]; a short guard is kept at each edge so playback never clips the first syllable.
     */
    fun detectSilence(
        levels: List<Float>,
        frameMs: Long = LEVEL_FRAME_MS,
        threshold: Float = DEFAULT_SILENCE_THRESHOLD,
        minSilenceMs: Long = DEFAULT_MIN_SILENCE_MS,
        guardMs: Long = 250L,
    ): List<SilenceSpan> {
        val spans = mutableListOf<SilenceSpan>()
        var runStart = -1
        fun close(endIndex: Int) {
            if (runStart < 0) return
            val start = runStart * frameMs + guardMs
            val end = endIndex * frameMs - guardMs
            if (end - start >= minSilenceMs - 2 * guardMs && end > start) spans += SilenceSpan(start, end)
            runStart = -1
        }
        levels.forEachIndexed { index, value ->
            if (value < threshold) {
                if (runStart < 0) runStart = index
            } else {
                close(index)
            }
        }
        close(levels.size)
        return spans
    }

    /** Inverse of [detectSilence]: the audible windows of a recording of [durationMs]. */
    fun audibleWindows(silences: List<SilenceSpan>, durationMs: Long, maxWindowMs: Long = 25_000L): List<SilenceSpan> {
        val windows = mutableListOf<SilenceSpan>()
        var cursor = 0L
        val sorted = silences.sortedBy { it.startMs }
        for (silence in sorted) {
            if (silence.startMs > cursor) windows += split(cursor, silence.startMs, maxWindowMs)
            cursor = maxOf(cursor, silence.endMs)
        }
        if (durationMs > cursor) windows += split(cursor, durationMs, maxWindowMs)
        return windows
    }

    private fun split(start: Long, end: Long, maxWindowMs: Long): List<SilenceSpan> {
        val out = mutableListOf<SilenceSpan>()
        var s = start
        while (s < end) {
            val e = minOf(end, s + maxWindowMs)
            out += SilenceSpan(s, e)
            s = e
        }
        return out
    }

    fun msToByteOffset(ms: Long): Long {
        val clampedMs = ms.coerceIn(0L, MAX_SAFE_MS)
        return clampedMs * SAMPLE_RATE / 1_000L * BYTES_PER_SAMPLE
    }

    private const val MAX_SAFE_MS = 86_400_000L * 365L // 1 year cap prevents Long overflow

    fun bytesToMs(bytes: Long): Long = bytes / BYTES_PER_SAMPLE * 1_000L / SAMPLE_RATE
}

/** Decides where the silence-skipping transport should jump next. */
object SilenceSkipper {
    /** Returns the position to jump to when [positionMs] falls inside a silent span, else null. */
    fun skipTarget(positionMs: Long, silences: List<SilenceSpan>): Long? =
        silences.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }?.endMs

    /** Total time saved by skipping every detected span. */
    fun savedMs(silences: List<SilenceSpan>): Long = silences.sumOf { it.durationMs }
}
