// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.NotePrompt
import io.github.ljlies.innermonologue.data.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageTest {
    @Test
    fun fromTheNotesWords() {
        assertEquals("Italian", Language.of("allora devo comprare il latte, le uova, e poi la carta igienica"))
        assertEquals("English", Language.of("so I was thinking about why the sourdough didn't rise this time"))
        assertEquals("German", Language.of("erinnere mich morgen um halb neun an die Sitzung"))
        assertEquals("French", Language.of("rappelle-moi demain à midi que je dois appeler le dentiste"))
        assertEquals("Spanish", Language.of("recuérdame mañana a las nueve que tengo que llamar al médico"))
    }

    @Test
    fun otherwiseTheSpeechLanguageSet() {
        assertEquals("Italian", Language.of("Marco Bianchi", "it-IT"))
        assertNull(Language.of("Marco Bianchi"))
    }

    @Test
    fun namedToTheModel() {
        assertTrue(NotePrompt.user("devo comprare il latte", listOf("Work"), "Italian").contains("Voice note, in Italian:\n"))
        assertTrue(NotePrompt.user("devo comprare il latte", listOf("Work")).contains("Voice note:\n"))
    }

    @Test
    fun aNoteThatDoesntSayTakesTheUsualLanguage() {
        val recipe = "My recipe includes bread, butter, salt, pepper, onions, garlic, cinnamon."
        assertNull(Language.of(recipe))
        val others = listOf("Remind me to call the dentist", "Devo comprare il pane", "I need to fix the bike and the car", "Unclear")
        assertEquals("English", Language.usual(others))
        assertNull(Language.usual(listOf("Unclear", "Nothing")))
    }
}
