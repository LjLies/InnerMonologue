// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import intime.TimeRange
import io.github.ljlies.innerspeech.ai.AskPrompt
import io.github.ljlies.innerspeech.ai.AskedTime
import io.github.ljlies.innerspeech.ai.RangeRequest
import io.github.ljlies.innerspeech.data.Kind
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Reminder
import io.github.ljlies.innerspeech.data.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class RangeRequestTest {
    private val now = LocalDateTime.of(2026, 12, 23, 15, 20) // a Wednesday

    private fun at(day: Int, hour: Int = 9) = LocalDateTime.of(2026, 12, day, hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun note(id: Long, day: Int, title: String, body: String, category: String = "", kind: Kind = Kind.NOTE) =
        Note(id, at(day), title = title, body = body, category = category, stage = Stage.DONE, kind = kind)

    private val notes = listOf(
        note(1, 15, "Washing machine", "It makes a loud noise.", "Home"),
        note(2, 20, "Dentist", "I have the dentist on Thursday at 10.", "Health"),
        note(3, 21, "Tyres", "Book the tyre change on Monday.", "Car"),
        note(4, 22, "Done", "I've done the books.", kind = Kind.COMMAND),
    )
    private val reminders = listOf(
        Reminder(1, 2, "Dentist", at(24, 10)),
        Reminder(2, 3, "Book the tyre change", at(28), state = Reminder.State.CHECK),
        Reminder(3, 1, "Look at the filter", at(16), state = Reminder.State.DONE),
    )

    private fun build(question: String, notes: List<Note> = this.notes, found: List<Long> = emptyList()) =
        RangeRequest.build(question, AskedTime.of(question, notes, reminders, now, found, ZoneOffset.UTC)!!, notes, reminders, ZoneOffset.UTC)

    @Test
    fun givesWhatIsDueAndWhatWasWritten() {
        val r = build("What did I write last week?")!!
        assertEquals(
            """
            Today: Wednesday 23 December 2026 15:20

            Appointments and reminders due from Monday 14 December 2026 to Sunday 20 December 2026:
            [1] Wednesday 16 December 2026 09:00: Look at the filter (done)

            Notes written from Monday 14 December 2026 to Sunday 20 December 2026:
            [2] Tuesday 15 December 2026 · Home: Washing machine
            It makes a loud noise.
            Reminder: Wednesday 16 December 2026 09:00 (done)
            [3] Sunday 20 December 2026 · Health: Dentist
            I have the dentist on Thursday at 10.
            Reminder: Thursday 24 December 2026 10:00 (not done)

            Question: What did I write last week?
            """.trimIndent(),
            r.text,
        )
        assertEquals(listOf(1L, 1L, 2L), r.notes)
        // The Timings log keeps no text of the notes or reminders
        assertTrue(r.logged.contains("[3] 20 Dec 09:00: Dentist"))
        assertFalse(r.logged.contains("Thursday at 10") || r.logged.contains("filter"))
    }

    @Test
    fun aTimeToComeHasNoNotesWritten() {
        val r = build("What are my appointments between tomorrow and next week?")!!
        assertEquals(listOf(2L, 3L), r.notes)
        assertTrue(r.text.contains("due from Thursday 24 December 2026 to Sunday 3 January 2027:\n[1] Thursday 24 December 2026 10:00: Dentist (not done)\n[2]"))
        assertTrue(r.text.contains("Book the tyre change (time not confirmed)"))
        assertFalse(r.text.contains("Notes written"))
    }

    @Test
    fun aDayThatCanBePastOrToComeGivesBoth() {
        val r = build("What do I have on Monday?")!!
        assertTrue(r.text.contains("due on Monday 21 December 2026, already past: none"))
        assertTrue(r.text.contains("due on Monday 28 December 2026, still to come:\n[1]"))
        assertTrue(r.text.contains("Notes written on Monday 21 December 2026, already past:\n[2]"))
    }

    @Test
    fun theTimeUnderstoodIsShown() {
        val t = AskedTime.of("What do I have on Monday?", notes, reminders, now, zone = ZoneOffset.UTC)!!
        assertEquals("on Monday", t.words)
        assertEquals(listOf(true, false), t.readings.map { it.past })
        assertEquals(listOf(emptyList(), listOf(2L)), t.readings.map { r -> r.due.map { it.id } })
        assertEquals(listOf(listOf(3L), emptyList()), t.readings.map { r -> r.written.map { it.id } })
        assertNull(AskedTime.of("When is the dentist?", notes, reminders, now, zone = ZoneOffset.UTC))
    }

    @Test
    fun aFewNotesAreShownBeforeTheAnswer() {
        fun of(question: String, notes: List<Note> = this.notes) = AskedTime.of(question, notes, reminders, now, zone = ZoneOffset.UTC)!!
        val few = of("What did I write last week?")
        // The washing machine has a reminder then too, and is there once
        assertEquals(listOf(1L, 2L), few.candidates)
        assertFalse(few.cut)
        assertEquals(emptyList<Long>(), few.outside().candidates)

        fun many(n: Long) = (1L..n).map { note(it, 14 + (it % 6).toInt(), "T$it", "x") }
        assertEquals(10, of("What did I write last week?", many(10)).candidates.size)
        val eleven = of("What did I write last week?", many(11))
        assertEquals(emptyList<Long>(), eleven.candidates)
        assertTrue(eleven.cut)
        assertEquals(10, eleven.readings.single().writtenRead.size)
    }

    @Test
    fun nothingInTheRangeIsNoRequest() {
        assertNull(build("What did I write three months ago?"))
        // A voice command isn't a note
        assertNull(build("What did I write yesterday?"))
    }

    @Test
    fun manyNotesAreCutToTheOnesFoundAndTheNearest() {
        val many = (1L..40L).map { note(it, 1 + (it % 20).toInt(), "T$it", "x".repeat(2000)) }
        val r = build("What did I write this month?", many, found = listOf(7L, 9L))!!
        assertTrue(r.text.contains("Notes written from Tuesday 1 December 2026 to Thursday 31 December 2026 (10 of 40):"))
        assertTrue(7L in r.notes && 9L in r.notes)
        assertTrue("${r.text.length}", r.text.length < 10 * 500 + 1000)
    }

    @Test
    fun ofTooManyRemindersTheClosestAreRead() {
        val many = (1L..30L).map { Reminder(it, 1, "R$it", at(24 + (it % 7).toInt(), 8 + (it % 10).toInt())) }
        val r = AskedTime.of("What do I have to do between tomorrow and next week?", notes, many, now, zone = ZoneOffset.UTC)!!.readings.single()
        assertEquals(30, r.due.size)
        assertEquals(r.due.map { it.at }.sorted().take(10), r.dueRead.map { it.at })
    }

    @Test
    fun aReadingWithNothingInItIsMostlyNotShown() {
        val all = notes + note(5, 18, "Budget", "The launch moves to March.")
        fun shown(question: String) = AskedTime.of(question, all, reminders, now, zone = ZoneOffset.UTC)!!.shown.map { it.range.from!!.toLocalDate().toString() }
        // LjL's phone, 24 December: not last year's
        assertEquals(listOf("2026-12-24"), shown("Cosa devo fare fra il 24 dicembre e il 7 di gennaio?"))
        // Nor next year's
        assertEquals(listOf("2026-12-15"), shown("What did I say on 15 December?"))
        // Both have something
        assertEquals(listOf("2026-12-21", "2026-12-28"), shown("What do I have on Monday?"))
        // Nothing on the coming Friday, which is the closer
        assertEquals(listOf("2026-12-18", "2026-12-25"), shown("What do I have on Friday?"))
        // Nothing on either: both dates, in words
        assertEquals(listOf("2026-11-03", "2027-11-03"), shown("What did I say on 3 November?"))
    }

    @Test
    fun theModelGetsTheDatesShown() {
        val r = build("Cosa devo fare fra il 24 dicembre e il 7 di gennaio?")!!
        assertTrue(r.text.contains("due from Thursday 24 December 2026 to Thursday 7 January 2027:\n[1]"))
        assertFalse(r.text.contains("2025") || r.text.contains("none"))
    }

    @Test
    fun nothingThenIsSaidBeforeTheQuestion() {
        val question = "Which reminders do I have for the day after tomorrow?"
        val t = AskedTime.of(question, notes, reminders, now, zone = ZoneOffset.UTC)!!
        assertTrue(t.empty)
        assertFalse(AskedTime.of("What do I have on Monday?", notes, reminders, now, zone = ZoneOffset.UTC)!!.empty)
        val about = RangeRequest.nothingThen(t)
        assertTrue(about.startsWith("The question names a time: on Friday 25 December 2026. Nothing is due then and nothing was written then:"))
        val sent = AskPrompt.user(question, notes.take(1), now.toLocalDate(), ZoneOffset.UTC, about)
        assertTrue(sent.endsWith("It makes a loud noise.\n\n$about\n\nQuestion: $question"))
        assertTrue(AskPrompt.logged(question, notes.take(1), ZoneOffset.UTC, about).contains(about))
    }

    @Test
    fun rangesInWords() {
        fun span(from: LocalDateTime?, to: LocalDateTime?) = RangeRequest.span(TimeRange(from, to), now)
        val monday = LocalDateTime.of(2026, 12, 21, 0, 0)
        assertEquals("on Monday 21 December 2026", span(monday, monday.plusDays(1)))
        assertEquals("up to now", span(null, now))
        assertEquals("from Monday 21 December 2026 on", span(monday, null))
        assertEquals("from Monday 21 December 2026 17:00 to Tuesday 22 December 2026 02:00", span(monday.withHour(17), monday.plusHours(26)))
    }

    @Test
    fun theInstructionsAreTheUsualOnesAndTheRange() {
        val lines = AskPrompt.SYSTEM_IN_RANGE.lines()
        assertEquals(AskPrompt.SYSTEM.lines(), listOf(lines[0], lines[2]))
        assertTrue(lines[1].startsWith("The question may be about a time range."))
        assertEquals(3, lines.size)
    }
}
