// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.NotePrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotePromptTest {
    @Test
    fun jsonModelTextIsNotShownAsTheNote() {
        val output = """TITLE: {"title":"Groceries"}""" + "\nNOTE:\n" + """{"note":"Buy milk"}"""
        val note = NotePrompt.parse(output, emptyList())
        assertEquals("", note.title)
        assertEquals("", note.body)
        assertEquals("", NotePrompt.draft("NOTE:\n{\"note\":").body)
        assertEquals("", NotePrompt.cleanBody("""```json
            |{"note":"Buy milk"}
            |```""".trimMargin(), part = true))
    }

    @Test
    fun parsesTheAskedFormat() {
        // Gemma 4 E2B's actual answer to the Lisbon test note (docs/research.md), in the asked format
        val out = """
            TITLE: Lisbon Trip Planning
            CATEGORY: travel
            TAGS: lisbon, flights, #hotel
            NOTE:
            - Check flight prices from Milan. Last time, they were €120 with a bag.
            - Ask Marco about a good hotel near Alfama.
            * Check the ID card.
        """.trimIndent()
        val p = NotePrompt.parse(out, listOf("Travel", "Work"))
        assertEquals("Lisbon Trip Planning", p.title)
        assertEquals("Travel", p.category) // existing spelling reused
        assertEquals(listOf("lisbon", "flights", "hotel"), p.tags)
        assertEquals(
            "- Check flight prices from Milan. Last time, they were €120 with a bag.\n" +
                "- Ask Marco about a good hotel near Alfama.\n- Check the ID card.",
            p.body,
        )
    }

    @Test
    fun toleratesMarkdownItalianLabelsAndNoNoteLabel() {
        val out = """
            **Titolo:** "Note sul giardino".
            **Categoria**: giardino, orto
            Tags: nessuno

            - Comprare un fungicida a base di rame.
            - Comprare una prolunga da 15 metri.
        """.trimIndent()
        val p = NotePrompt.parse(out, listOf("Giardinaggio"))
        assertEquals("Note sul giardino", p.title)
        assertEquals("Giardino", p.category)
        assertEquals(emptyList<String>(), p.tags)
        assertEquals("- Comprare un fungicida a base di rame.\n- Comprare una prolunga da 15 metri.", p.body)
    }

    @Test
    fun categoryMatchIgnoresCaseAndAccents() {
        assertEquals("Città", NotePrompt.matchCategory("citta", listOf("Lavoro", "Città")))
        assertEquals("Nuova", NotePrompt.matchCategory("Nuova", listOf("Lavoro")))
    }

    @Test
    fun reusesTheExistingLabelForAStarterTopicAcrossLanguages() {
        assertEquals("Casa", NotePrompt.matchCategory("Home", listOf("Casa", "Lavoro")))
        assertEquals("Home", NotePrompt.matchCategory("home", listOf("Casa", "Home")))
        assertEquals("Santé", NotePrompt.matchCategory("Salud", listOf("Santé")))
        assertEquals("Biblioteca", NotePrompt.matchCategory("Biblioteca", listOf("Reading")))
    }

    @Test
    fun bodyLabelOnItsOwnLineKeepsLaterLabelLikeLines() {
        val p = NotePrompt.parse("TITLE: X\nNOTE:\nNote: this line belongs to the note", emptyList())
        assertEquals("Note: this line belongs to the note", p.body)
    }

    private fun draft(output: String) = NotePrompt.draft(output).let { it.title to it.body }

    @Test
    fun draftCountsOnceTheirLineHasEnded() {
        val head = "TITLE: Spesa\nCATEGORY: Casa\nTAGS: spesa\n"
        assertEquals(null, NotePrompt.draft(head + "REMINDERS: 1").reminders)
        NotePrompt.draft(head + "REMINDERS: 1\nTODOS: 3").let { assertEquals(1, it.reminders); assertEquals(null, it.todos) }
        NotePrompt.draft(head + "REMINDERS: 1\nTODOS: 3\nNOTE:\nDevo").let {
            assertEquals(1, it.reminders); assertEquals(3, it.todos); assertEquals("Devo", it.body)
        }
        // A count label still being written isn't text either
        assertEquals("Spesa" to "", draft(head + "REMINDERS: 1\nTOD"))
    }

    @Test
    fun draftShowsTheAnswerAsItGrows() {
        assertEquals("" to "", draft("TIT"))
        assertEquals("Spesa" to "", draft("TITLE: Spesa"))
        // A label still being written isn't taken for the start of the text
        assertEquals("Spesa per" to "", draft("TITLE: Spesa per\nCATEG"))
        assertEquals("Spesa per sabato" to "", draft("TITLE: Spesa per sabato\nCATEGORY: Casa\nTAGS: spesa\nNO"))
        assertEquals("Spesa per sabato" to "Devo comprare", draft("TITLE: Spesa per sabato\nCATEGORY: Casa\nTAGS: spesa\nNOTE:\nDevo comprare"))
        // A first bullet stays one: the next is probably coming
        assertEquals("X" to "- Latte", draft("TITLE: X\nNOTE:\n- Latte"))
        // Once in the text, a line that starts like a label is text
        assertEquals("X" to "Nota bene\nTa", draft("TITLE: X\nNOTE:\nNota bene\nTa"))
    }

    @Test
    fun bulletsRunTogetherOrAloneAreMended() {
        // Both from the phone's log, 13 December
        val p = NotePrompt.parse("TITLE: Brevità della vita\nNOTE: - Ricordami fra tre quarti d'ora che la vita è breve. - Ricordamelo ancora.", emptyList())
        assertEquals("- Ricordami fra tre quarti d'ora che la vita è breve.\n- Ricordamelo ancora.", p.body)
        assertEquals("Remind me to test again in three days.", NotePrompt.parse("TITLE: Test\nNOTE: - Remind me to test again in three days.", emptyList()).body)
        assertEquals("Intro.\n\nOnly this.", NotePrompt.cleanBody("Intro.\n\n- Only this."))
        // A later part of a long note may carry on a list; a dash inside a sentence stays
        assertEquals("- The last one.", NotePrompt.cleanBody("- The last one.", part = true))
        assertEquals("- Milk\n- Eggs - the brown ones", NotePrompt.cleanBody("- Milk\n- Eggs - the brown ones"))
    }

    @Test
    fun cutsRepeatedLines() {
        // The loop Qwen3.5-2B fell into in our test (docs/research.md)
        val looping = "- Consiglio Rossi: basilico.\n" + "- **Dov'è il basilico**: vicino ai pomodori.\n".repeat(4)
        assertEquals("- Consiglio Rossi: basilico.\n- **Dov'è il basilico**: vicino ai pomodori.", NotePrompt.cutLoop(looping))
        assertNull(NotePrompt.cutLoop("- a\n- b\n- c"))
    }

    @Test
    fun cutsARepeatedStretch() {
        val stretch = "lorem ipsum dolor sit amet ".repeat(4) // 108 characters, repeating
        val text = "Start. " + stretch + stretch
        val cut = NotePrompt.cutLoop(text)
        assertTrue(cut != null && cut.length < text.length)
    }

    @Test
    fun chunksAtSentenceEnds() {
        val sentence = "Questa è una frase di prova abbastanza lunga. "
        val text = sentence.repeat(300) // ~14 000 characters
        val parts = NotePrompt.chunks(text, 6000)
        assertTrue(parts.size in 3..4)
        assertTrue(parts.all { it.length <= 6000 && it.endsWith(".") })
        assertEquals(text.trim().replace(" ", ""), parts.joinToString("").replace(" ", ""))
        assertEquals(listOf("Short."), NotePrompt.chunks("Short."))
    }

    @Test
    fun systemPromptKeepsTheFormatAroundAnyStyle() {
        val custom = NotePrompt.system("- Write it as a haiku.")
        assertTrue(custom.contains("TITLE:") && custom.contains("CATEGORY:") && custom.contains("NOTE:"))
        assertTrue(custom.endsWith("How to write the note:\n- Write it as a haiku."))
        assertTrue(NotePrompt.system().contains(NotePrompt.DEFAULT_STYLE))
        assertTrue(NotePrompt.systemContinuation("- Short.").endsWith("- Short."))
    }

    @Test
    fun userPromptListsCategories() {
        assertTrue(NotePrompt.user("ciao", emptyList()).contains("(none yet)"))
        assertTrue(NotePrompt.user("ciao", listOf("A", "B")).contains("Existing categories: A, B"))
    }

    @Test
    fun suggestsLocalisedStarterTopicsOnlyToAnEmptyLibrary() {
        val request = NotePrompt.user("Chiama il dentista", emptyList(), "Italian")
        val starterTopics = request.lineSequence().first { it.startsWith("Starter topics: ") }
            .removePrefix("Starter topics: ").split(", ")
        assertTrue("Salute" in starterTopics)
        assertTrue(request.endsWith("Voice note, in Italian:\nChiama il dentista"))
        // Once the person has a category, theirs are the only ones offered
        assertTrue("Starter topics:" !in NotePrompt.user("Chiama il dentista", listOf("Home"), "Italian"))
    }

    @Test
    fun startersCanUseTheAppLanguageWithoutGuessingTheNoteLanguage() {
        val request = NotePrompt.user("Dentista", emptyList(), starterLanguage = "Spanish")
        assertTrue(request.contains("Starter topics: Hogar, Salud"))
        assertTrue(request.endsWith("Voice note:\nDentista"))
        assertTrue("Starter topics:" !in NotePrompt.user("Dentista", emptyList(), "Portuguese"))
    }

    @Test
    fun omitsStarterTopicsWhenTheLibraryHasSeveralCategories() {
        val categories = listOf("A", "B", "C", "D", "E", "F", "G", "H")
        assertTrue("Starter topics:" !in NotePrompt.user("Call the dentist", categories, "English"))
    }

    /** Italian categories pulled English notes into Italian titles: 7 of 91 without this, 2 with (research.md §6). */
    @Test
    fun keepsTheNoteLanguageWhateverTheCategories() {
        assertTrue("even when the categories are in another language" in NotePrompt.system(counts = true))
    }

    @Test
    fun theCountingPromptIsTheOneTried() {
        val original = javaClass.getResource("/g8-tested-prompt.txt")!!.readText().trim()
        val tried = javaClass.getResource("/topic-tested-prompt.txt")!!.readText().trim()
        val countingRules = "REMINDERS is how"
        assertEquals(original.substringAfter(countingRules), tried.substringAfter(countingRules))
        assertEquals(tried, NotePrompt.system(counts = true).trim())
        // and without counts, the prompt is as before
        assertEquals(false, "REMINDERS" in NotePrompt.system())
    }

    @Test
    fun readsTheCounts() {
        val p = NotePrompt.parse(
            "TITLE: Chiamare la banca\nCATEGORY: Personal Planning\nTAGS: banca\nREMINDERS: 2\nTODOS: 1\nNOTE:\nRicordami alle 9 di chiamare la banca.",
            emptyList(),
        )
        assertEquals(2, p.reminders)
        assertEquals(1, p.todos)
        assertEquals("Ricordami alle 9 di chiamare la banca.", p.body)
        assertEquals(null, NotePrompt.parse("TITLE: x\nNOTE:\ny", emptyList()).reminders)
    }
}
