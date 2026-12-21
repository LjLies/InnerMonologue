// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import java.text.Normalizer
import java.util.Locale

/**
 * The language a voice note is in, named to the language model ("Voice note, in Italian"):
 * told only "the same language as the voice note", Gemma 4 E2B wrote Italian notes' titles in
 * English, more so with English category names around (docs/research.md §2).
 */
object Language {
    /**
     * The language of [text] in English ("Italian"), from its common words; if they don't say,
     * the speech language set in the settings ([setting], a tag like "it-IT"); null if neither.
     */
    fun of(text: String, setting: String = ""): String? {
        val words = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
            .split(Regex("[^\\p{L}']+")).filter { it.isNotEmpty() }
        val counts = COMMON.mapValues { (_, set) -> words.count { it in set } }
        val best = counts.maxByOrNull { it.value }
        val second = counts.values.sortedDescending().getOrElse(1) { 0 }
        if (best != null && best.value >= MIN_WORDS && best.value >= second * 2) return best.key
        return setting.takeIf { it.isNotBlank() }
            ?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH) }
            ?.takeIf { it.isNotBlank() && it != setting }
    }

    /**
     * The language most of [others] (other notes' texts, newest first) are in, for a note whose
     * own words don't say: sent with no language, Gemma 4 E2B followed the categories around it
     * and wrote an English note in Italian (docs/research.md §2).
     */
    fun usual(others: List<String>, setting: String = ""): String? =
        others.take(USUAL_FROM).mapNotNull { of(it, setting) }.groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key

    private const val USUAL_FROM = 30

    private const val MIN_WORDS = 2

    // Short words common in speech and particular to each language (accents folded)
    private val COMMON = mapOf(
        "English" to setOf("the", "and", "to", "is", "it", "that", "of", "i", "you", "my", "have", "this", "with", "for", "was", "remind", "me", "need", "what", "be"),
        "Italian" to setOf(
            "il", "lo", "gli", "che", "di", "e", "per", "non", "sono", "ho", "mi", "una", "della", "del", "devo", "ricordami", "anche", "poi", "cosa", "questo",
            // and words short Italian notes are made of (LjL's ci499 log: "La mia ricetta include farina, lievito…",
            // "Dovrei davvero andare dal medico tra una settimana" went to Gemma as English)
            "mia", "mio", "miei", "dal", "dalla", "alla", "alle", "allo", "nel", "nella", "sul", "sulla", "dei", "delle",
            "domani", "dopodomani", "oggi", "ieri", "dopo", "tra", "fra", "devi", "deve", "dovrei", "andare", "fare", "ricordarmi", "ricordati",
        ),
        "German" to setOf("der", "die", "das", "und", "ich", "nicht", "ist", "mit", "zu", "ein", "eine", "auf", "fur", "mich", "erinnere", "morgen", "auch", "noch", "dass", "wir"),
        "French" to setOf("le", "les", "et", "je", "ne", "pas", "est", "des", "une", "du", "pour", "que", "qui", "dans", "moi", "rappelle", "avec", "sur", "au", "il"),
        "Spanish" to setOf("el", "los", "las", "y", "que", "de", "es", "por", "para", "una", "con", "no", "me", "recuerdame", "manana", "tengo", "pero", "esta", "lo", "del"),
    )
}
