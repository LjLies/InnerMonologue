// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.AskPrompt
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.Search
import io.github.ljlies.innermonologue.data.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class AskTest {
    @Test
    fun readsGemmasAnswers() {
        // As Gemma 4 E2B answered in the test (research.md §7)
        val a = AskPrompt.parse("La riunione condominiale è giovedì alle 21:00 [1].", 5)
        assertEquals(AskPrompt.Answer("La riunione condominiale è giovedì alle 21:00.", listOf(0), true), a)
        assertEquals(listOf(0, 2), AskPrompt.parse("The flights cost €120 [1, 3].", 5).cited)
        // The first prompt's other way of citing
        assertEquals(AskPrompt.Answer("The vet's number is on the fridge magnet.", listOf(0), true), AskPrompt.parse("The vet's number is on the fridge magnet (note of 1).", 5))
        assertFalse(AskPrompt.parse("NOT FOUND [1, 2, 3, 4, 5]", 5).found)
        assertFalse(AskPrompt.parse("There are no notes about gardening. [NOT FOUND]", 5).found)
        // A number beyond the notes given isn't a note
        assertEquals(emptyList<Int>(), AskPrompt.parse("Tuesday [7].", 5).cited)
    }

    @Test
    fun numbersInsideASentenceGoWithWhatJoinsThem() {
        // As Gemma 4 E2B answered "which notes talk about computer coding?" (research.md §7)
        val a = AskPrompt.parse("Notes [1], [2], [3], and [4] talk about computer coding projects and app coding.", 5)
        assertEquals("Notes talk about computer coding projects and app coding.", a.text)
        assertEquals(listOf(0, 1, 2, 3), a.cited)
        assertEquals("Le note sulla cucina sono queste.", AskPrompt.parse("Le note sulla cucina sono queste [1] e [3].", 5).text)
        // LjL's phone, 20 December: the notes are listed under the answer
        assertEquals("The notes about app coding are:", AskPrompt.parse("The notes about app coding are [2, 3, 4, 5].", 5).text)
        assertEquals("Le note sulla cucina sono:", AskPrompt.parse("Le note sulla cucina sono [1] e [3].", 5).text)
        assertEquals(
            "It is about app coding projects. Mentions an attempt.",
            AskPrompt.parse("It is about app coding projects [1]. [2] mentions an attempt.", 5).text,
        )
    }

    @Test
    fun aListIsReadAloudWithItsTitles() {
        assertEquals("The notes about app coding are: Hashtags, Swipe.", AskPrompt.spoken("The notes about app coding are:", listOf("Hashtags", "Swipe")))
        assertEquals("The bread needs flour.", AskPrompt.spoken("The bread needs flour.", listOf("Bread")))
    }

    @Test
    fun manyNotesStayShort() {
        val long = "x".repeat(2000)
        val notes = (1L..20L).map { Note(it, 0, title = "T$it", body = long, stage = Stage.DONE) }
        val u = AskPrompt.user("q?", notes, LocalDate.of(2026, 12, 11), ZoneOffset.UTC)
        assertTrue(u.length < 20 * 450 + 200)
        assertTrue(AskPrompt.user("q?", notes.take(5), LocalDate.of(2026, 12, 11), ZoneOffset.UTC).contains("x".repeat(800)))
    }

    @Test
    fun questionsAreToldFromWords() {
        assertTrue(AskPrompt.isQuestion("when is the dentist?"))
        assertTrue(AskPrompt.isQuestion("quando devo andare dal dentista"))
        assertTrue(AskPrompt.isQuestion("dentista?"))
        assertFalse(AskPrompt.isQuestion("dentista"))
        assertFalse(AskPrompt.isQuestion("lista della spesa"))
        // Openers without a question word (LjL, 20 December), and question words of the other languages
        assertTrue(AskPrompt.isQuestion("Please list the notes about cooking"))
        assertTrue(AskPrompt.isQuestion("I would like to know when the dentist is"))
        assertTrue(AskPrompt.isQuestion("vorrei sapere quando è il dentista"))
        assertTrue(AskPrompt.isQuestion("dimmi le note sulla cucina"))
        assertTrue(AskPrompt.isQuestion("Wann ist der Zahnarzt"))
        assertTrue(AskPrompt.isQuestion("dis-moi quand est le dentiste"))
        assertTrue(AskPrompt.isQuestion("Cuándo es el dentista"))
        assertFalse(AskPrompt.isQuestion("per favore comprare il latte"))
        assertFalse(AskPrompt.isQuestion("sailing trip notes"))
        assertFalse(AskPrompt.isQuestion("please"))
    }

    @Test
    fun notesGoInWithTheirDays() {
        val day = LocalDate.of(2026, 12, 9).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val n = Note(1, day, title = "Dentista", body = "Martedì prossimo alle 10", stage = Stage.DONE)
        val m = Note(2, day, title = "Bread", body = "Flour, butter, salt", category = "Cooking", stage = Stage.DONE)
        val u = AskPrompt.user("quando è il dentista?", listOf(n, m), LocalDate.of(2026, 12, 11), ZoneOffset.UTC)
        assertEquals(
            "Today: Friday 11 December 2026\n\nNotes:\n[1] Wednesday 9 December 2026: Dentista\nMartedì prossimo alle 10\n\n" +
                "[2] Wednesday 9 December 2026 · Cooking: Bread\nFlour, butter, salt\n\nQuestion: quando è il dentista?",
            u,
        )
    }

    @Test
    fun theLogKeepsTitlesNotTexts() {
        val day = LocalDate.of(2026, 12, 9).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val n = Note(1, day, title = "Dentista", body = "Martedì prossimo alle 10", stage = Stage.DONE)
        assertEquals("[1] 9 Dec: Dentista\nQuestion: quando?", AskPrompt.logged("quando?", listOf(n), ZoneOffset.UTC))
    }

    @Test
    fun meaningSearchLeavesOutTheQuestionsFrame() {
        assertEquals("cooking", Search.meaningQuery("What notes are about cooking?"))
        assertEquals("Android applications", Search.meaningQuery("Which notes are about Android applications."))
        assertEquals("next coding project", Search.meaningQuery("What's the next coding project I need to do?"))
        assertEquals("cucina", Search.meaningQuery("Quali note parlano di cucina?"))
        assertEquals("dentist", Search.meaningQuery("I would like to know about the dentist"))
        assertEquals("dentist appointment", Search.meaningQuery("dentist appointment"))
        assertEquals("which notes are about?", Search.meaningQuery(" which notes are about? "))
    }

    @Test
    fun meaningSearchSeesTheCategory() {
        val n = Note(1, 0, title = "Bread", body = "Flour, butter, salt", category = "Cooking", stage = Stage.DONE)
        assertEquals("Cooking: Bread\nFlour, butter, salt", n.searchText)
        assertEquals("Bread\nFlour, butter, salt", n.copy(category = "").searchText)
    }

    @Test
    fun someWordsComeAfterMeaning() {
        val r = Search.combine(exact = listOf(1L), scores = listOf(2L to 0.8f, 3L to 0.5f), partial = listOf(3L, 1L, 4L))
        assertEquals(listOf(1L, 2L, 3L, 4L), r.all)
        assertEquals(listOf(3L, 4L), r.partial)
    }

    @Test
    fun askingTakesMoreOfTheCloseNotesThanAreShown() {
        val scores = (1L..25L).map { it to 0.80f - it * 0.001f }
        val r = Search.combine(exact = emptyList(), scores = scores, partial = listOf(9L, 20L))
        assertEquals((1L..Search.MAX_RELATED.toLong()).toList(), r.related)
        assertEquals(listOf(20L), r.partial.filter { it == 20L })
        assertEquals((1L..AskPrompt.MAX_NOTES.toLong()).toList(), r.forAsk.take(AskPrompt.MAX_NOTES))
    }
}
