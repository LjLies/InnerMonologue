// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.ActionPrompt
import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.data.Kind
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Todo
import io.github.ljlies.innermonologue.data.When
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.data.Night
import io.github.ljlies.innermonologue.work.Understand
import io.github.ljlies.innermonologue.work.whilePending
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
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
    fun suggestionsStayOffTheAgendaUntilPinned() {
        val n = note("Remind me tomorrow to buy milk. I need bread.")
        store.update(n.id) { it.counted(0, 0) }
        Understand.apply(context, store, n, listOf(Action.Remind("tomorrow", "Buy milk"), Action.Todo("Buy bread")), emptyList())
        assertEquals(1, store.reminders.value.size)
        assertEquals(1, store.todos.value.size)
        assertTrue(store.activeReminders.value.isEmpty())
        assertTrue(store.openItems().isEmpty())
        store.update(n.id) { it.copy(pinned = true) }
        assertEquals(2, store.openItems().size)
        assertEquals(false, store.dismissCard(n.id))
        store.update(n.id) { it.copy(pinned = false) }
        assertTrue(store.dismissCard(n.id))
        assertTrue(store.reminders.value.isEmpty())
        assertTrue(store.todos.value.isEmpty())
        assertTrue(store.get(n.id)!!.understood)
    }

    @Test
    fun dismissingASkeletonCancelsOnlyItsRequest() = runBlocking {
        val n = note("Buy milk")
        store.update(n.id) { it.counted(0, 0) }
        val started = CompletableDeferred<Unit>()
        var aborted = false
        withTimeout(5000) {
            launch {
                started.await()
                assertTrue(store.dismissCard(n.id))
            }
            whilePending(store, n.id) {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    aborted = true
                }
            }
        }
        assertTrue(aborted)
        val next = note("Call Anna")
        assertTrue(whilePending(store, next.id) { true })
    }

    @Test
    fun dismissalWinsOverALateModelAnswer() {
        val n = note("Buy milk")
        assertTrue(n.counted(0, 1).pinned)
        assertTrue(n.counted(1, 0).pinned)
        assertTrue(n.counted(null, null).pinned)
        store.update(n.id) { it.counted(0, 0) }
        assertTrue(store.dismissCard(n.id))
        Understand.apply(context, store, n, listOf(Action.Todo("Milk")), emptyList())
        assertTrue(store.todos.value.isEmpty())
    }

    @Test
    fun expansionKeepsCompletedItemsAndChangedTimes() {
        val n = note("Remind me tomorrow to call Anna. Buy milk and bread.")
        val id = store.addReminder(n.id, "Call Anna", said + 12345, "tomorrow")
        val milk = store.addTodo(n.id, "Buy milk")
        store.setTodoDone(milk, true)
        Understand.apply(context, store, n, listOf(Action.Remind("tomorrow", "call Anna"),
            Action.Todo("Buy milk"), Action.Todo("Buy bread")), emptyList(), expand = true)
        assertEquals(said + 12345, store.reminder(id)!!.at)
        assertTrue(store.todos.value.single { it.id == milk }.done != null)
        assertEquals(2, store.todos.value.size)
    }

    @Test
    fun expansionKeepsTheOriginalUntilMoreItemsAreFound() {
        val n = note("Buy milk, bread, butter")
        store.update(n.id) { it.counted(0, 3) }
        store.addTodo(n.id, n.transcript)
        Understand.apply(context, store, n, emptyList(), emptyList(), expand = true)
        assertEquals(n.transcript, store.activeTodos.value.single().text)
        store.update(n.id) { it.copy(understood = false, pinned = false) }
        val split = listOf("Buy milk", "Buy bread", "Buy butter")
        Understand.apply(context, store, n, split.map { Action.Todo(it) }, emptyList(), expand = true)
        assertEquals(split, store.todos.value.map { it.text }.reversed())
        assertEquals(3, store.get(n.id)!!.expectedItems)
        assertTrue(store.activeTodos.value.isEmpty())
    }

    @Test
    fun advanceRemindersUseTheAppointmentDateAndOffsetInEnglishAndItalian() {
        val now = LocalDateTime.of(2026, 12, 1, 10, 0)
        data class Case(val language: String, val text: String, val expected: LocalDateTime, val check: Boolean = false)
        val cases = listOf(
            Case("Italian", "Devo andare dal dentista il 10 Dicember. Ricordamelo un'ora prima",
                LocalDateTime.of(2026, 12, 10, 9, 0), check = true),
            Case("English", "I have a dentist appointment on December 10. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 10, 9, 0), check = true),
            Case("Italian", "Devo andare dal dentista domani alle 3 del pomeriggio, ricordamelo un'ora prima",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("English", "I have a dentist appointment tomorrow at 3 PM. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("English", "Remind me an hour before my dentist appointment tomorrow at 3 PM.",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("Italian", "Devo andare dal dentista alle 15 di domani, ricordamelo mezz'ora prima.",
                LocalDateTime.of(2026, 12, 2, 14, 30)),
            Case("French", "Rendez-vous chez le dentiste demain à 15h. Rappelle-moi une heure avant.",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("German", "Morgen um 15 Uhr ist mein Zahnarzttermin. Erinnere mich eine Stunde vorher.",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("Spanish", "Tengo cita con el dentista mañana a las 15:00. Recuérdame una hora antes.",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("Chinese", "明天下午三点看牙医。提前一小时提醒我。",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("Chinese", "明天下午三點看牙醫，提醒我提早一小時。",
                LocalDateTime.of(2026, 12, 2, 14, 0)),
            Case("Chinese", "一个星期后去理发，提前一天提醒我。",
                LocalDateTime.of(2026, 12, 7, 9, 0)),
            Case("Chinese", "12月10日看牙医，提前一小时提醒我。",
                LocalDateTime.of(2026, 12, 10, 9, 0), check = true),
            Case("Italian", "Tra una settimana devo andare dal parrucchiere, ricordamelo il giorno prima",
                LocalDateTime.of(2026, 12, 7, 9, 0)),
            Case("English", "In a week I have a haircut. Remind me the day before.",
                LocalDateTime.of(2026, 12, 7, 9, 0)),
            Case("English", "The appointment is on December 10 at 12:30 AM. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 9, 23, 30)),
            Case("Italian", "L'appuntamento è il 10 dicembre alle 00:30. Ricordamelo un'ora prima.",
                LocalDateTime.of(2026, 12, 9, 23, 30)),
            Case("English", "The appointment is today at 10:30 AM. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 2, 9, 0), check = true),
            Case("English", "The dentist is tomorrow at 9. The haircut is on Friday at 11. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 2, 9, 0), check = true),
            Case("English", "Remind me an hour before.",
                LocalDateTime.of(2026, 12, 2, 9, 0), check = true),
        )
        for (case in cases) {
            val found = Understand.inTime(case.text, case.language, now)
            assertEquals(case.text, true, found?.advance)
            assertEquals(case.text, case.expected, found?.at)
            assertEquals(case.text, case.check, found?.check)
        }
    }

    @Test
    fun advanceReminderIsCreatedFromTheFirstPassWithNightAndReviewRules() {
        val cases = listOf(
            Triple("The dentist is on December 12. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 12, 9, 0), Reminder.State.CHECK),
            Triple("The dentist is on December 12 at 12:30 AM. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 11, 23, 30), Reminder.State.CHECK),
            Triple("The dentist is on December 12 at 3 PM. Remind me an hour before.",
                LocalDateTime.of(2026, 12, 12, 14, 0), Reminder.State.PENDING),
        )
        for ((text, expected, state) in cases) {
            val n = note(text)
            val ready = store.update(n.id) { it.counted(1, 0).copy(title = "Dentist") }!!
            val reminder = Understand.immediate(context, store, ready, "English") as Reminder
            assertEquals(text, expected.atZone(zone).toInstant().toEpochMilli(), reminder.at)
            assertEquals(text, state, reminder.state)
            assertEquals("Dentist", reminder.text)
            assertTrue(reminder.said.contains("an hour before"))
            assertTrue(reminder.said.contains("December 12"))
        }
    }

    @Test
    fun explicitChineseReminderSurvivesExtractionAndUsesTheAdvanceTime() {
        val n = note("明天下午三点看牙医。提前一小时提醒我。")
        val response = """REMIND: {"day":"tomorrow","clock":"15"} | 看牙医"""
        val actions = ActionPrompt.check(ActionPrompt.parse(response, 0), n.transcript, emptyList())
        val action = actions.single() as Action.Remind
        val found = Understand.inTime(n.transcript, "Chinese", LocalDateTime.of(2026, 12, 10, 15, 20))!!
        Understand.apply(context, store, n, actions, emptyList(),
            times = mapOf(action to When.fields(action.whenText)), found = mapOf(action to found))
        val r = store.reminders.value.single()
        assertEquals(LocalDateTime.of(2026, 12, 11, 14, 0).atZone(zone).toInstant().toEpochMilli(), r.at)
        assertEquals(Reminder.State.PENDING, r.state)
        assertTrue(ActionPrompt.check(actions, "明天下午三点看牙医。", emptyList()).isEmpty())
    }

    @Test
    fun advanceReminderResolutionWinsOverTheModelsAppointmentTime() {
        val n = note("I have a dentist appointment tomorrow at 3 PM. Remind me an hour before.")
        val extracted = Action.Remind("""{"day":"tomorrow","clock":"15","part_of_day":"afternoon"}""", "Dentist appointment")
        val found = Understand.inTime(n.transcript, "English", LocalDateTime.of(2026, 12, 10, 15, 20))!!
        Understand.apply(context, store, n, listOf(extracted), emptyList(),
            times = mapOf(extracted to When.fields(extracted.whenText)), found = mapOf(extracted to found))
        val r = store.reminders.value.single()
        assertEquals(LocalDateTime.of(2026, 12, 11, 14, 0).atZone(zone).toInstant().toEpochMilli(), r.at)
        assertEquals(Reminder.State.PENDING, r.state)
    }

    @Test
    fun immediateAlarmSurvivesRefinementAndEdits() {
        val n = note("Remind me tomorrow at eleven to call Anna.")
        val ready = store.update(n.id) { it.counted(1, 0).copy(title = "Phone call") }!!
        val r = Understand.immediate(context, store, ready, "English") as Reminder
        assertEquals(Reminder.State.PENDING, r.state)
        assertEquals(r, store.activeReminders.value.single())
        Understand.refine(store, r, emptyList())
        assertEquals(r, store.reminder(r.id))
        store.setReminderTime(r.id, r.at + 60000)
        Understand.refine(store, r, listOf(Action.Remind("midnight", "Call Anna")))
        assertEquals(r.copy(at = r.at + 60000, text = "Call Anna"), store.reminder(r.id))
    }

    @Test
    fun aToDoThatARemindBesideItRepeatsIsDropped() {
        val answer = listOf(Action.Todo("milk"), Action.Remind("""{"day": "tomorrow"}""", "milk"), Action.Todo("Call Anna"))
        assertEquals(listOf(answer[1], answer[2]), Understand.withoutTwins(answer))
        val reworded = listOf(Action.Todo("Get milk for tomorrow"), Action.Remind("""{"day": "tomorrow"}""", "Milk"))
        assertEquals(listOf(reworded[1]), Understand.withoutTwins(reworded))
    }

    @Test
    fun aTimedToDoBecomesAReminderToCheckWhenActionsSaysSo() {
        // LjL's ci486 log, 20 December: counted as one to-do, "tomorrow" in it
        val n = note("Domani devo andare a comprare delle scarpe alle 10.")
        val ready = store.update(n.id) { it.counted(0, 1).copy(title = "Comprare scarpe") }!!
        val todo = Understand.immediate(context, store, ready, "Italian") as Todo
        val found = Understand.inTime(n.transcript, "Italian", LocalDateTime.of(2026, 12, 10, 15, 20))!!
        Understand.toReminder(context, store, todo, "Andare a comprare le scarpe", found)
        val r = store.reminders.value.single { it.noteId == n.id }
        assertEquals(Reminder.State.CHECK, r.state)
        assertEquals("Andare a comprare le scarpe", r.text)
        assertEquals(LocalDateTime.of(2026, 12, 11, 10, 0).atZone(zone).toInstant().toEpochMilli(), r.at)
        assertTrue(store.todos.value.none { it.noteId == n.id })
        assertTrue(store.get(n.id)!!.pinned)
        // A to-do already edited stays one
        val m = note("I need to buy shoes tomorrow at 10.")
        val other = Understand.immediate(context, store, store.update(m.id) { it.counted(0, 1).copy(title = "Buy shoes") }!!, "English") as Todo
        store.setTodoText(other.id, "Buy running shoes")
        Understand.toReminder(context, store, other, "Buy shoes", found)
        assertEquals("Buy running shoes", store.todos.value.single { it.noteId == m.id }.text)
        assertTrue(store.reminders.value.none { it.noteId == m.id })
        // The rewording takes the item of its kind beside another
        val milk = Understand.immediate(context, store, store.update(note("I need milk").id) { it.counted(0, 1).copy(title = "Milk") }!!, "English")!!
        Understand.refine(store, milk, listOf(Action.Remind("{}", "Buy milk"), Action.Todo("Buy milk")))
        assertEquals("Buy milk", store.todos.value.single { it.id == milk.id }.text)
    }

    @Test
    fun aToDoShownAtOnceSplitsWhenActionsFindsSeveral() {
        // LjL's ci542 log: counted 1 to-do, ACTIONS answered 2
        val n = note("I need to go to the doctor e devo andare dal dentista.")
        val todo = Understand.immediate(context, store, store.update(n.id) { it.counted(0, 1).copy(title = "Doctor and dentist") }!!, "English") as Todo
        Understand.split(store, todo, listOf("Go to the doctor", "Go to the dentist"))
        assertEquals(listOf("Go to the doctor", "Go to the dentist"), store.todos.value.filter { it.noteId == n.id }.sortedBy { it.id }.map { it.text })
    }

    @Test
    fun immediateTodoKeepsEditsAndMultipleTimesStillNeedExtraction() {
        val n = note("I need milk")
        val ready = store.update(n.id) { it.counted(0, 1).copy(title = "Buy milk") }!!
        val item = Understand.immediate(context, store, ready, "English")!!
        store.setTodoText(item.id, "Buy oat milk")
        Understand.refine(store, item, listOf(Action.Todo("Get milk")))
        assertEquals("Buy oat milk", store.todos.value.single().text)
        val two = note("Ricordami alle 5 di chiamare Anna, e alle 7 di prendere le medicine.")
        assertNull(Understand.immediate(context, store, two.counted(1, 0), "Italian"))
    }
}
