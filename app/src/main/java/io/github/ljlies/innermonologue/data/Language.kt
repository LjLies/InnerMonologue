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
 * It is told by [LanguageId], a small neural identifier, weighed by how much the person uses
 * each language: on a few words the identifier alone often sees Romanian or Latin in Italian or
 * English, and one note in Spanish doesn't make Spanish as likely as Italian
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
     * [usage] is how much the person uses each language (codes such as "it", shares adding up
     * to 1, from [usage]): each language counts as likely as its share, and one they never used
     * as [NEVER_USED], so a rarely used language wins only when the text is clear.
     */
    fun of(text: String, usage: Map<String, Float> = emptyMap()): String? {
        val id = model ?: return null
        val p = id.probabilities(text)
        var best = -1
        var total = 0f
        val weighted = FloatArray(p.size) { i ->
            val code = id.labels[i]
            val w = when {
                code == "unknown" -> 0f
                usage.isEmpty() -> 1f
                else -> maxOf(NEVER_USED, usage[base(code)] ?: 0f)
            }
            (p[i] * w).also { total += it }
        }
        for (i in weighted.indices) if (best < 0 || weighted[i] > weighted[best]) best = i
        if (best < 0 || total <= 0f || weighted[best] / total < SURE) return null
        return name(id.labels[best])
    }

    /**
     * How much the person uses each language, as shares adding up to 1: the languages of
     * [others] (other notes' texts, newest first) that the identifier is sure of on its own, with
     * the speech language set ([setting], a tag like "it-IT") and the phone's languages ([phone])
     * counting as one note each.
     */
    fun usage(others: List<String>, setting: String = "", phone: List<Locale> = emptyList()): Map<String, Float> {
        val counts = mutableMapOf<String, Int>()
        fun add(code: String) {
            if (code.isNotBlank()) counts[code] = (counts[code] ?: 0) + 1
        }
        setting.takeIf { it.isNotBlank() }?.let { add(Locale.forLanguageTag(it).language) }
        phone.forEach { add(it.language) }
        model?.let { id ->
            for (text in others.take(USUAL_FROM)) {
                val p = id.probabilities(text)
                val best = p.indices.maxBy { p[it] }
                if (p[best] >= ON_ITS_OWN && id.labels[best] != "unknown") add(base(id.labels[best]))
            }
        }
        val total = counts.values.sum().toFloat()
        return counts.mapValues { it.value / total }
    }

    /**
     * The language most of [others] (other notes' texts, newest first) are in, for a note whose
     * own words don't say: sent with no language, Gemma 4 E2B followed the categories around it
     * and wrote an English note in Italian (docs/research.md §2).
     */
    fun usual(others: List<String>, usage: Map<String, Float> = emptyMap()): String? =
        others.take(USUAL_FROM).mapNotNull { of(it, usage) }.groupingBy { it }.eachCount()
            .maxByOrNull { it.value }?.key

    /** The English name of a language tag ("it-IT" → "Italian"), or null. */
    fun name(tag: String): String? =
        tag.takeIf { it.isNotBlank() }?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH) }
            ?.takeIf { it.isNotBlank() && it != tag }

    private fun base(code: String) = code.substringBefore('-')

    private const val USUAL_FROM = 30

    /** How sure the identifier must be, after weighing, to name a language. */
    private const val SURE = 0.6f

    /** How sure it must be, unweighed, for a note to show that the person uses a language. */
    private const val ON_ITS_OWN = 0.9f

    /** The weight of a language the person hasn't used: as if 2% of their notes were in it. */
    private const val NEVER_USED = 0.02f
}
