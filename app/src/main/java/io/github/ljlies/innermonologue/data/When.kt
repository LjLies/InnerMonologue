// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Works out when a reminder rings from the words the language model copied from the voice note
 * ("tomorrow 11:00", "venerdì 17:00", "in 20 minutes", "15/12", "after tomorrow morning"), in
 * English or Italian. The model is asked for English, but sometimes keeps the speaker's words.
 *
 * Gaps are filled the way people mean them: a day without a time is at 9:00; a time without a
 * day is the next time it comes; "5:00" without "morning" is 17:00 (hours 1 to 6 are taken as
 * afternoon); "evening" is 19:00; a date already past this year is next year's.
 */
object When {
    val DEFAULT_TIME: LocalTime = LocalTime.of(9, 0)

    /** The moment meant by [text], said at [now]; null if there's neither a day nor a time in it. */
    fun parse(text: String, now: LocalDateTime): LocalDateTime? {
        var s = words(text)
        val today = now.toLocalDate()

        // "in 20 minutes", "tra mezz'ora", "in 2 hours": nothing else matters
        relative(s)?.let { return now.plus(it).truncatedTo(ChronoUnit.MINUTES) }

        var date: LocalDate? = null
        var weekday: DayOfWeek? = null
        var next = false
        var yearGiven = true

        fun take(r: Regex): MatchResult? = r.find(s)?.also { s = s.removeRange(it.range).let { t -> " $t " } }

        val span = """(\S+) (days?|giorni|giorno|weeks?|settimane|settimana)"""
        (take(Regex(""" (?:in|tra|fra) $span """)) ?: take(Regex(""" $span (?:later|from now|from today|dopo|da oggi) """)))?.let { m ->
            val n = number(m.groupValues[1]) ?: 1
            date = today.plusDays(if (m.groupValues[2].startsWith("d") || m.groupValues[2].startsWith("g")) n.toLong() else 7L * n)
        }
        if (date == null) take(Regex(""" next week | (?:la )?(?:settimana prossima|prossima settimana) """))?.let { date = today.plusDays(7) }
        if (date == null) take(Regex(""" (?:the )?(?:day )?after tomorrow | dopodomani """))?.let { date = today.plusDays(2) }
        if (date == null) take(Regex(""" tomorrow | domani """))?.let { date = today.plusDays(1) }
        if (date == null) take(Regex(""" (\d{4})-(\d{1,2})-(\d{1,2}) """))?.let { m ->
            date = dateOf(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }
        if (date == null) take(Regex(""" (\d{1,2})[/-](\d{1,2})(?:[/-](\d{2,4}))? """))?.let { m ->
            val y = m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt()?.let { if (it < 100) 2000 + it else it }
            yearGiven = y != null
            date = dateOf(y ?: today.year, m.groupValues[2].toInt(), m.groupValues[1].toInt())
        }
        if (date == null) {
            val month = MONTHS.keys.joinToString("|")
            (take(Regex(""" (\d{1,2})(?:st|nd|rd|th)? (?:of )?($month)\.? """))?.let { it.groupValues[1] to it.groupValues[2] }
                ?: take(Regex(""" ($month)\.? (\d{1,2})(?:st|nd|rd|th)? """))?.let { it.groupValues[2] to it.groupValues[1] })
                ?.let { (d, m) ->
                    yearGiven = false
                    date = dateOf(today.year, MONTHS.getValue(m), d.toInt())
                }
        }
        if (date == null) {
            val days = WEEKDAYS.keys.joinToString("|")
            take(Regex(""" (?:(next|prossim[oa]) )?($days)\w*(?: (next|prossim[oa]))? """))?.let { m ->
                weekday = WEEKDAYS.getValue(m.groupValues[2])
                next = m.groupValues[1].isNotEmpty() || m.groupValues[3].isNotEmpty()
            }
        }
        if (date == null && weekday == null) take(Regex(""" today | oggi """))?.let { date = today }

        val time = if (SAME_TIME.containsMatchIn(s) || Regex(""" this time """).containsMatchIn(s)) now.toLocalTime().truncatedTo(ChronoUnit.MINUTES) else time(s)
        if (date == null && weekday == null) {
            if (time == null) return null
            val at = LocalDateTime.of(today, time)
            return if (at.isAfter(now)) at else at.plusDays(1)
        }
        weekday?.let { wd ->
            var ahead = ((wd.value - today.dayOfWeek.value) + 7) % 7
            if (ahead == 0 && (next || !LocalDateTime.of(today, time ?: DEFAULT_TIME).isAfter(now))) ahead = 7
            date = today.plusDays(ahead.toLong())
        }
        var d = date ?: return null
        if (!yearGiven && d.isBefore(today)) d = d.plusYears(1)
        val at = LocalDateTime.of(d, time ?: DEFAULT_TIME)
        // A time already gone today: the same time tomorrow
        return if (!at.isAfter(now) && d == today) at.plusDays(1) else at
    }

    /**
     * [whenText] with "same time" added when the speaker said "same time tomorrow" ("domani alla
     * stessa ora") and the model left that out, as Gemma does, giving only "tomorrow".
     */
    fun withSameTime(whenText: String, transcript: String): String {
        val said = words(transcript.replace(Regex("[.!?]"), " "))
        val w = words(whenText)
        val untimed = !SAME_TIME.containsMatchIn(w) && relative(w) == null && time(w) == null
        return if (untimed && SAME_TIME.containsMatchIn(said)) "${whenText.trim()} same time" else whenText
    }

    /**
     * [text] folded, between spaces, with the ways of saying an amount of time that the
     * patterns below don't read put in words they do: "a quarter of an hour" is "15 minutes",
     * "ten minutes from now" is "in ten minutes", "a couple of" is "2".
     */
    private fun words(text: String): String {
        var s = " " + fold(text).replace(Regex("[,;]"), " ").replace(Regex("\\s+"), " ") + " "
        for ((from, to) in SAYINGS) s = s.replace(from, to)
        val unit = """(?:minutes?|mins?|hours?|hrs?|minuti|minuto|ore|ora)"""
        s = s.replace(Regex(""" (\S+ $unit) (?:from now|da ora|da adesso) """), " in $1 ")
        return s
    }

    private val SAYINGS = listOf(
        " a couple of " to " 2 ", " couple of " to " 2 ", " un paio di " to " 2 ",
        " three quarters of an hour " to " 45 minutes ", " tre quarti d ora " to " 45 minuti ",
        " a quarter of an hour " to " 15 minutes ", " quarter of an hour " to " 15 minutes ",
        " un quarto d ora " to " 15 minuti ", " quarto d ora " to " 15 minuti ",
    )

    /** "Same time", "stessa ora", "quest'ora": the time the note was said. */
    private val SAME_TIME = Regex(""" (?:same|stessa|stess|quest) (?:time|ora) """)

    /** The time in [s]: "11:00", "8.30", "5 pm", "alle 5", "morning"… null if none. */
    private fun time(s: String): LocalTime? {
        val morning = Regex(""" (morning|mattin[ao]|am|a\.m\.) """).containsMatchIn(s)
        val later = Regex(""" (afternoon|pomeriggio|evening|sera|stasera|tonight|night|notte|stanotte|pm|p\.m\.) """).containsMatchIn(s)
        var h: Int? = null
        var min = 0
        Regex(""" (?:at |alle |ore |h )?(\d{1,2})[:.](\d{2}) """).find(s)?.let { h = it.groupValues[1].toInt(); min = it.groupValues[2].toInt() }
        if (h == null) Regex(""" (\d{1,2}) ?(am|pm|a\.m\.|p\.m\.) """).find(s)?.let { h = it.groupValues[1].toInt() }
        if (h == null) Regex(""" (?:at|alle|ore|h|all) (\S+)(?: (?:o clock|in punto))? """).find(s)?.let { h = number(it.groupValues[1]) }
        if (h == null) Regex(""" (half|quarter) past (\S+) """).find(s)?.let {
            h = number(it.groupValues[2]); min = if (it.groupValues[1] == "half") 30 else 15
        }
        if (h == null) Regex(""" quarter to (\S+) """).find(s)?.let { m -> h = number(m.groupValues[1])?.let { (it + 23) % 24 }; min = 45 }
        if (h == null) Regex(""" (\S+) o clock """).find(s)?.let { h = number(it.groupValues[1]) }
        if (h == null) when {
            Regex(""" (noon|midday|mezzogiorno) """).containsMatchIn(s) -> return LocalTime.NOON
            Regex(""" (midnight|mezzanotte) """).containsMatchIn(s) -> return LocalTime.MIDNIGHT
            Regex(""" (afternoon|pomeriggio) """).containsMatchIn(s) -> return LocalTime.of(15, 0)
            Regex(""" (evening|sera|stasera|tonight) """).containsMatchIn(s) -> return LocalTime.of(19, 0)
            Regex(""" (night|notte|stanotte) """).containsMatchIn(s) -> return LocalTime.of(21, 0)
            morning -> return DEFAULT_TIME
            else -> return null
        }
        var hour = h ?: return null
        if (Regex(""" (e|and a) (mezza|mezzo|half) | half past """).containsMatchIn(s) && min == 0) min = 30
        if (Regex(""" (e|and a) (un )?quarto | quarter past """).containsMatchIn(s) && min == 0) min = 15
        if (hour == 12 && morning && !later) hour = 0
        if (hour in 1..11 && (later || (hour <= 6 && !morning))) hour += 12
        if (hour > 23 || min > 59) return null
        return LocalTime.of(hour, min)
    }

    private fun relative(s: String): java.time.Duration? {
        if (Regex(""" (?:in|tra|fra) (?:half an hour|a half hour|mezz ?ora|mezzora) """).containsMatchIn(s)) return java.time.Duration.ofMinutes(30)
        val m = Regex(""" (?:in|tra|fra) (\S+)(?: (and a half|e mezza|e mezzo))? (minutes?|mins?|minuti|minuto|hours?|hrs?|ore|ora)(?: (and a half|e mezza|e mezzo))? """).find(s) ?: return null
        val n = number(m.groupValues[1]) ?: return null
        val unit = m.groupValues[3]
        val half = m.groupValues[2].isNotEmpty() || m.groupValues[4].isNotEmpty()
        val minutes = if (unit.startsWith("min")) n.toLong() else n * 60L + if (half) 30 else 0
        return java.time.Duration.ofMinutes(minutes)
    }

    private fun dateOf(y: Int, m: Int, d: Int): LocalDate? = runCatching { LocalDate.of(y, m, d) }.getOrNull()

    private fun number(word: String): Int? = word.toIntOrNull() ?: NUMBERS[word]

    private fun fold(s: String): String =
        Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .replace('\'', ' ').replace('’', ' ')

    private val NUMBERS = mapOf(
        "a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
        "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12, "fifteen" to 15,
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "un" to 1, "uno" to 1, "una" to 1, "due" to 2, "tre" to 3, "quattro" to 4, "cinque" to 5, "sei" to 6,
        "sette" to 7, "otto" to 8, "nove" to 9, "dieci" to 10, "undici" to 11, "dodici" to 12, "quindici" to 15,
        "venti" to 20, "trenta" to 30, "quaranta" to 40, "cinquanta" to 50,
    )

    private val WEEKDAYS = mapOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY,
        "lunedi" to DayOfWeek.MONDAY, "martedi" to DayOfWeek.TUESDAY, "mercoledi" to DayOfWeek.WEDNESDAY,
        "giovedi" to DayOfWeek.THURSDAY, "venerdi" to DayOfWeek.FRIDAY, "sabato" to DayOfWeek.SATURDAY,
        "domenica" to DayOfWeek.SUNDAY,
    )

    private val MONTHS = mapOf(
        "january" to 1, "february" to 2, "march" to 3, "april" to 4, "may" to 5, "june" to 6, "july" to 7,
        "august" to 8, "september" to 9, "october" to 10, "november" to 11, "december" to 12,
        "gennaio" to 1, "febbraio" to 2, "marzo" to 3, "aprile" to 4, "maggio" to 5, "giugno" to 6,
        "luglio" to 7, "agosto" to 8, "settembre" to 9, "ottobre" to 10, "novembre" to 11, "dicembre" to 12,
        "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "jun" to 6, "jul" to 7, "aug" to 8, "sep" to 9,
        "oct" to 10, "nov" to 11, "dec" to 12, "gen" to 1, "giu" to 6, "lug" to 7, "ago" to 8, "set" to 9,
        "ott" to 10, "dic" to 12,
    )
}
