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
import java.time.LocalDateTime

class ActionsTest {
    // Thursday 10 December 2026, 15:20
    private val now = LocalDateTime.of(2026, 12, 10, 15, 20)

    private fun at(text: String) = When.parse(text, now)
    private fun t(d: Int, h: Int, m: Int = 0, month: Int = 12, y: Int = 2026) = LocalDateTime.of(y, month, d, h, m)

    @Test
    fun whatGemmaWrote() {
        // The "when" parts of Gemma 4 E2B's answers in the prompt test (docs/research.md §6)
        assertEquals(t(11, 11), at("tomorrow 11:00"))
        assertEquals(t(11, 17), at("venerdì 17:00"))
        assertEquals(t(10, 15, 40), at("in 20 minutes"))
        assertEquals(t(16, 19), at("wednesday evening"))
        assertEquals(t(15, 9), at("15/12"))
        assertEquals(t(15, 9), at("15 dicembre"))
        assertEquals(t(12, 9), at("dopodomani mattina"))
        assertEquals(t(14, 9), at("lunedì prossimo 09:00"))
        assertEquals(t(14, 9), at("next Monday 09:00"))
        assertEquals(t(10, 19), at("tonight 19:00"))
        assertEquals(t(11, 8, 30), at("tomorrow 08:30"))
        assertEquals(t(15, 9), at("martedì"))
    }

    @Test
    fun weekdays() {
        assertEquals(java.time.DayOfWeek.THURSDAY, now.dayOfWeek)
        assertEquals(t(10, 18), at("thursday 18:00")) // today, still to come
        assertEquals(t(17, 9), at("thursday 9:00")) // today, gone: next week
        assertEquals(t(17, 18), at("next thursday 18:00")) // "next" is never today
        assertEquals(t(12, 10), at("sabato alle 10"))
    }

    @Test
    fun gapsFilledAsMeant() {
        assertEquals(t(11, 17), at("tomorrow at 5")) // 5 without "morning" is 17:00
        assertEquals(t(11, 5), at("tomorrow 5 am"))
        assertEquals(t(11, 9), at("tomorrow")) // no time: 9:00
        assertEquals(t(11, 11), at("11:00")) // already past today: tomorrow
        assertEquals(t(10, 18), at("18:00")) // still to come today
        assertEquals(t(10, 15, 50), at("tra mezz'ora"))
        assertEquals(t(10, 17, 20), at("in 2 hours"))
        assertEquals(t(10, 16, 20), at("in an hour"))
        assertEquals(t(10, 16, 50), at("tra un'ora e mezza"))
        assertEquals(t(5, 9, month = 1, y = 2027), at("5/1")) // already past this year
        assertEquals(t(17, 15), at("in 7 days afternoon"))
        assertEquals(t(11, 20, 30), at("domani alle 8 e mezza di sera"))
        assertNull(at("whenever"))
    }

    @Test
    fun otherWaysOfSayingIt() {
        // Forms Gemma wrote, or might copy as said, in the 2026-12-11 test
        assertEquals(t(10, 15, 30), at("ten minutes from now"))
        assertEquals(t(10, 15, 35), at("fra un quarto d'ora"))
        assertEquals(t(10, 16, 5), at("tra tre quarti d'ora"))
        assertEquals(t(10, 15, 35), at("in a quarter of an hour"))
        assertEquals(t(10, 17, 20), at("in a couple of hours"))
        assertEquals(t(10, 17, 20), at("tra un paio di ore"))
        assertEquals(t(12, 9), at("two days later"))
        assertEquals(t(17, 9), at("next week"))
        assertEquals(t(17, 9), at("la settimana prossima"))
        assertEquals(t(10, 16, 30), at("half past four"))
        assertEquals(t(11, 8, 15), at("tomorrow quarter past eight morning"))
        assertEquals(t(10, 17, 45), at("quarter to six"))
    }

    @Test
    fun sameTime() {
        // "Same time tomorrow": the time the note was said
        assertEquals(t(11, 15, 20), at("tomorrow same time"))
        assertEquals(t(11, 15, 20), at("domani alla stessa ora"))
        assertEquals(t(15, 15, 20), at("tuesday same time"))
        assertEquals(t(17, 15, 20), at("this time next week"))
        assertEquals(t(17, 15, 20), at("next week same time"))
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
        // A short note that is a to-do isn't taken for an echo
        assertEquals(listOf(Action.Todo("comprare il latte")), ActionPrompt.check(listOf(Action.Todo("comprare il latte")), "devo comprare il latte", open))
    }
}
