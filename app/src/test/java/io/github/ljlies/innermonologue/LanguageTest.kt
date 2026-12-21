// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.NotePrompt
import io.github.ljlies.innermonologue.data.Language
import io.github.ljlies.innermonologue.data.LanguageId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.util.Locale

class LanguageTest {
    companion object {
        lateinit var id: LanguageId

        @BeforeClass @JvmStatic
        fun load() {
            id = File("src/main/assets/${LanguageId.ASSET}").inputStream().use { LanguageId.read(it) }
            Language.use(id)
        }
    }

    @Test
    fun theSameHashAsMediaPipe() {
        // Python's reimplementation of MediaPipe's MurmurHash64WithSeed gave 0x0d46e6f41c350a9f
        assertEquals(0x0d46e6f41c350a9fL, LanguageId.murmur("^ciao".toByteArray(), 10911))
    }

    @Test
    fun theSameAnswersAsMediaPipe() {
        // MediaPipe's own language detector, through its Python package: it 0.9993, de 0.998
        val p = id.probabilities("Dovrei davvero andare dal medico tra una settimana al massimo")
        assertEquals(0.9993f, p[id.labels.indexOf("it")], 0.001f)
        assertEquals(0.998f, id.probabilities("erinnere mich morgen um halb neun an die Sitzung")[id.labels.indexOf("de")], 0.001f)
    }

    @Test
    fun fromTheNotesWords() {
        assertEquals("Italian", Language.of("allora devo comprare il latte, le uova, e poi la carta igienica"))
        assertEquals("English", Language.of("so I was thinking about why the sourdough didn't rise this time"))
        assertEquals("German", Language.of("erinnere mich morgen um halb neun an die Sitzung"))
        assertEquals("French", Language.of("rappelle-moi demain à midi que je dois appeler le dentiste"))
        assertEquals("Spanish", Language.of("recuérdame mañana a las nueve que tengo que llamar al médico"))
    }

    @Test
    fun shortItalianNotesFromLjLsLog() {
        // ci499: these went to Gemma as English with the common-word list
        val known = setOf("en", "it")
        assertEquals("Italian", Language.of("Devo mettere a posto la stanza, fare il letto", known))
        assertEquals("Italian", Language.of("Dovrei davvero andare dal medico tra una settimana al massimo", known))
        assertEquals("Italian", Language.of("Ti spiacerebbe ricordarmi di andare dal parrucchiere dopo domani alle tre?", known))
        assertEquals("Italian", Language.of("La mia ricetta include farina, lievito, sale e zucchero", known))
    }

    @Test
    fun aFewWordsLeanTowardsThePersonsLanguages() {
        // On its own the identifier sees Latin here (0.70, English 0.10); for someone who speaks
        // English and Italian, that's too unsure to name, so the note takes their usual language
        assertEquals("Latin", Language.of("The dentist is"))
        assertNull(Language.of("The dentist is", setOf("en", "it")))
    }

    @Test
    fun notSureIsNone() {
        assertNull(Language.of("ok"))
    }

    @Test
    fun theLanguagesThePersonUses() {
        val others = listOf("Remind me to call the dentist about the appointment next week", "Devo comprare il pane e il latte per domani", "ok")
        assertEquals(setOf("en", "it", "de"), Language.known(others, "de-DE"))
        assertEquals(setOf("en", "it", "fr"), Language.known(others, phone = listOf(Locale.FRANCE)))
    }

    @Test
    fun theSpeechSettingsName() {
        assertEquals("Italian", Language.name("it-IT"))
        assertNull(Language.name(""))
    }

    @Test
    fun namedToTheModel() {
        assertTrue(NotePrompt.user("devo comprare il latte", listOf("Work"), "Italian").contains("Voice note, in Italian:\n"))
        assertTrue(NotePrompt.user("devo comprare il latte", listOf("Work")).contains("Voice note:\n"))
    }

    @Test
    fun aNoteThatDoesntSayTakesTheUsualLanguage() {
        val others = listOf("Remind me to call the dentist", "Devo comprare il pane", "I need to fix the bike and the car", "ok")
        assertEquals("English", Language.usual(others, setOf("en", "it")))
        assertNull(Language.usual(listOf("ok")))
    }
}
