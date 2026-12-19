// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.data.Kind
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.When
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.data.Night
import io.github.ljlies.innermonologue.work.Understand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UnderstandTest {
    private val context = RuntimeEnvironment.getApplication()
    private val store = NoteStore(context, name = null)
    private val zone = ZoneId.systemDefault()
    private val said = LocalDateTime.of(2026, 12, 10, 15, 20).atZone(zone).toInstant().toEpochMilli()

    private fun note(text: String) = store.get(store.add(Note(0, said, transcript = text, stage = Stage.TIDYING)))!!

    @Test
    fun unknownReminderTimeStartsReviewThirtyMinutesAfterNightEnds() {
        Settings(context).nightEnd = 8 * 60 + 15
        val n = note("Remind me when the parcel arrives.")
        Understand.apply(context, store, n, listOf(Action.Remind("", "Collect the parcel")), emptyList())

        val reminder = store.reminders.value.single()
        assertEquals(Reminder.State.CHECK, reminder.state)
        assertEquals(LocalDateTime.of(2026, 12, 11, 8, 45).atZone(zone).toInstant().toEpochMilli(), reminder.at)
    }

    @Test
    fun remindersAndTodosFromANote() {
        val n = note("remind me tomorrow at eleven to go to the dentist, and I need stamps")
        val command = Understand.apply(
            context, store, n,
            listOf(Action.Remind("tomorrow 11:00", "go to the dentist"), Action.Todo("buy stamps")), emptyList(),
            mapOf(Action.Remind("tomorrow 11:00", "go to the dentist") to When.fields("{\"days_later\": 1, \"clock\": \"11\"}")),
        )
        assertEquals(false, command)
        val r = store.reminders.value.single()
        // Worked out from when the note was recorded
        assertEquals(LocalDateTime.of(2026, 12, 11, 11, 0), LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(r.at), zone))
        assertEquals("Go to the dentist", r.text)
        assertEquals("tomorrow 11:00", r.said)
        assertEquals("Buy stamps", store.todos.value.single().text)
        assertTrue(store.get(n.id)!!.understood)
    }

    @Test
    fun inTimeReadsTheTimeAndSaysWhichWords() {
        val now = LocalDateTime.of(2026, 12, 13, 15, 3)
        // From LjL's log, 13 December: the model gave 19:00
        val f = Understand.inTime("Ricordami che fallire alle 7 meno 10.", "Italian", now)!!
        assertEquals(LocalDateTime.of(2026, 12, 13, 18, 50), f.at)
        assertEquals("alle 7 meno 10", f.words)
        // Language not known: InTime tries its own; one it doesn't read: the model's reading is kept
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0), Understand.inTime("domani alle sei di sera", null, now)!!.at)
        assertNull(Understand.inTime("amanhã às seis", "Portuguese", now))
        assertNull(Understand.inTime("Ho fatto un'altra prova.", "Italian", now))
    }

    @Test
    fun inTimeKeepsToTheTimeAndLeavesTheRestOfTheNote() {
        val now = LocalDateTime.of(2026, 12, 13, 18, 57)
        // From LjL's log, 13 December: "un" was read as one o'clock and the words ran on
        val lunch = Understand.inTime("Ricordami che il 25 dicembre facciamo un pranzo.", "Italian", now)!!
        assertEquals(LocalDateTime.of(2026, 12, 25, 9, 0), lunch.at)
        assertEquals("il 25 dicembre", lunch.words)
        assertEquals("il 25 dicembre", Understand.inTime("Ricordami che il 25 dicembre è Natale.", "Italian", now)!!.words)
        // amounts and things that happened are not when to remind
        assertNull(Understand.inTime("Ricordami di pagare l'IMU, sono 300 euro.", "Italian", now))
        assertNull(Understand.inTime("Ieri alle 5 ho visto Marco, ricordami di richiamarlo.", "Italian", now))
        // said as today but over hours ago: not found, so the reminder waits to be checked
        assertNull(Understand.inTime("Stamattina alle 7 è suonata la sveglia, ricordami di cambiarla.", "Italian", now))
        // how long, alone, is not when
        assertNull(Understand.inTime("Ricordami che la riunione dura un'ora e mezza.", "Italian", now))
        // InTime's best may be how long; the app takes the next time that says when
        val rinse = Understand.inTime("Eine Viertelstunde lang einwirken lassen, in zehn Minuten spülen.", "German", now)!!
        assertEquals(LocalDateTime.of(2026, 12, 13, 19, 7), rinse.at)
        assertEquals("in zehn Minuten", rinse.words)
        // a past time and one to come: the one to come
        assertEquals("domani alle 10", Understand.inTime("Ieri alle 5 ho visto Marco, ricordami domani alle 10 di richiamarlo.", "Italian", now)!!.words)
    }

    @Test
    fun inTimesReadingWinsOverTheModels() {
        val n = note("Ricordami la vigilia di Natale di preparare il pranzo")
        val remind = Action.Remind("{\"day\": \"christmas\", \"part_of_day\": \"evening\"}", "preparare il pranzo", sure = false)
        val f = Understand.Found(LocalDateTime.of(2026, 12, 24, 9, 0), "la vigilia di Natale", "{\"day\": \"24/12\"}")
        Understand.apply(
            context, store, n, listOf(remind), emptyList(),
            mapOf(remind to When.fields(remind.whenText)), mapOf(remind to f),
        )
        val r = store.reminders.value.single()
        assertEquals(LocalDateTime.of(2026, 12, 24, 9, 0), LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(r.at), zone))
        assertEquals("la vigilia di Natale", r.said)
        assertEquals(Reminder.State.PENDING, r.state)
    }

    @Test
    fun noTimeForInTimeMeansTheModelsWaitsToBeChecked() {
        val n = note("Ricordami quando torna Marco di restituirgli il libro")
        val remind = Action.Remind("{\"day\": \"tomorrow\"}", "restituire il libro a Marco")
        Understand.apply(context, store, n, listOf(remind), emptyList(), mapOf(remind to When.fields(remind.whenText)), unsure = setOf(remind))
        assertEquals(Reminder.State.CHECK, store.reminders.value.single().state)
    }

    @Test
    fun anUnsureTimeWaitsToBeChecked() {
        val n = note("remind me sometime tomorrow evening-ish to call Bea, and around noon about the bins")
        Understand.apply(
            context, store, n,
            listOf(Action.Remind("tomorrow evening", "call Bea", sure = false), Action.Remind("whenever", "the bins")), emptyList(),
            mapOf(
                Action.Remind("tomorrow evening", "call Bea", sure = false) to When.fields("{\"days_later\": 1, \"part_of_day\": \"evening\"}"),
                Action.Remind("whenever", "the bins") to When.fields("{}"),
            ),
        )
        val (bea, bins) = store.reminders.value.sortedBy { it.text }
        // The model's guess is kept, to start the dialog from; it doesn't ring until checked
        assertEquals(Reminder.State.CHECK, bea.state)
        assertEquals(LocalDateTime.of(2026, 12, 11, 19, 0), LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(bea.at), zone))
        // A time the model couldn't read: unsure too
        assertEquals(Reminder.State.CHECK, bins.state)
        // Confirmed (or changed): it waits for its time
        store.setReminderTime(bea.id, bea.at)
        assertEquals(Reminder.State.PENDING, store.reminder(bea.id)!!.state)
    }

    @Test
    fun crossingOffByVoiceAndUndo() {
        val list = note("I need to buy the books and call the plumber")
        Understand.apply(context, store, list, listOf(Action.Todo("Buy the books"), Action.Todo("Call the plumber")), emptyList())
        val open = store.openItems()
        assertEquals(2, open.size)
        val books = open.first { it.text == "Buy the books" }
        val cmd = note("I've done that thing about the books, cross it off")
        val command = Understand.apply(context, store, cmd, listOf(Action.Done(listOf(open.indexOf(books) + 1), true)), open)
        assertTrue(command)
        assertEquals(Kind.COMMAND, store.get(cmd.id)!!.kind)
        val crossed = store.todos.value.first { it.id == books.id }
        assertEquals(cmd.id, crossed.doneBy)
        assertEquals(1, store.openItems().size)
        // Undo: the to-do is open again, the command a plain note
        store.clearActions(cmd.id)
        assertNull(store.todos.value.first { it.id == books.id }.done)
        assertEquals(Kind.NOTE, store.get(cmd.id)!!.kind)
        // Deleting the note that made the to-dos deletes them
        store.delete(list.id)
        assertTrue(store.todos.value.isEmpty())
    }

    @Test
    fun unsureCrossingAsksWhich() {
        val list = note("buy milk and eggs")
        Understand.apply(context, store, list, listOf(Action.Todo("Buy milk"), Action.Todo("Buy eggs")), emptyList())
        val open = store.openItems()
        val cmd = note("done that thing I had to buy")
        Understand.apply(context, store, cmd, listOf(Action.Done(listOf(1, 2), false)), open)
        assertEquals(open.map { it.key }.toSet(), store.get(cmd.id)!!.choices.toSet())
        assertEquals(2, store.openItems().size) // nothing crossed off yet
        Understand.choose(store, store.get(cmd.id)!!, setOf(open[0].key))
        assertEquals(1, store.openItems().size)
        assertTrue(store.get(cmd.id)!!.choices.isEmpty())
    }

    @Test
    fun remindersCanBeCrossedOffAndComeBack() {
        val n = note("remind me in 20 minutes to take the pizza out")
        Understand.apply(context, store, n, listOf(Action.Remind("in 20 minutes", "take the pizza out")), emptyList(),
            mapOf(Action.Remind("in 20 minutes", "take the pizza out") to When.Fields(minutesLater = 20.0)))
        val r = store.reminders.value.single()
        val cmd = note("pizza's out")
        Understand.apply(context, store, cmd, listOf(Action.Done(listOf(1), true)), store.openItems())
        assertEquals(Reminder.State.DONE, store.reminders.value.single().state)
        store.undoCrossings(cmd.id)
        // Its time (in 2026) has passed: it's ringing again rather than waiting
        assertEquals(Reminder.State.RINGING, store.reminders.value.single { it.id == r.id }.state)
    }

    @Test
    fun nightHoursThroughInTime() {
        // "domani alle 9" at 01:30, not slept yet: 9:00 the same date
        val f = Understand.inTime("Ricordami domani alle 9 di chiamare il dentista.", "Italian", LocalDateTime.of(2026, 12, 16, 1, 30), Night.Window.DEFAULT)!!
        assertEquals(LocalDateTime.of(2026, 12, 16, 9, 0), f.at)
        assertEquals(Night.Said.BARE_HOUR, f.how)
        // "alle 2 di notte" is meant
        assertEquals(Night.Said.EXPLICIT, Understand.inTime("Ricordami alle 2 di notte di controllare il pane.", "Italian", LocalDateTime.of(2026, 12, 15, 20, 0), Night.Window.DEFAULT)!!.how)
        assertEquals(Night.Said.FROM_NOW, Understand.inTime("Ricordami tra 30 minuti di spegnere il forno.", "Italian", LocalDateTime.of(2026, 12, 15, 23, 40), Night.Window.DEFAULT)!!.how)
    }

    @Test
    fun whatTheCountsCallFor() {
        assertEquals(Understand.Plan.NOTHING, Understand.plan(0, 0, 0))
        assertEquals(Understand.Plan.NOTHING, Understand.plan(0, 0, 2)) // times mentioned, nothing asked
        assertEquals(Understand.Plan.ONE_REMINDER, Understand.plan(1, 0, 1))
        assertEquals(Understand.Plan.ONE_REMINDER, Understand.plan(1, 0, 0)) // to be checked
        assertEquals(Understand.Plan.ONE_TODO, Understand.plan(0, 1, 0))
        assertEquals(Understand.Plan.ASK, Understand.plan(2, 0, 2))
        assertEquals(Understand.Plan.ASK, Understand.plan(1, 1, 1))
        assertEquals(Understand.Plan.ASK, Understand.plan(0, 3, 0))
        // counted 1, but InTime finds two times to come: probably two reminders
        assertEquals(Understand.Plan.ASK, Understand.plan(1, 0, 2))
    }

    @Test
    fun timesToCome() {
        val said = LocalDateTime.of(2026, 12, 13, 15, 0)
        assertEquals(2, Understand.futureTimes("Ricordami alle 5 di chiamare Anna, e alle 7 di prendere le medicine.", "Italian", said))
        assertEquals(1, Understand.futureTimes("Ieri alle 5 ho visto Marco, ricordami domani alle 10 di richiamarlo.", "Italian", said))
        assertEquals(0, Understand.futureTimes("La riunione dura un'ora e mezza.", "Italian", said))
        assertEquals(0, Understand.futureTimes("Lembra-me amanhã às seis.", "Portuguese", said))
    }
}
