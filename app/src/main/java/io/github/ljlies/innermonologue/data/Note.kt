// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * A timed piece of the transcript (a sentence or an utterance), in milliseconds from the start
 * of the recording: exact when the speech engine gives timings (Open Transcribe), [estimated]
 * when the app worked them out from when the text arrived. [words], when the engine gives them
 * (Android 14's word timings), are when each word starts.
 */
data class Segment(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val estimated: Boolean = false,
    val words: List<Word> = emptyList(),
)

/** A word and when it starts. */
data class Word(val startMs: Long, val text: String)

/** Where a note is on its way from recording to a tidy written note. */
enum class Stage {
    /** Being recorded now (or the app was killed while recording: recovered at start). */
    RECORDING,

    /** The recording waits to be transcribed from its file. */
    TRANSCRIBING,

    /** The transcript waits for the language model. */
    TIDYING,

    /** Nothing left to do. [Note.tidied] says whether the model wrote the title and text. */
    DONE,
}

/** What a voice note was: a note, or only a command ("I've done the books, cross it off"). */
enum class Kind { NOTE, COMMAND }

data class Note(
    val id: Long,
    val created: Long,
    val durationMs: Long = 0,
    /** File name of the recording in the audio folder, or null if it was deleted. */
    val audio: String? = null,
    /** What the speech engine heard. */
    val transcript: String = "",
    val segments: List<Segment> = emptyList(),
    val title: String = "",
    /** The tidy note: plain text, "- " bullets, "## " headings (see ui/NoteText.kt). */
    val body: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    val stage: Stage = Stage.RECORDING,
    val tidied: Boolean = false,
    /** Why the last step couldn't be done (shown on the note), if it couldn't. */
    val problem: String? = null,
    val kind: Kind = Kind.NOTE,
    /** Whether the language model has looked for to-dos, reminders and things done. */
    val understood: Boolean = false,
    /**
     * Open to-dos or reminders ([Todo.key], [Reminder.key]) the speaker said were done without
     * making clear which: the note asks which.
     */
    val choices: List<String> = emptyList(),
    /** The pin is shared by the items on this note's card. Older cards stay active. */
    val pinned: Boolean = true,
    /** Counts from tidying, or -1 when the answer didn't include a count. */
    val expectedReminders: Int = -1,
    val expectedTodos: Int = -1,
) {
    val expectedItems: Int get() = expectedReminders.coerceAtLeast(0) + expectedTodos.coerceAtLeast(0)

    fun counted(reminders: Int?, todos: Int?) = copy(
        expectedReminders = reminders ?: -1, expectedTodos = todos ?: -1,
        pinned = reminders != 0 || todos != 0,
    )

    /** The title to show: the model's, or the first words of what was said. */
    val displayTitle: String
        get() = title.ifBlank { transcript.firstWords(7) }

    /** The text to show: the tidy note, or the transcript until there is one. */
    val displayBody: String
        get() = body.ifBlank { transcript }

    /**
     * What search by meaning looks at: the category, the title and the text. The category lets
     * "which notes are about coding?" find notes filed under it that never say the word
     * (docs/research.md §7).
     */
    val searchText: String
        get() = ((if (category.isBlank()) "" else category.trim() + ": ") + displayTitle + "\n" + displayBody).trim()

    companion object {
        fun segmentsToJson(list: List<Segment>): String = JSONArray().apply {
            for (s in list) put(
                JSONObject().put("s", s.startMs).put("e", s.endMs).put("t", s.text).apply {
                    if (s.estimated) put("x", true)
                    if (s.words.isNotEmpty()) put("w", JSONArray().apply { s.words.forEach { w -> put(JSONArray().put(w.startMs).put(w.text)) } })
                },
            )
        }.toString()

        fun segmentsFromJson(json: String?): List<Segment> = runCatching {
            val a = JSONArray(json ?: return emptyList())
            List(a.length()) {
                a.getJSONObject(it).let { o ->
                    val w = o.optJSONArray("w")
                    Segment(
                        o.getLong("s"), o.getLong("e"), o.getString("t"), o.optBoolean("x"),
                        if (w == null) emptyList() else List(w.length()) { i -> w.getJSONArray(i).let { p -> Word(p.getLong(0), p.getString(1)) } },
                    )
                }
            }
        }.getOrDefault(emptyList())

        fun tagsToJson(list: List<String>): String = JSONArray(list).toString()

        fun tagsFromJson(json: String?): List<String> = runCatching {
            val a = JSONArray(json ?: return emptyList())
            List(a.length()) { a.getString(it) }
        }.getOrDefault(emptyList())
    }
}

/** The first [n] words of the text, with an ellipsis if there were more. */
fun String.firstWords(n: Int): String {
    val words = trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    val head = words.take(n).joinToString(" ").trimEnd(',', ';', ':', '.')
    return if (words.size > n) "$head…" else head
}
