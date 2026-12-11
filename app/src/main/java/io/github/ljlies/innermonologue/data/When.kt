// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * When a reminder rings, counted from the parts of it the language model copied from the voice
 * note as JSON fields ([WhenPrompt][io.github.ljlies.innermonologue.ai.WhenPrompt]): the model
 * only reads the words, in any language; the sums are done here (docs/research.md §6).
 *
 * Gaps are filled the way people mean them: a day without a time is at 9:00; a time without a
 * day is the next time it comes; 5 without "morning" is 17:00 (hours 1 to 6 are taken as
 * afternoon); "evening" is 19:00; a date already past this year is next year's.
 */
object When {
    val DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)

    /** The parts of a time, as the model gave them. */
    data class Fields(
        val minutesLater: Double = 0.0,
        val hoursLater: Double = 0.0,
        val daysLater: Int = 0,
        val weeksLater: Int = 0,
        val weekday: String = "",
        val date: String = "",
        val clock: String = "",
        val partOfDay: String = "",
        val sameTime: Boolean = false,
    ) {
        val empty get() = this == Fields()
    }

    /** The first JSON object in the model's [answer], read leniently; null if there's none. */
    fun fields(answer: String): Fields? {
        val start = answer.indexOf('{')
        val end = answer.indexOf('}', start + 1)
        if (start < 0 || end < 0) return null
        // Gemma sometimes leaves a time unquoted: "clock": 8:30
        val text = answer.substring(start, end + 1).replace(Regex(""":\s*(\d{1,2}[:.h]\d{2})\s*([,}])"""), """: "$1"$2""")
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return null
        fun num(k: String) = o.opt(k)?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        fun str(k: String) = o.opt(k)?.takeUnless { it == JSONObject.NULL }?.toString()?.trim().orEmpty()
        return Fields(
            minutesLater = num("minutes_later"), hoursLater = num("hours_later"),
            daysLater = num("days_later").toInt(), weeksLater = num("weeks_later").toInt(),
            weekday = str("weekday"), date = str("date"), clock = str("clock"),
            partOfDay = str("part_of_day").lowercase(), sameTime = str("same_time").lowercase() == "true",
        )
    }

    /** The moment [f] means, said at [now]; null if it says nothing, or nothing readable. */
    fun at(f: Fields, now: LocalDateTime): LocalDateTime? {
        if (f.empty) return null
        val later = (f.minutesLater * 60 + f.hoursLater * 3600).toLong()
        val weekday = WEEKDAYS.indexOfFirst { f.weekday.lowercase().contains(it) }.takeIf { it >= 0 }
        val dated = DATE.find(f.date)
        if (later > 0 && f.clock.isEmpty() && weekday == null && dated == null && f.daysLater == 0) {
            return now.plusSeconds(later).truncatedTo(ChronoUnit.MINUTES)
        }
        var day = now.toLocalDate().plusDays(f.daysLater + 7L * f.weeksLater)
        if (dated != null) {
            val (d, m) = dated.destructured
            day = runCatching { LocalDate.of(now.year, m.toInt(), d.toInt()) }.getOrNull() ?: return null
            if (day < now.toLocalDate()) day = day.plusYears(1)
        }
        if (weekday != null) {
            val ahead = (DayOfWeek.of(weekday + 1).value - now.dayOfWeek.value + 7) % 7
            day = now.toLocalDate().plusDays(if (ahead == 0) 7L else ahead.toLong())
        }
        val time = when {
            f.sameTime -> now.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
            f.clock.isNotEmpty() -> {
                val (h, m) = CLOCK.find(f.clock)?.destructured ?: return null
                var hour = h.toInt()
                if (hour < 12 && (f.partOfDay in setOf("afternoon", "evening", "night") || (hour <= 6 && f.partOfDay != "morning"))) hour += 12
                LocalTime.of(hour % 24, m.ifEmpty { "0" }.toInt().coerceIn(0, 59))
            }
            else -> PARTS[f.partOfDay] ?: DEFAULT_TIME
        }
        var at = day.atTime(time)
        if (at <= now && day == now.toLocalDate() && later == 0L) at = at.plusDays(1)
        return at
    }

    /**
     * [whenText] with "same time" added when the speaker said "same time tomorrow" ("domani alla
     * stessa ora") and the model left that out, as Gemma does, giving only "tomorrow".
     */
    fun withSameTime(whenText: String, transcript: String): String {
        fun words(s: String) = " " + s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ") + " "
        val untimed = !SAME_TIME.containsMatchIn(words(whenText)) && whenText.none { it.isDigit() }
        return if (untimed && SAME_TIME.containsMatchIn(words(transcript))) "${whenText.trim()} same time" else whenText
    }

    private val WEEKDAYS = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")
    private val DATE = Regex("""(\d{1,2})/(\d{1,2})""")
    private val CLOCK = Regex("""(\d{1,2})(?:[:.h](\d{2}))?""")
    private val SAME_TIME = Regex(" (?:same|stessa|stess|quest) (?:time|ora) | this time ")
    private val PARTS = mapOf(
        "morning" to LocalTime.of(9, 0), "afternoon" to LocalTime.of(15, 0), "evening" to LocalTime.of(19, 0),
        "night" to LocalTime.of(21, 0), "noon" to LocalTime.NOON, "midnight" to LocalTime.MIDNIGHT,
    )
}
