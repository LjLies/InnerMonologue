// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import android.content.Context
import java.util.Locale

/**
 * The language a voice note is in, named to the language model ("Voice note, in Italian"):
 * told only "the same language as the voice note", Gemma 4 E2B wrote Italian notes' titles in
 * English, more so with English category names around (docs/research.md §2).
 *
 * It is told by [LanguageId], a small neural identifier, weighed towards the languages the
 * person uses: on a few words the identifier alone often sees Romanian or Latin in Italian or
 * English, and a language the person speaks is likelier than one they never used
 * (docs/research.md, "Telling the note's language").
 */
object Language {
    @Volatile private var model: LanguageId? = null

    /** Loads the identifier from the app's assets, once. */
    fun load(context: Context): LanguageId =
        model ?: synchronized(this) { model ?: context.assets.open(LanguageId.ASSET).use { LanguageId.read(it) }.also { model = it } }

    /** For tests: the identifier to use. */
    fun use(id: LanguageId) {
        model = id
    }

    /**
     * The language of [text] in English ("Italian"), or null if the identifier isn't sure.
     * [known] are the codes of the person's languages ("it", "en"): any other language counts
     * [OTHER_WEIGHT] times as likely as the identifier says, so it wins only when it's clear.
     */
    fun of(text: String, known: Set<String> = emptySet()): String? {
        val id = model ?: return null
        val p = id.probabilities(text)
        var best = -1
        var total = 0f
        val weighted = FloatArray(p.size) { i ->
            val code = id.labels[i]
            val w = when {
                code == "unknown" -> 0f
                known.isEmpty() || base(code) in known -> 1f
                else -> OTHER_WEIGHT
            }
            (p[i] * w).also { total += it }
        }
        for (i in weighted.indices) if (best < 0 || weighted[i] > weighted[best]) best = i
        if (best < 0 || total <= 0f || weighted[best] / total < SURE) return null
        return name(id.labels[best])
    }

    /**
     * The codes of the languages the person uses: the speech language set ([setting], a tag like
     * "it-IT"), the phone's languages ([phone]), and those of [others] (other notes' texts,
     * newest first) that the identifier is sure of on its own.
     */
    fun known(others: List<String>, setting: String = "", phone: List<Locale> = emptyList()): Set<String> {
        val codes = mutableSetOf<String>()
        setting.takeIf { it.isNotBlank() }?.let { codes += Locale.forLanguageTag(it).language }
        phone.forEach { codes += it.language }
        val id = model ?: return codes
        for (text in others.take(USUAL_FROM)) {
            val p = id.probabilities(text)
            val best = p.indices.maxBy { p[it] }
            if (p[best] >= ON_ITS_OWN && id.labels[best] != "unknown") codes += base(id.labels[best])
        }
        return codes.filter { it.isNotBlank() }.toSet()
    }

    /**
     * The language most of [others] (other notes' texts, newest first) are in, for a note whose
     * own words don't say: sent with no language, Gemma 4 E2B followed the categories around it
     * and wrote an English note in Italian (docs/research.md §2).
     */
    fun usual(others: List<String>, known: Set<String> = emptySet()): String? =
        others.take(USUAL_FROM).mapNotNull { of(it, known) }.groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key

    /** The English name of a language tag ("it-IT" → "Italian"), or null. */
    fun name(tag: String): String? =
        tag.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH) }
            ?.takeIf { it.isNotBlank() && it != tag }

    private fun base(code: String) = code.substringBefore('-')

    private const val USUAL_FROM = 30

    /** How sure the identifier must be, after weighing, to name a language. */
    private const val SURE = 0.7f

    /** How sure it must be, unweighed, for a note to show that the person uses a language. */
    private const val ON_ITS_OWN = 0.9f

    /** How much likelier than the identifier says a language the person doesn't use is. */
    private const val OTHER_WEIGHT = 0.1f
}
