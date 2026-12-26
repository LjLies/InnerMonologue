// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.os.Build
import io.github.ljlies.innerspeech.BuildConfig
import io.github.ljlies.innerspeech.ai.Timings.Entry
import io.github.ljlies.innerspeech.ai.Timings.Kind
import io.github.ljlies.innerspeech.data.Note
import org.json.JSONArray
import org.json.JSONObject

/** What of the [Timings] log is shared: which notes' steps, and whether with their words. */
object TimingsShare {
    /**
     * What the user chose, remembered for the next time. [words]: with what the model was sent and
     * answered, else only the numbers. [leftOut]: categories whose notes aren't shared. [picked]:
     * groups ([Group.key]) ticked or unticked by hand, which counts more than their category.
     * [last]: how many of the log's latest steps to share from.
     */
    data class Choice(
        val words: Boolean = false,
        val leftOut: Set<String> = emptySet(),
        val picked: Map<String, Boolean> = emptyMap(),
        val last: Int = Timings.KEEP,
    ) {
        fun isLeftOut(category: String) = leftOut.any { it.equals(category.trim(), ignoreCase = true) }

        /** Leaving a category out also unticks its notes that were ticked by hand before. */
        fun withCategory(category: String, included: Boolean): Choice {
            val others = leftOut.filterNot { it.equals(category.trim(), ignoreCase = true) }.toSet()
            return if (included) copy(leftOut = others)
            else copy(leftOut = others + category.trim(), picked = picked.filterValues { !it })
        }

        /** Without the ticks of notes and questions no longer in the log ([entries]). */
        fun forLog(entries: List<Entry>): Choice {
            // A note also counts through the questions answered from it
            val keys = entries.flatMap { e -> e.about?.notes.orEmpty().map { "n$it" } + listOfNotNull(keyOf(e)) }.toSet()
            return copy(picked = picked.filterKeys { it in keys })
        }

        fun toJson(): String = JSONObject()
            .put("words", words).put("leftOut", JSONArray(leftOut.toList())).put("picked", JSONObject(picked)).put("last", last).toString()

        companion object {
            fun fromJson(text: String): Choice {
                val o = JSONObject(text)
                val out = o.getJSONArray("leftOut")
                val picked = o.getJSONObject("picked")
                return Choice(
                    o.getBoolean("words"),
                    (0 until out.length()).map { out.getString(it) }.toSet(),
                    picked.keys().asSequence().associateWith { picked.getBoolean(it) },
                    o.getInt("last"),
                )
            }
        }
    }

    /**
     * The steps of one note or one question, shared or left out together. [notes]: those they are
     * about that still exist.
     */
    data class Group(val key: String, val entries: List<Entry>, val notes: List<Note>, val included: Boolean) {
        val question: Boolean get() = key.startsWith("q")

        /** Whether there are words to choose about; one with only an indexing, say, has none. */
        val hasWords: Boolean get() = entries.any { it.sent != null }
    }

    /** Null for steps about no note, such as loading the model: always shared. */
    private fun keyOf(e: Entry): String? = e.about?.key

    /** The latest [Choice.last] of [entries], by note and question, newest first. */
    fun groups(entries: List<Entry>, notes: List<Note>, choice: Choice): List<Group> {
        val byId = notes.associateBy { it.id }
        return entries.takeLast(choice.last).filter { keyOf(it) != null }.groupBy { keyOf(it)!! }.map { (key, list) ->
            val ids = list.flatMap { it.about?.notes.orEmpty() }.distinct()
            Group(key, list, ids.mapNotNull { byId[it] }, choice.picked[key] ?: byDefault(ids, byId, choice))
        }.sortedByDescending { g -> g.entries.maxOf { it.at } }
    }

    /**
     * Left out if any of its notes is: an answer can repeat what is in any of the notes it was
     * given. Once some category is left out, so is whatever can't be told to be outside it: a
     * deleted note, one with no category yet, a question that found no notes.
     */
    private fun byDefault(ids: List<Long>, byId: Map<Long, Note>, choice: Choice): Boolean {
        if (ids.any { choice.picked["n$it"] == false }) return false
        if (choice.leftOut.isEmpty()) return true
        return ids.isNotEmpty() && ids.all { id ->
            val category = byId[id]?.category.orEmpty()
            category.isNotBlank() && !choice.isLeftOut(category)
        }
    }

    /** The entries to share, in the log's order. */
    fun chosen(entries: List<Entry>, notes: List<Note>, choice: Choice): List<Entry> {
        val included = groups(entries, notes, choice).associate { it.key to it.included }
        return entries.takeLast(choice.last).filter { e -> keyOf(e)?.let { included[it] } ?: true }
    }

    /**
     * What the shared text starts with, as in LjL's other apps (LjL-Droid's docs/app-guidelines.md,
     * "Sharing logs"): the app's version, the Android version and the phone's model. In English, like
     * the rest of the text.
     */
    fun header(): String {
        val maker = Build.MANUFACTURER.replaceFirstChar { it.uppercaseChar() }
        val phone = if (Build.MODEL.startsWith(maker, ignoreCase = true)) Build.MODEL else "$maker ${Build.MODEL}"
        return "Inner Speech ${BuildConfig.VERSION_NAME}\nAndroid ${Build.VERSION.RELEASE}\n$phone"
    }

    /** The text to share: [header], then [chosen], as numbers only or with the words. */
    fun text(entries: List<Entry>, notes: List<Note>, choice: Choice): String {
        val list = chosen(entries, notes, choice)
        // Every request to write a note lists the categories: not those left out
        return header() + "\n\n" + Timings.asText(
            if (choice.words) list.map { e -> e.copy(sent = e.sent?.let { NotePrompt.withoutCategories(it, choice.leftOut) }) }
            else list.map(::numbersOnly),
        )
    }

    /** [e] without words from notes. Loading, dictating and speed tests answer with figures of the app's own. */
    fun numbersOnly(e: Entry): Entry = e.copy(
        sent = null, answer = e.answer.takeIf { e.kind == Kind.LOAD || e.kind == Kind.BENCH || e.kind == Kind.DICTATE },
        chars = e.chars ?: e.answer?.length, sentChars = e.sent?.length,
    )
}
