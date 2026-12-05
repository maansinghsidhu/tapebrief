package io.appfactory.tapebrief.domain.brief

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Resolves spoken due-date phrases ("by Friday", "next week", "March 14th") relative to the recording date. */
object DueDateParser {
    private val months =
        listOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december",
        )
    private const val MONTH_PATTERN =
        "(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|" +
            "sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)"
    private val numberWords =
        mapOf(
            "a" to 1,
            "one" to 1,
            "two" to 2,
            "three" to 3,
            "four" to 4,
            "five" to 5,
            "six" to 6,
            "seven" to 7,
            "ten" to 10,
        )

    private val dayAfterTomorrow = Regex("\\bday after tomorrow\\b")
    private val tomorrow = Regex("\\btomorrow\\b")
    private val today = Regex("\\b(today|tonight|end of (the )?day|eod)\\b")
    private val endOfWeek = Regex("\\b(end of (the |this )?week)\\b")
    private val endOfMonth = Regex("\\b(end of (the |this )?month)\\b")
    private val nextWeek = Regex("\\bnext week\\b")
    private val inN = Regex("\\bin (\\d+|a|one|two|three|four|five|six|seven|ten) (day|days|week|weeks)\\b")
    private val weekday = Regex("\\b(next )?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b")
    private val monthDay = Regex("\\b$MONTH_PATTERN\\.? (\\d{1,2})(?:st|nd|rd|th)?\\b")
    private val dayOfMonth = Regex("\\b(\\d{1,2})(?:st|nd|rd|th)? of $MONTH_PATTERN\\b")

    fun parse(sentence: String, recorded: LocalDate): LocalDate? {
        val s = sentence.lowercase()
        return when {
            dayAfterTomorrow.containsMatchIn(s) -> recorded.plusDays(2)
            tomorrow.containsMatchIn(s) -> recorded.plusDays(1)
            today.containsMatchIn(s) -> recorded
            endOfWeek.containsMatchIn(s) -> nextOrSame(recorded, DayOfWeek.FRIDAY)
            endOfMonth.containsMatchIn(s) -> recorded.with(TemporalAdjusters.lastDayOfMonth())
            else -> parseRelative(s, recorded) ?: parseCalendar(s, recorded)
        }
    }

    private fun parseRelative(s: String, recorded: LocalDate): LocalDate? {
        inN.find(s)?.let { m ->
            val rawNum = m.groupValues[1].toIntOrNull() ?: numberWords[m.groupValues[1]] ?: 1
            val n = rawNum.coerceIn(1, MAX_RELATIVE_OFFSET)
            return if (m.groupValues[2].startsWith("week")) {
                recorded.plusWeeks(n.coerceAtMost(MAX_RELATIVE_WEEKS).toLong())
            } else {
                recorded.plusDays(n.toLong())
            }
        }
        weekday.find(s)?.let { m ->
            val day = DayOfWeek.valueOf(m.groupValues[2].uppercase())
            val next = recorded.with(TemporalAdjusters.next(day))
            return if (m.groupValues[1].isNotBlank() && next.isBefore(recorded.plusDays(4))) next.plusWeeks(1) else next
        }
        if (nextWeek.containsMatchIn(s)) return recorded.plusWeeks(1)
        return null
    }

    private fun parseCalendar(s: String, recorded: LocalDate): LocalDate? {
        val tokens =
            monthDay.find(s)?.let { it.groupValues[1] to it.groupValues[2] }
                ?: dayOfMonth.find(s)?.let { it.groupValues[2] to it.groupValues[1] }
        val month = tokens?.let { (m, _) -> months.indexOfFirst { it.startsWith(m.take(3)) } + 1 } ?: 0
        val day = tokens?.second?.toIntOrNull() ?: 0
        val candidate =
            if (month in 1..12 && day in 1..31) {
                runCatching { LocalDate.of(recorded.year, month, day) }.getOrNull()
            } else {
                null
            }
        return candidate?.let { if (it.isBefore(recorded)) it.plusYears(1) else it }
    }

    private fun nextOrSame(from: LocalDate, day: DayOfWeek): LocalDate = from.with(TemporalAdjusters.nextOrSame(day))

    private const val MAX_RELATIVE_OFFSET = 3_650
    private const val MAX_RELATIVE_WEEKS = 520
}
