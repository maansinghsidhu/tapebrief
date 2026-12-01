package io.appfactory.tapebrief.domain.time

import java.util.Locale

/** Tabular timecode formatting used across the transcript, exports and citations. */
object TimeCodes {
    private const val MS_PER_SECOND = 1_000L
    private const val SECONDS_PER_MINUTE = 60L
    private const val SECONDS_PER_HOUR = 3_600L

    /** `MM:SS`, or `H:MM:SS` when the position is at least one hour. */
    fun clock(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0) / MS_PER_SECOND
        val hours = totalSeconds / SECONDS_PER_HOUR
        val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /** Always `HH:MM:SS` — used by the live recorder counter so digits never shift. */
    fun live(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0) / MS_PER_SECOND
        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            totalSeconds / SECONDS_PER_HOUR,
            (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE,
            totalSeconds % SECONDS_PER_MINUTE,
        )
    }

    /** SubRip `HH:MM:SS,mmm`. */
    fun srt(ms: Long): String {
        val safe = ms.coerceAtLeast(0)
        val totalSeconds = safe / MS_PER_SECOND
        return String.format(
            Locale.US,
            "%02d:%02d:%02d,%03d",
            totalSeconds / SECONDS_PER_HOUR,
            (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE,
            totalSeconds % SECONDS_PER_MINUTE,
            safe % MS_PER_SECOND,
        )
    }

    /** `[MM:SS]` citation token. */
    fun citation(ms: Long): String = "[${clock(ms)}]"

    /** Human duration such as `1 h 04 min` or `3 min 20 s`. */
    fun duration(ms: Long): String {
        val totalSeconds = ms.coerceAtLeast(0) / MS_PER_SECOND
        val hours = totalSeconds / SECONDS_PER_HOUR
        val minutes = (totalSeconds % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
        val seconds = totalSeconds % SECONDS_PER_MINUTE
        return when {
            hours > 0 -> String.format(Locale.US, "%d h %02d min", hours, minutes)
            minutes > 0 -> String.format(Locale.US, "%d min %02d s", minutes, seconds)
            else -> String.format(Locale.US, "%d s", seconds)
        }
    }

    private val citationRegex = Regex("""\[(\d{1,2}):(\d{2})(?::(\d{2}))?]""")

    /** Parses `[MM:SS]` or `[H:MM:SS]` back to milliseconds, or null. */
    fun parseCitation(token: String): Long? {
        val match = citationRegex.find(token) ?: return null
        val (a, b, c) = match.destructured
        val seconds =
            if (c.isEmpty()) {
                a.toLong() * SECONDS_PER_MINUTE + b.toLong()
            } else {
                a.toLong() * SECONDS_PER_HOUR + b.toLong() * SECONDS_PER_MINUTE + c.toLong()
            }
        return seconds * MS_PER_SECOND
    }
}
