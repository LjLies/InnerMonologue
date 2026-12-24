// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import intime.InTime
import intime.TimeRange
import io.github.ljlies.innerspeech.data.Kind
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Reminder
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * One reading of the time a question names, with what was due and written then. [past]: the
 * earlier of the two readings of a time that can be the last one or the next ("on Monday").
 * [dueRead] and [writtenRead] are those of them the model is given ([RangeRequest]).
 */
class RangeReading(
    val range: TimeRange, val past: Boolean,
    val due: List<Reminder>, val dueRead: List<Reminder>,
    val written: List<Note>, val writtenRead: List<Note>,
)

/** The time a question names, as the app understood it: what the answer's card shows. */
class AskedTime(
    /** The question's own words for it. */
    val words: String,
    /** Its one reading, or two, the earlier first. */
    val readings: List<RangeReading>,
    val now: LocalDateTime,
    /** The answer wasn't in the range, so it comes from the notes the search found. */
    val outside: Boolean = false,
) {
    fun outside() = AskedTime(words, readings, now, outside = true)

    /** Nothing was due or written then. */
    val empty: Boolean get() = readings.all { it.due.isEmpty() && it.written.isEmpty() }

    /** Everything then was too much for the model, which is given only some. */
    val cut: Boolean get() = readings.any { it.dueRead.size < it.due.size || it.writtenRead.size < it.written.size }

    /**
     * The notes to show while the answer is awaited: all those written then or with a reminder
     * due then, or none if they are more than [MAX_SHOWN] or the answer wasn't among them.
     */
    val candidates: List<Long> by lazy {
        val all = (readings.flatMap { r -> r.due.map { it.noteId } } + readings.flatMap { r -> r.written.map { it.id } }).distinct()
        if (outside || all.size > MAX_SHOWN) emptyList() else all
    }

    companion object {
        private const val MAX_SHOWN = 10

        /**
         * The time [question] names, or null. [found] are the notes the search found, best first:
         * of too many notes written then, the model reads those. Otherwise, of too many notes or
         * reminders it reads some from across the range ([RangeRequest.across]).
         */
        fun of(
            question: String, notes: List<Note>, reminders: List<Reminder>, now: LocalDateTime,
            found: List<Long> = emptyList(), zone: ZoneId = ZoneId.systemDefault(),
        ): AskedTime? {
            val asked = InTime.range(question, null, now) ?: return null
            fun time(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime()
            val written = notes.filter { it.kind == Kind.NOTE && it.displayBody.isNotBlank() }
            val ids = written.mapTo(HashSet()) { it.id }
            val nowMs = now.atZone(zone).toInstant().toEpochMilli()
            val rank = found.withIndex().associate { (i, id) -> id to i }
            val ranges = listOfNotNull(asked.earlier, asked.range)
            // Nothing has been written in a time to come
            val maxNotes = RangeRequest.MAX_NOTES / ranges.count { it.begun(now) }.coerceAtLeast(1)
            val readings = ranges.map { range ->
                val due = reminders.filter { it.noteId in ids && time(it.at) in range }.sortedBy { it.at }
                val then = written.filter { time(it.created) in range }.sortedBy { it.created }
                val hits = then.filter { it.id in rank }.sortedBy { rank[it.id] }.take(maxNotes)
                RangeReading(
                    range, past = range === asked.earlier,
                    due, RangeRequest.across(due, range, RangeRequest.MAX_REMINDERS, nowMs) { it.at },
                    then, (hits + RangeRequest.across(then - hits.toSet(), range, maxNotes - hits.size, nowMs) { it.created }).sortedBy { it.created },
                )
            }
            return AskedTime(question.substring(asked.start, asked.end), readings, now)
        }
    }
}

/** Whether the range has started, so that something can have been written in it. */
fun TimeRange.begun(now: LocalDateTime): Boolean = from?.isBefore(now) != false

/**
 * What the model is given for a question that names a time: the reminders due in the range and
 * the notes written in it, each list under a heading with its dates ([AskPrompt.SYSTEM_IN_RANGE]).
 * When the words can mean a range to come or one in the past ("on Monday"), both are given and
 * each says whether it's past. Everything has a number; a reminder's stands for its note.
 */
class RangeRequest private constructor(
    /** The request. */
    val text: String,
    /** What the Timings log keeps of it: days and titles, as [AskPrompt.logged] does. */
    val logged: String,
    /** The note each number stands for: [1] is the first. */
    val notes: List<Long>,
) {
    private class Item(val note: Long, val text: String, val logged: String)

    companion object {
        /** At most this many reminders for each range, and this many notes in all, for the model's context and time. */
        const val MAX_REMINDERS = 10
        const val MAX_NOTES = 10

        private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)
        private val MOMENT = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy HH:mm", Locale.ENGLISH)
        private val SHORT = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH)

        /** The request for [question] about [time], or null if nothing was due or written then. */
        fun build(question: String, time: AskedTime, notes: List<Note>, reminders: List<Reminder>, zone: ZoneId = ZoneId.systemDefault()): RangeRequest? {
            val now = time.now
            fun time(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime()
            val byId = notes.associateBy { it.id }
            val dueByNote = reminders.groupBy { it.noteId }

            val text = StringBuilder()
            val logged = StringBuilder()
            val items = mutableListOf<Long>()

            // LLM PROMPT: asking the notes: the lists of what was due and written in a time range
            fun section(what: String, reading: RangeReading, all: Int, list: List<Item>) {
                val past = if (time.readings.size == 1) "" else if (reading.past) ", already past" else ", still to come"
                val some = if (all > list.size) " (${list.size} of $all)" else ""
                val heading = "$what ${span(reading.range, now)}$past$some:"
                text.append(heading).append(if (list.isEmpty()) " none\n" else "\n")
                logged.append(heading).append(if (list.isEmpty()) " none\n" else "\n")
                for (item in list) {
                    items += item.note
                    text.append('[').append(items.size).append("] ").append(item.text).append('\n')
                    logged.append('[').append(items.size).append("] ").append(item.logged).append('\n')
                }
                text.append('\n')
            }

            for (reading in time.readings) {
                val list = reading.dueRead.map { r ->
                    Item(r.noteId, "${MOMENT.format(time(r.at))}: ${r.text} (${state(r)})", "${SHORT.format(time(r.at))}: ${byId[r.noteId]?.displayTitle.orEmpty()}")
                }
                section("Appointments and reminders due", reading, reading.due.size, list)
            }
            for (reading in time.readings) if (reading.range.begun(now)) {
                val list = reading.writtenRead
                val chars = if (list.size > MANY) CHARS_OF_MANY else AskPrompt.noteChars(list.size)
                section("Notes written", reading, reading.written.size, list.map { n ->
                    val day = DAY.format(time(n.created))
                    Item(n.id, buildString {
                        append(day)
                        if (n.category.isNotBlank()) append(" · ").append(n.category.trim())
                        append(": ").append(n.displayTitle).append('\n').append(n.displayBody.take(chars).trim())
                        // "The dentist is on Thursday", written on Sunday: the day it means
                        for (r in dueByNote[n.id].orEmpty().take(MAX_REMINDERS_OF_NOTE)) {
                            append("\nReminder: ").append(MOMENT.format(time(r.at))).append(" (").append(state(r)).append(')')
                        }
                    }, "${SHORT.format(time(n.created))}: ${n.displayTitle}")
                })
            }
            if (items.isEmpty()) return null
            val end = "Question: ${question.trim()}"
            return RangeRequest("Today: ${MOMENT.format(now)}\n\n$text$end", "$logged$end", items)
        }

        /**
         * At most [max] of [items], which are in the order of [at] and in [range]: half before now
         * and half after it, places left free on one side going to the other, evenly picked so
         * that they aren't all from the days nearest to now. A side of the range that is open can go
         * back years: there, the nearest.
         */
        internal fun <T> across(items: List<T>, range: TimeRange, max: Int, now: Long, at: (T) -> Long): List<T> {
            if (items.size <= max) return items
            val (past, ahead) = items.partition { at(it) < now }
            val later = minOf(ahead.size, maxOf(max / 2, max - past.size))
            val earlier = minOf(past.size, max - later)
            fun evenly(list: List<T>, n: Int) = when (n) {
                0 -> emptyList()
                1 -> listOf(list[list.size / 2])
                else -> List(n) { list[it * (list.size - 1) / (n - 1)] }
            }
            return (if (range.from == null) past.takeLast(earlier) else evenly(past, earlier)) +
                (if (range.to == null) ahead.take(later) else evenly(ahead, later))
        }

        // LLM PROMPT: asking the notes: added to the ordinary request when nothing was due or written in the time asked about
        /**
         * Without it, the notes found were taken to be about that time: "Which reminders do I have
         * for the day after tomorrow?" got other days' (LjL's log, 24 December;
         * tools/ask_range_test.py, "empty").
         */
        fun nothingThen(time: AskedTime): String {
            val then = time.readings.joinToString(" or ") { span(it.range, time.now) }
            return "The question names a time: $then. Nothing is due then and nothing was written then: the notes above are from other days. " +
                "If the question asks which notes, reminders, appointments or things to do there are for that time, answer only: NOT FOUND. " +
                "If it asks for something else, answer it from the notes above."
        }

        // LLM PROMPT: asking the notes: a reminder's state
        private fun state(r: Reminder) = when (r.state) {
            Reminder.State.DONE -> "done"
            Reminder.State.CHECK -> "time not confirmed"
            Reminder.State.PENDING, Reminder.State.RINGING -> "not done"
        }

        // LLM PROMPT: asking the notes: a range's dates in the headings
        /** The range in words, its last day included: "from Monday 14 December 2026 to Sunday 20 December 2026". */
        internal fun span(r: TimeRange, now: LocalDateTime): String {
            val from = r.from
            val to = r.to
            fun whole(t: LocalDateTime) = t.toLocalTime() == LocalTime.MIDNIGHT
            fun words(t: LocalDateTime) = if (whole(t)) DAY.format(t) else MOMENT.format(t)
            if (to == null) return if (from == null) "at any time" else "from ${words(from)} on"
            val end = if (to == now) "now" else if (whole(to)) DAY.format(to.minusDays(1)) else MOMENT.format(to)
            if (from == null) return "up to $end"
            return if (whole(from) && whole(to) && from.plusDays(1) == to) "on $end" else "from ${words(from)} to $end"
        }

        /** With more notes than this, less of each. */
        private const val MANY = 5
        private const val CHARS_OF_MANY = 400
        private const val MAX_REMINDERS_OF_NOTE = 3
    }
}
