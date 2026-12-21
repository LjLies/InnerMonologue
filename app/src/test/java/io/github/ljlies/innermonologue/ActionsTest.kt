// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.ActionPrompt
import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.data.When
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class) // for org.json
class ActionsTest {
    // Thursday 10 December 2026, 15:20
    private val now = LocalDateTime.of(2026, 12, 10, 15, 20)

    private fun at(json: String) = When.fields(json)?.let { When.at(it, now) }
    private fun t(d: Int, h: Int, m: Int = 0, month: Int = 12, y: Int = 2026) = LocalDateTime.of(y, month, d, h, m)

    @Test
    fun readsActionsWrittenAsJsonAndDropsJsonWithoutText() {
        // Gemma's quirk on LjL's phone: the whole reminder as one object, keyed by the format
        // line's "what to remind" (alpha8-ci252 and later)
        val output = """
            REMIND: {"what to remind":"ask about GitLab"}
            REMIND: {"what to remind": "Call Anna", "day": "tomorrow", "clock": "10"}
            REMIND: {"what to remind":"a | b"}
            REMIND: {} | {"text":"Call the bank"}
            TODO: {"text":"Buy milk"}
            REMIND: {"day": "tomorrow"}
            REMIND: {"day": "tomorrow"} | {"clock": "9"}
            TODO: {"items": ["a", "b"]}
            REMIND: {} | Collect the parcel
            TODO: Buy stamps
        """.trimIndent()
        val actions = ActionPrompt.parse(output, 0)
        assertEquals(
            listOf(
                Action.Remind("{}", "ask about GitLab"),
                Action.Remind("""{"day":"tomorrow","clock":"10"}""", "Call Anna"),
                Action.Remind("{}", "a | b"),
                Action.Remind("{}", "Call the bank"),
                Action.Todo("Buy milk"),
                Action.Remind("""{"day":"tomorrow"}""", ""),
                Action.Remind("{}", "Collect the parcel"),
                Action.Todo("Buy stamps"),
            ),
            actions,
        )
        // The time beside the text is read as any other
        assertEquals(t(11, 10), at(actions[1].let { (it as Action.Remind).whenText }))
    }

    @Test
    fun theToDoPromptIsTheOneTried() {
        // Method F with the reframed first line, measured on 56 notes (docs/results/lists/), word
        // for word
        val tried = javaClass.getResource("/todo-tested-prompt.txt")!!.readText().trim()
        assertEquals(tried, ActionPrompt.system(ActionPrompt.TimeMethod.F).trim())
    }

    @Test
    fun expansionHintOnlyOnRequest() {
        for ((language, verb, items) in listOf(
            Triple("English", "Buy", listOf("milk", "bread", "butter")),
            Triple("Italian", "Comprare", listOf("latte", "pane", "burro")),
        )) {
            val text = "$verb " + items.joinToString()
            val plain = "Voice note, in $language:\n$text"
            assertEquals(plain, ActionPrompt.user(text, language))
            val hint = ActionPrompt.user(text, language, ActionPrompt.Hint.Expected(0, 3))
            assertTrue(hint.startsWith("This voice note was counted as having 0 reminders and 3 to-dos"))
            assertTrue(hint.endsWith(plain))
            val response = items.joinToString("\n") { "TODO: $verb $it" }
            assertEquals(items.map { Action.Todo("$verb $it") },
                ActionPrompt.check(ActionPrompt.parse(response, 0), text, emptyList()))
        }
    }

    @Test
    fun suggestionsAndCountsGoBeforeTheNote() {
        val note = "Have an appointment to morrow with a dentist at 15."
        val plain = "Voice note, in English:\n$note"
        assertEquals(ActionPrompt.SUGGEST + "\n\n" + plain, ActionPrompt.user(note, "English", ActionPrompt.Hint.Suggest))
        val counted = ActionPrompt.user(note, "English", ActionPrompt.Hint.Expected(1, 1))
        assertTrue(counted.startsWith("This voice note was counted as having 1 reminder and 1 to-do,"))
        assertTrue(counted.endsWith(plain))
        // An unknown count (-1) is said as none
        assertTrue(ActionPrompt.user(note, "English", ActionPrompt.Hint.Expected(2, -1)).startsWith("This voice note was counted as having 2 reminders and 0 to-dos,"))
    }

    @Test
    fun aReminderNobodyAskedForStaysWhenWanted() {
        // LjL's log, 20 December: tidying counted nothing, Gemma answered a reminder, and it was dropped
        val note = "Have an appointment to morrow with a dentist at 15."
        val actions = ActionPrompt.parse("""REMIND: {"day": "tomorrow", "clock": "3"} | Have an appointment to a dentist""", 0)
        assertTrue(ActionPrompt.check(actions, note, emptyList()).isEmpty())
        assertEquals(actions, ActionPrompt.check(actions, note, emptyList(), reminders = true))
    }

    @Test
    fun countsWhatTheModelRead() {
        // Fields as Gemma wrote them in the JSON test (docs/results/time/json.log), as
        // tools/time_test.py resolve() counts them
        assertEquals(t(11, 11), at("""{"days_later": 1, "clock": "11"}"""))
        assertEquals(t(11, 17), at("""{"weekday": "friday", "clock": "5"}"""))
        assertEquals(t(10, 15, 40), at("""{"minutes_later": 20}"""))
        assertEquals(t(16, 19), at("""{"weekday": "wednesday", "part_of_day": "evening"}"""))
        assertEquals(t(15, 9), at("""{"date": "15/12"}"""))
        assertEquals(t(12, 9), at("""{"days_later": 2, "part_of_day": "morning"}"""))
        assertEquals(t(10, 19), at("""{"clock": 7, "part_of_day": "evening"}"""))
        assertEquals(t(11, 8, 30), at("""{"days_later": 1, "clock": "8:30"}"""))
        assertEquals(t(10, 16, 5), at("""{"minutes_later": 45}"""))
        assertEquals(t(10, 16, 50), at("""{"hours_later": 1, "minutes_later": 30}"""))
        assertEquals(t(10, 16, 50), at("""{"hours_later": 1.5}"""))
        assertEquals(t(10, 23), at("""{"clock": "23", "part_of_day": "midnight"}"""))
        assertEquals(t(17, 15, 20), at("""{"weeks_later": 1, "same_time": true}"""))
        assertEquals(t(11, 15, 20), at("""{"days_later": 1, "same_time": "true"}"""))
        assertEquals(t(12, 12), at("""{"weekday": "saturday", "clock": "12", "part_of_day": "noon"}"""))
        assertEquals(t(10, 21, 15), at("""{"clock": "9:15", "part_of_day": "evening"}"""))
        assertEquals(t(11, 17), at("""{"weekday": "friday", "clock": "17h"}"""))
    }

    @Test
    fun gapsFilledAsMeant() {
        assertEquals(t(10, 18), at("""{"clock": "18"}""")) // still to come today
        assertEquals(t(17, 18), at("""{"weekday": "thursday", "clock": "18"}""")) // a weekday is never today
        assertEquals(t(11, 17), at("""{"days_later": 1, "clock": "5"}""")) // 5 without "morning" is 17:00
        assertEquals(t(11, 5), at("""{"days_later": 1, "clock": "5", "part_of_day": "morning"}"""))
        assertEquals(t(11, 9), at("""{"days_later": 1}""")) // no time: 9:00
        assertEquals(t(11, 11), at("""{"clock": "11"}""")) // already past today: tomorrow
        assertEquals(t(5, 9, month = 1, y = 2027), at("""{"date": "5/1"}""")) // already past this year
        assertEquals(t(11, 8, 30), at("""{"days_later": 1, "clock": 8:30, "part_of_day": "morning"}""")) // unquoted, as Gemma writes it
        assertEquals(t(11, 9), at("""Sure! ```json\n{"days_later": 1}\n```"""))
        assertNull(at("{}"))
        assertNull(at("""{"clock": "soon"}"""))
        assertNull(at("tomorrow"))
    }

    @Test
    fun sameTime() {
        // Gemma writes only "tomorrow"; the app puts back what was said
        assertEquals("tomorrow same time", When.withSameTime("tomorrow", "Remember to check again this thing same time tomorrow"))
        assertEquals("domani same time", When.withSameTime("domani", "ricordami domani a quest'ora di richiamare Paolo"))
        assertEquals("tomorrow 11:00", When.withSameTime("tomorrow 11:00", "same time as Anna, tomorrow at eleven"))
        assertEquals("tomorrow", When.withSameTime("tomorrow", "remind me tomorrow to call Anna"))
        // "Remember to…" asks for a reminder too
        assertTrue(ActionPrompt.asksToRemind("Remember to check again this thing same time tomorrow"))
        assertTrue(ActionPrompt.asksToRemind("Don't forget the keys tomorrow morning"))
    }

    @Test
    fun timeMethodsChangeTheInstructions() {
        val m = ActionPrompt.TimeMethod.entries
        assertEquals(ActionPrompt.SYSTEM, ActionPrompt.system(m[0]))
        assertTrue("as the speaker said them" in ActionPrompt.system(ActionPrompt.TimeMethod.D))
        assertTrue("minutes_later" in ActionPrompt.system(ActionPrompt.TimeMethod.E))
        assertTrue("REMIND: {when as JSON} | what" in ActionPrompt.system(ActionPrompt.TimeMethod.E))
        // E's answer: the JSON is the "when"
        val a = ActionPrompt.parse("""REMIND: {"minutes_later": 45} | controllare il modello""", 0).single() as Action.Remind
        assertEquals(t(10, 16, 5), at(a.whenText))
    }

    @Test
    fun readsTheAnswer() {
        val answer = """
            DONE: 5
            REMIND: lunedì prossimo 09:00 | mandare la fattura a Luca
            TODO: comprare il latte
            TODO: None
            DONE: 0
            DONE: 3? 4?
            * **TODO:** Buy stamps.
        """.trimIndent()
        assertEquals(
            listOf(
                Action.Done(listOf(5), true),
                Action.Remind("lunedì prossimo 09:00", "mandare la fattura a Luca"),
                Action.Todo("comprare il latte"),
                Action.Done(listOf(3, 4), false),
                Action.Todo("Buy stamps"),
            ),
            ActionPrompt.parse(answer, openCount = 6),
        )
        assertEquals(emptyList<Action>(), ActionPrompt.parse("NONE", 3))
        // Numbers beyond the list are dropped
        assertEquals(emptyList<Action>(), ActionPrompt.parse("DONE: 1", 0))
        // Several sure numbers on one line: each crossed off
        assertEquals(listOf(Action.Done(listOf(3), true), Action.Done(listOf(4), true)), ActionPrompt.parse("DONE: 3, 4", 6))
    }

    @Test
    fun aQuestionMarkMeansUnsure() {
        assertEquals(
            listOf(Action.Remind("tomorrow evening", "Call Bea", sure = false), Action.Remind("friday 17:00", "Pay the rent")),
            ActionPrompt.parse("REMIND: tomorrow evening? | Call Bea\nREMIND: friday 17:00 | Pay the rent", 0),
        )
    }

    @Test
    fun checksWhatTheModelGotWrong() {
        val open = listOf("Buy the books for Marta", "Rinnovare il passaporto")
        // Gemma's mistakes in the test: a copied open to-do, the whole note as a to-do, a reminder
        // nobody asked for
        val sister = "Mia sorella deve andare dal medico martedì, poverina"
        assertEquals(
            emptyList<Action>(),
            ActionPrompt.check(
                listOf(Action.Todo("Rinnovare il passaporto"), Action.Todo("Mia sorella deve andare dal medico martedì"), Action.Remind("martedì", "medico")),
                sister, open,
            ),
        )
        // A to-do repeating a reminder goes; a real one stays
        val note = "remind me tomorrow at eleven to call mum, and I need to buy stamps"
        val actions = listOf(Action.Todo("Call mum"), Action.Remind("tomorrow 11:00", "Call mum"), Action.Todo("Buy stamps"), Action.Todo("buy stamps"))
        assertEquals(listOf(Action.Remind("tomorrow 11:00", "Call mum"), Action.Todo("Buy stamps")), ActionPrompt.check(actions, note, open))
        // A reminder the note doesn't ask for goes, but not its to-do twin (LjL's log, 19 December)
        val idea = "we do need a glossary, and to check whether the speech recogniser takes hint words"
        assertEquals(
            listOf(Action.Todo("Add a glossary")),
            ActionPrompt.check(listOf(Action.Todo("Add a glossary"), Action.Remind("tomorrow 10:00", "Add a glossary")), idea, open),
        )
        // A short note that is a to-do isn't taken for an echo
        assertEquals(listOf(Action.Todo("comprare il latte")), ActionPrompt.check(listOf(Action.Todo("comprare il latte")), "devo comprare il latte", open))
    }

    /** The note goes alone: open to-dos made the model copy them back (docs/research.md §6). */
    @Test
    fun theNoteGoesAlone() {
        assertEquals("Voice note, in Italian:\nricordami domani", ActionPrompt.user("ricordami domani ", "Italian"))
        for (m in ActionPrompt.TimeMethod.entries) {
            val system = ActionPrompt.system(m)
            assertTrue("Open to-dos" !in system && "DONE" !in system)
        }
    }

    /** Method F's fields, as Gemma wrote them on the desktop (docs/results/time/in-or-day.log). */
    @Test
    fun inOrDay() {
        assertEquals(t(11, 18), at("""{"day": "tomorrow", "clock": "6", "part_of_day": "evening"}"""))
        assertEquals(t(10, 16, 5), at("""{"in": {"minutes": 45}}"""))
        assertEquals(t(10, 16, 50), at("""{"in": {"hours": 1, "minutes": 30}}"""))
        assertEquals(t(12, 10), at("""{"day": "the day after tomorrow", "clock": "10"}"""))
        assertEquals(t(17, 9), at("""{"day": "next week"}"""))
        assertEquals(t(13, 9), at("""{"day": "in 3 days"}"""))
        assertEquals(t(15, 9), at("""{"day": "15/12"}"""))
        assertEquals(t(11, 12), at("""{"day": "today", "clock": "12", "part_of_day": "noon"}"""))
        // Left untranslated, or "tonight" as a part of the day
        assertEquals(t(11, 17), at("""{"day": "venerdì", "clock": "5"}"""))
        assertEquals(t(11, 17), at("""{"day": "vendredi", "clock": "17"}"""))
        assertEquals(t(10, 20), at("""{"clock": "8", "part_of_day": "tonight"}"""))
        assertEquals(t(14, 9), at("""{"weekday": "montag"}"""))
        // Days and weeks put in "in" (2026-12-12, desktop: "in 3 days" either way)
        assertEquals(t(13, 9), at("""{"in": {"days": 3}}"""))
        assertEquals(t(24, 9), at("""{"in": {"weeks": 2}}"""))
        assertEquals(t(17, 9), at("""{"in": {"week": 1}}"""))
        assertEquals(t(20, 17), at("""{"in": {"days": 10}, "clock": "5", "part_of_day": "afternoon"}"""))
        assertEquals(t(14, 9), at("""{"day": "in 4 days", "clock": "9", "part_of_day": "morning"}"""))
        // Midnight, however written (the battery, 2026-12-12): "0" was taken as an afternoon hour
        assertEquals(t(11, 0), at("""{"clock": "0"}"""))
        assertEquals(t(11, 0), at("""{"clock": "00"}"""))
        assertEquals(t(11, 0), at("""{"clock": "0", "part_of_day": "midnight"}"""))
        assertEquals(t(11, 0), at("""{"clock": "12", "part_of_day": "midnight"}"""))
        assertEquals(t(11, 0), at("""{"clock": "midnight", "part_of_day": "night"}"""))
        assertEquals(t(11, 12), at("""{"clock": "noon"}"""))
        // Dates in words, holidays and a day of the month alone (the wide battery, 2026-12-13)
        assertEquals(t(20, 10), at("""{"day": "december 20th", "clock": "10", "part_of_day": "morning"}"""))
        assertEquals(t(20, 9), at("""{"day": "20 dicembre"}"""))
        assertEquals(t(20, 10), at("""{"day": "20 décembre", "clock": "10", "part_of_day": "morning"}"""))
        assertEquals(t(20, 9), at("""{"day": "am 20. Dezember"}"""))
        assertEquals(t(24, 9), at("""{"day": "christmas eve"}"""))
        assertEquals(t(24, 9), at("""{"day": "vigilia di Natale"}"""))
        assertEquals(t(25, 9), at("""{"day": "christmas"}"""))
        assertEquals(t(15, 9), at("""{"day": "the 15th"}"""))
        assertEquals(LocalDateTime.of(2027, 1, 5, 9, 0), at("""{"day": "5"}"""))
        assertEquals(t(15, 9), at("""{"day": "martedì"}"""))
        assertEquals(t(12, 17), at("""{"day": "sabato 12", "clock": "5"}"""))
        // "This time tomorrow": written as the clock, or only in what was said
        assertEquals(t(11, 15, 20), at("""{"day": "tomorrow", "clock": "quest'ora", "part_of_day": "noon"}"""))
        assertEquals(t(11, 15, 20), at("""{"day": "tomorrow", "clock": "this time"}"""))
        val f = When.withSameTime(When.fields("""{"day": "tomorrow"}""")!!, "Remind me this time tomorrow to call")
        assertEquals(t(11, 15, 20), When.at(f, now))
        val g = When.withSameTime(When.fields("""{"in": {"hours": 2}}""")!!, "same time as usual, in two hours")
        assertEquals(t(10, 17, 20), When.at(g, now))
    }

    @Test
    fun itemsLeaveOutTheAsking() {
        val actions = ActionPrompt.parse(
            """
            REMIND: {"in": {"minutes": 1}} | Ricordami di controllare il pin
            REMIND: {"clock": "9"} | Avvisami che inizia la partita
            REMIND: {} | Remind me to call Anna
            REMIND: {"what to remind": "remind me that the shop closes early"}
            TODO: Remember to buy stamps
            REMIND: {} | Ricordami
            REMIND: {} | Remembering names
            """.trimIndent(), 0,
        )
        assertEquals(
            listOf("controllare il pin", "inizia la partita", "call Anna", "the shop closes early", "buy stamps", "Ricordami", "Remembering names"),
            actions.map { (it as? Action.Remind)?.what ?: (it as Action.Todo).text },
        )
    }
}
