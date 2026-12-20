// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Night hours (docs/plan.md G3): nobody should be woken by a guess. A time that lands in the
 * night is moved to the day when it was only a bare hour ("alle 2" is 14:00), and waits to be
 * checked when it was meant ("alle 2 di notte", "tra 30 minuti" said late).
 */
object Night {
    /** From [start] to [end], across midnight when [start] is later than [end]. */
    data class Window(val start: LocalTime, val end: LocalTime) {
        operator fun contains(t: LocalTime): Boolean =
            if (start <= end) t >= start && t < end else t >= start || t < end

        /**
         * Said in the night, before it ends: the speaker hasn't slept yet, so "tomorrow" is the
         * day that starts when they wake up, which is already today's date.
         */
        fun notSleptYet(said: LocalDateTime): Boolean {
            val t = said.toLocalTime()
            // Only before 6: later, someone speaking inside a long night is up for the day, and
            // "tomorrow" is tomorrow (LjL's log, 20 December: said at 11:16, set for today)
            return t in this && (start > end || start <= SLEPT_BY) && t < end && t < SLEPT_BY
        }

        companion object {
            val DEFAULT = Window(LocalTime.of(23, 0), LocalTime.of(7, 0))
            private val SLEPT_BY: LocalTime = LocalTime.of(6, 0)
        }
    }

    /** How the time was said, as far as the night matters. */
    enum class Said {
        /** An hour with nothing to say whether it's day or night: "alle 2", "at 6:30". */
        BARE_HOUR,
        /** Meant as said: a part of the day ("di notte", "am"), a 24-hour time ("alle 23"), "this time". */
        EXPLICIT,
        /** Counted from now: "tra 30 minuti", "in 2 hours". */
        FROM_NOW,
        /** A day or a part of the day alone ("domani", "stasera"): the app chose the hour. */
        OTHER,
    }

    /** The time to set, and whether it waits to be checked. */
    data class Outcome(val at: LocalDateTime, val check: Boolean)

    /**
     * What happens to [at], said as [said], with the night [window]:
     * - outside the night: as it is;
     * - a bare hour at night: the same hour 12 hours later ("alle 2" at 02:00 becomes 14:00);
     *   if that is at night too (a night longer than 12 hours), as it is, to be checked;
     * - an hour the app chose (a day alone, "tomorrow", or "morning") that falls in the night before
     *   it ends: half an hour after the night, ringing as set. "Tomorrow" means after waking up;
     *   a "?" there would hold back a reminder that is almost always right (LjL, 20 December);
     * - anything else at night: as it is, to be checked.
     */
    fun place(at: LocalDateTime, said: Said, window: Window): Outcome {
        if (at.toLocalTime() !in window) return Outcome(at, false)
        if (said == Said.BARE_HOUR) {
            val day = at.plusHours(12)
            if (day.toLocalTime() !in window) return Outcome(day, false)
        }
        if (said == Said.OTHER && at.toLocalTime() < window.end) {
            return Outcome(at.toLocalDate().atTime(window.end).plusMinutes(AFTER_NIGHT_MINUTES), false)
        }
        return Outcome(at, true)
    }

    /** How long after the night a reminder goes when the app picks its hour. */
    const val AFTER_NIGHT_MINUTES = 30L

    /** How a time was said, from InTime's parts. */
    fun saidOf(inSpan: Boolean, day: String?, clock: String?, partOfDay: String?, sameTime: Boolean): Said = when {
        sameTime -> Said.EXPLICIT
        clock != null -> {
            val hour = clock.substringBefore(':').toIntOrNull() ?: 12
            if (partOfDay != null || hour == 0 || hour >= 13) Said.EXPLICIT else Said.BARE_HOUR
        }
        partOfDay != null -> if (partOfDay in setOf("night", "midnight")) Said.EXPLICIT else Said.OTHER
        inSpan && day == null -> Said.FROM_NOW
        else -> Said.OTHER
    }

    /** How a time was said, from the model's fields ([When.Fields]). */
    fun saidOf(f: When.Fields): Said = saidOf(
        inSpan = f.minutesLater > 0 || f.hoursLater > 0,
        day = if (f.daysLater > 0 || f.weeksLater > 0 || f.weekday.isNotBlank() || f.date.isNotBlank()) "day" else null,
        clock = Regex("""\d{1,2}(?::\d{2})?""").find(f.clock)?.value?.replace('.', ':'),
        partOfDay = f.partOfDay.ifBlank { null },
        sameTime = f.sameTime,
    )
}
