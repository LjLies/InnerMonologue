// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.Context
import kotlinx.coroutines.withTimeoutOrNull
import java.text.Collator
import java.util.Locale

/**
 * The languages offered for the notes: those the speech engine says it knows, or, when it
 * doesn't say, every language the phone can name. Nothing here is a list of our own: what the
 * notes can be in is up to the engine.
 */
object NoteLanguages {
    /** The tags to offer for [engine], "" ("let the engine decide") not included. */
    suspend fun offered(context: Context, engine: EngineInfo?): List<String> {
        val told = engine?.let {
            withTimeoutOrNull(ASK_TIMEOUT_MS) { runCatching { Engines.open(context, it).languages() }.getOrNull() }
        }
        return clean(told).ifEmpty { everyLanguage() }
    }

    /** Every language Java has a name for, as a bare language code ("it"). */
    fun everyLanguage(): List<String> =
        Locale.getISOLanguages().filter { code ->
            Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH).let { it.isNotBlank() && it != code }
        }

    /** Tags as BCP 47, once each: engines write "en_US" too. */
    fun clean(tags: List<String>?): List<String> =
        tags.orEmpty().map { it.trim().replace('_', '-') }.filter { it.isNotEmpty() && Locale.forLanguageTag(it).language.isNotEmpty() }
            .distinctBy { it.lowercase() }

    /**
     * [offered] in the order shown, with the one to mark as chosen: the phone's languages
     * ([phone]) first, then the rest by name; [setting] is marked, or the offered tag of its
     * language ("it" for "it-IT"); if the engine offers neither, it is kept, first, so that the
     * list shows what is set.
     */
    fun arrange(offered: List<String>, setting: String, phone: List<Locale>, names: Locale): Pair<List<String>, String> {
        val collator = Collator.getInstance(names)
        val language = { tag: String -> Locale.forLanguageTag(tag).language }
        val phoneLanguages = phone.map { it.language }
        val (mine, rest) = offered.partition { language(it) in phoneLanguages }
        val ordered = mine.sortedBy { phoneLanguages.indexOf(language(it)) } + rest.sortedWith(compareBy(collator) { label(it, offered) })
        val chosen = when {
            setting.isEmpty() -> ""
            else -> offered.firstOrNull { it.equals(setting, ignoreCase = true) }
                ?: offered.firstOrNull { language(it) == language(setting) }
                ?: setting
        }
        return (if (chosen.isNotEmpty() && chosen !in ordered) listOf(chosen) + ordered else ordered) to chosen
    }

    /**
     * A language's name in itself ("Italiano"); with its country ("English (United Kingdom)")
     * when [among] has another tag for the same language.
     */
    fun label(tag: String, among: List<String> = emptyList()): String {
        val locale = Locale.forLanguageTag(tag)
        val twin = among.any { it != tag && Locale.forLanguageTag(it).language == locale.language }
        val name = if (twin) locale.getDisplayName(locale) else locale.getDisplayLanguage(locale)
        return name.replaceFirstChar { it.titlecase(locale) }
    }

    private const val ASK_TIMEOUT_MS = 5_000L
}
