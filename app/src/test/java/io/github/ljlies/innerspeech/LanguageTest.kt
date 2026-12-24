// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.data.Language
import io.github.ljlies.innerspeech.data.LanguageId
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
        val usage = mapOf("en" to 0.5f, "it" to 0.5f)
        assertEquals("Italian", Language.of("Devo mettere a posto la stanza, fare il letto", usage))
        assertEquals("Italian", Language.of("Dovrei davvero andare dal medico tra una settimana al massimo", usage))
        assertEquals("Italian", Language.of("Ti spiacerebbe ricordarmi di andare dal parrucchiere dopo domani alle tre?", usage))
        assertEquals("Italian", Language.of("La mia ricetta include farina, lievito, sale e zucchero", usage))
    }

    @Test
    fun questionsThatNameATime() {
        // InTime left to itself read the first as Italian (LjL's phone, 24 December)
        val usage = mapOf("en" to 0.5f, "it" to 0.5f)
        assertEquals("English", Language.of("Which notes do I have for 3 November?", usage))
        assertEquals("Italian", Language.of("Cosa dovevo fare l'altro ieri?", usage))
    }

    @Test
    fun aFewWordsLeanTowardsThePersonsLanguages() {
        // On its own the identifier sees Latin here (0.70, English 0.10)
        assertEquals("Latin", Language.of("The dentist is"))
        assertEquals("English", Language.of("The dentist is", mapOf("en" to 0.5f, "it" to 0.5f)))
    }

    @Test
    fun oneSpanishNoteDoesntMakeSpanishAsLikely() {
        // LjL's ci528 log: after one Spanish test note, these went to Gemma as English and Spanish
        val usage = mapOf("en" to 0.6f, "it" to 0.35f, "es" to 0.05f)
        assertEquals("Italian", Language.of("Comprare del pane.", usage))
        assertEquals("Italian", Language.of("Non mi olvide de ver il doctor, al massimo tra una settimana.", usage))
        assertEquals("Spanish", Language.of("No tengo que olvidarme de ver al doctor. En una semana", usage))
    }

    @Test
    fun notSureIsNone() {
        assertNull(Language.of("ok"))
    }

    @Test
    fun howMuchThePersonUsesEachLanguage() {
        val others = listOf(
            "Remind me to call the dentist about the appointment next week", "I need to fix the bike and the car before Sunday",
            "Devo comprare il pane e il latte per domani", "ok",
        )
        assertEquals(mapOf("en" to 0.5f, "it" to 0.25f, "de" to 0.25f), Language.usage(others, "de-DE"))
        assertEquals(mapOf("en" to 0.5f, "it" to 0.5f), Language.usage(others, phone = listOf(Locale.ITALY)))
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
        assertEquals("English", Language.usual(others, mapOf("en" to 0.5f, "it" to 0.5f)))
        assertNull(Language.usual(listOf("ok")))
    }
}
