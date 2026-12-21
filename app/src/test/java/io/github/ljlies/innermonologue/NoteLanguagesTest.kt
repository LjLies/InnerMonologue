// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.transcribe.NoteLanguages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class NoteLanguagesTest {
    private val phone = listOf(Locale.forLanguageTag("it-IT"), Locale.forLanguageTag("en-GB"))

    @Test
    fun thePhonesLanguagesComeFirstThenTheRestByName() {
        val (ordered, _) = NoteLanguages.arrange(listOf("de", "en", "fr", "it", "es"), "", phone, Locale.ENGLISH)
        assertEquals(listOf("it", "en", "de", "es", "fr"), ordered)
    }

    @Test
    fun anOldSettingMarksTheEnginesTagForItsLanguage() {
        val (ordered, chosen) = NoteLanguages.arrange(listOf("en", "it"), "it-IT", phone, Locale.ENGLISH)
        assertEquals("it", chosen)
        assertEquals(listOf("it", "en"), ordered)
    }

    @Test
    fun aSettingTheEngineDoesntOfferStaysVisible() {
        val (ordered, chosen) = NoteLanguages.arrange(listOf("en", "it"), "pt-PT", phone, Locale.ENGLISH)
        assertEquals("pt-PT", chosen)
        assertEquals("pt-PT", ordered.first())
    }

    @Test
    fun engineTagsAreCleaned() {
        assertEquals(listOf("en-US", "it"), NoteLanguages.clean(listOf("en_US", " it ", "", "EN-us")))
    }

    @Test
    fun theCountryIsNamedOnlyWhenTwoTagsShareALanguage() {
        assertEquals("Italiano", NoteLanguages.label("it-IT", listOf("it-IT", "en-US")))
        assertTrue(NoteLanguages.label("en-US", listOf("en-US", "en-GB")).contains("United States"))
    }

    @Test
    fun withoutTheEnginesListEveryLanguageIsOffered() {
        val all = NoteLanguages.everyLanguage()
        assertTrue(all.size > 100)
        assertTrue(listOf("en", "it", "pt", "ja", "sw").all { it in all })
    }
}
