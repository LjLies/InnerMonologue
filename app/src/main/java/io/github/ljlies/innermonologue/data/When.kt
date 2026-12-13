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
        if (start < 0) return null
        // The matching brace: F's "in" is an object inside the object
        var depth = 0
        var end = -1
        for (i in start until answer.length) {
            if (answer[i] == '{') depth++
            if (answer[i] == '}' && --depth == 0) { end = i; break }
        }
        if (end < 0) return null
        // Gemma sometimes leaves a time unquoted: "clock": 8:30
        val text = answer.substring(start, end + 1).replace(Regex(""":\s*(\d{1,2}[:.h]\d{2})\s*([,}])"""), """: "$1"$2""")
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return null
        fun num(o: JSONObject, k: String) = o.opt(k)?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        fun num(k: String) = num(o, k)
        fun str(k: String) = o.opt(k)?.takeUnless { it == JSONObject.NULL }?.toString()?.trim().orEmpty()
        val fields = Fields(
            minutesLater = num("minutes_later"), hoursLater = num("hours_later"),
            daysLater = num("days_later").toInt(), weeksLater = num("weeks_later").toInt(),
            weekday = str("weekday"), date = str("date"), clock = str("clock"),
            partOfDay = part(str("part_of_day")), sameTime = str("same_time").lowercase() == "true",
        )
        // Method F: "in" {hours, minutes} counted from now, and "day" said as words. Days and
        // weeks the model puts in "in" as often as in "day" ("in 3 days": {"in": {"days": 3}})
        val later = o.optJSONObject("in")
        fun inN(vararg keys: String) = later?.let { l -> keys.sumOf { num(l, it) } } ?: 0.0
        return fields.copy(
            minutesLater = fields.minutesLater + inN("minutes", "minute"),
            hoursLater = fields.hoursLater + inN("hours", "hour"),
            daysLater = fields.daysLater + inN("days", "day").toInt(),
            weeksLater = fields.weeksLater + inN("weeks", "week").toInt(),
        ).withDay(str("day").lowercase())
    }

    /** [day] as F's model writes it (tomorrow, friday, 15/12, in 3 days, next week), in the fields. */
    private fun Fields.withDay(day: String): Fields {
        if (day.isEmpty()) return this
        DATE.find(day)?.let { return copy(date = it.value) }
        IN_DAYS.find(day)?.let { return copy(daysLater = it.groupValues[1].toInt()) }
        dateInWords(day)?.let { return copy(date = it) }
        return when {
            day in setOf("today", "tonight", "this evening", "this morning") -> this
            "after tomorrow" in day -> copy(daysLater = 2)
            day == "tomorrow" || day.startsWith("tomorrow ") -> copy(daysLater = 1)
            day == "next week" -> copy(weeksLater = 1)
            else -> weekdayOf(day)?.let { copy(weekday = WEEKDAYS[it]) } ?: this
        }
    }

    /**
     * A date the model wrote in words, as "d/m": "december 20th", "20 dicembre", "20. Dezember",
     * a holiday ("christmas eve", "vigilia di Natale"), or a day of the month alone ("15", "the
     * 15th"), which is "15" and taken as the next such day. Null if [day] is none of these.
     */
    private fun dateInWords(day: String): String? {
        HOLIDAYS.entries.firstOrNull { (names, _) -> names.any { it in day } }?.let { return it.value }
        val month = MONTHS.indexOfFirst { names -> names.any { Regex("""(^|[^\p{L}])$it""").containsMatchIn(day) } }
        val n = Regex("""\b(\d{1,2})(?:st|nd|rd|th|\.|º)?\b""").find(day)?.groupValues?.get(1)?.toInt()?.takeIf { it in 1..31 }
        return when {
            month >= 0 && n != null -> "$n/${month + 1}"
            month < 0 && n != null && LONE_DAY.matches(day) -> "$n"
            else -> null
        }
    }

    /** "tonight", which Gemma writes though told not to, is the evening. */
    private fun part(s: String) = s.lowercase().let { if (it == "tonight") "evening" else it }

    /**
     * The weekday in [s]: English, or the name in Italian, French, Spanish or German, which the
     * model sometimes leaves untranslated ("venerdì", "vendredi").
     */
    private fun weekdayOf(s: String): Int? {
        val t = s.lowercase()
        WEEKDAYS.indexOfFirst { it in t }.takeIf { it >= 0 }?.let { return it }
        return WEEKDAY_NAMES.indexOfFirst { names -> names.any { t.startsWith(it) || " $it" in t } }.takeIf { it >= 0 }
    }

    /** The moment [f] means, said at [now]; null if it says nothing, or nothing readable. */
    fun at(f: Fields, now: LocalDateTime): LocalDateTime? {
        if (f.empty) return null
        val later = (f.minutesLater * 60 + f.hoursLater * 3600).toLong()
        val weekday = f.weekday.takeIf { it.isNotBlank() }?.let(::weekdayOf)
        val dated = DATE.find(f.date)
        // A day of the month alone: the next one, this month or the next
        val lone = f.date.trim().toIntOrNull()?.takeIf { dated == null && it in 1..31 }
        if (later > 0 && f.clock.isEmpty() && weekday == null && dated == null && lone == null && f.daysLater == 0) {
            return now.plusSeconds(later).truncatedTo(ChronoUnit.MINUTES)
        }
        var day = now.toLocalDate().plusDays(f.daysLater + 7L * f.weeksLater)
        if (dated != null) {
            val (d, m) = dated.destructured
            day = runCatching { LocalDate.of(now.year, m.toInt(), d.toInt()) }.getOrNull() ?: return null
            if (day < now.toLocalDate()) day = day.plusYears(1)
        }
        if (lone != null) {
            val month = now.toLocalDate().withDayOfMonth(1).let { if (lone < now.dayOfMonth) it.plusMonths(1) else it }
            day = runCatching { month.withDayOfMonth(lone) }.getOrNull() ?: return null
        }
        if (weekday != null) {
            val ahead = (DayOfWeek.of(weekday + 1).value - now.dayOfWeek.value + 7) % 7
            day = now.toLocalDate().plusDays(if (ahead == 0) 7L else ahead.toLong())
        }
        val time = when {
            // "same time", or "this time" written as the clock ("clock": "quest'ora")
            f.sameTime || (f.clock.none { it.isDigit() } && SAME_TIME.containsMatchIn(words(f.clock))) ->
                now.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
            // "midnight" or "noon" written as the clock: the part of the day
            f.clock.isNotEmpty() && CLOCK.find(f.clock) == null && PARTS[f.clock.lowercase()] != null -> PARTS.getValue(f.clock.lowercase())
            f.clock.isNotEmpty() -> {
                val (h, m) = CLOCK.find(f.clock)?.destructured ?: return null
                var hour = h.toInt()
                // 0 is midnight, not an afternoon hour; 12 is noon unless it's midnight
                if (hour in 1..11 && (f.partOfDay in setOf("afternoon", "evening", "night") || (hour <= 6 && f.partOfDay != "morning"))) hour += 12
                if (hour == 12 && f.partOfDay == "midnight") hour = 0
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
        val untimed = !SAME_TIME.containsMatchIn(words(whenText)) && whenText.none { it.isDigit() }
        return if (untimed && SAME_TIME.containsMatchIn(words(transcript))) "${whenText.trim()} same time" else whenText
    }

    /**
     * [f] with [Fields.sameTime] set when the speaker said "this time tomorrow" ("domani a
     * quest'ora", "morgen um diese Zeit") and the model gave no clock (E and F, which answer in
     * fields, not in words that [withSameTime] could add to).
     */
    fun withSameTime(f: Fields, transcript: String): Fields =
        if (f.clock.none { it.isDigit() } && f.minutesLater == 0.0 && f.hoursLater == 0.0 && SAME_TIME.containsMatchIn(words(transcript))) {
            f.copy(sameTime = true)
        } else f

    private fun words(s: String) = " " + s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ") + " "
    private val WEEKDAYS = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")
    private val IN_DAYS = Regex("""in (\d+) days?""")
    private val WEEKDAY_NAMES = listOf(
        listOf("lunedi", "lunedì", "lundi", "lunes", "montag"),
        listOf("martedi", "martedì", "mardi", "martes", "dienstag"),
        listOf("mercoledi", "mercoledì", "mercredi", "miercoles", "miércoles", "mittwoch"),
        listOf("giovedi", "giovedì", "jeudi", "jueves", "donnerstag"),
        listOf("venerdi", "venerdì", "vendredi", "viernes", "freitag"),
        listOf("sabato", "samedi", "sabado", "sábado", "samstag"),
        listOf("domenica", "dimanche", "domingo", "sonntag"),
    )
    private val DATE = Regex("""(\d{1,2})/(\d{1,2})""")
    private val CLOCK = Regex("""(\d{1,2})(?:[:.h](\d{2}))?""")
    private val SAME_TIME = Regex(" (?:same|stessa|stess|quest|questa|diese|même|meme|misma|esta) (?:time|ora|zeit|heure|hora) | this time ")
    private val LONE_DAY = Regex("""(?:the |il |le |el |am |on )?\d{1,2}(?:st|nd|rd|th|\.|º)?""")
    private val MONTHS = listOf(
        listOf("jan", "genn", "janv", "ene", "jän"), listOf("feb", "febbr", "févr", "fevr"), listOf("mar", "mär"),
        listOf("apr", "avr", "abr"), listOf("may", "magg", "mai", "mayo"), listOf("jun", "giu", "juin"),
        listOf("jul", "lug", "juil"), listOf("aug", "ago", "août", "aout"), listOf("sep", "sett"),
        listOf("oct", "ott", "okt"), listOf("nov"), listOf("dec", "dic", "déc", "dez"),
    )
    private val HOLIDAYS = mapOf(
        listOf("christmas eve", "vigilia di natale", "veille de noël", "nochebuena", "heiligabend", "heiliger abend") to "24/12",
        listOf("new year's eve", "new years eve", "san silvestro", "saint-sylvestre", "nochevieja", "silvester") to "31/12",
        listOf("christmas", "natale", "noël", "navidad", "weihnacht") to "25/12",
        listOf("new year", "capodanno", "jour de l'an", "año nuevo", "neujahr") to "1/1",
    )
    private val PARTS = mapOf(
        "morning" to LocalTime.of(9, 0), "afternoon" to LocalTime.of(15, 0), "evening" to LocalTime.of(19, 0),
        "night" to LocalTime.of(21, 0), "noon" to LocalTime.NOON, "midnight" to LocalTime.MIDNIGHT,
    )
}
