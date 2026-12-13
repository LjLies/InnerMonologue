// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import io.github.ljlies.innermonologue.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Asking the notes a question ("when is the dentist?"): the best few notes found and the
 * question go to the language model, which answers from them and says which it used. Tried on
 * Gemma 4 E2B (docs/research.md §7).
 */
object AskPrompt {
    // LLM PROMPT: asking the notes: the instructions
    val SYSTEM = """
        You answer a person's question from their own voice notes, given below with the day each was recorded. Use only what the notes say; don't add advice or anything else. Answer in one or two short sentences, in the language of the question. End with the numbers of the notes you used, in square brackets: [2] or [1, 3].
        If the notes don't answer the question, answer only: NOT FOUND
    """.trimIndent()

    // LLM PROMPT: asking the notes: words to search for
    /**
     * Words to look for, when there's no search model to search by meaning: they find twice as
     * many notes by word as the question's own words (research.md §7).
     */
    val KEYWORDS = """
        You help search a person's voice notes, written in Italian or English. Given what they are looking for, write the words most likely to appear in the note itself: the key nouns and verbs, with common synonyms, each in both Italian and English. Leave out question words and words like "note", "said", "find". Answer with one line of 6 to 10 single words, separated by commas, and nothing else.
    """.trimIndent()

    /** How many notes are given to the model, and how much of each. */
    const val MAX_NOTES = 5
    private const val MAX_NOTE_CHARS = 1500

    private val day = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)

    // LLM PROMPT: asking the notes: the question and the notes found
    fun user(question: String, notes: List<Note>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): String = buildString {
        append("Today: ").append(day.format(today)).append("\n\nNotes:\n")
        notes.forEachIndexed { i, n ->
            val d = Instant.ofEpochMilli(n.created).atZone(zone).toLocalDate()
            append('[').append(i + 1).append("] ").append(day.format(d)).append(": ").append(n.displayTitle).append('\n')
            append(n.displayBody.take(MAX_NOTE_CHARS).trim()).append("\n\n")
        }
        append("Question: ").append(question.trim())
    }

    data class Answer(val text: String, val cited: List<Int>, val found: Boolean)

    private val brackets = Regex("""\s*\[(\d+(?:\s*,\s*\d+)*)]""")
    private val noteOf = Regex("""\s*\(?\bnot[ea]s?\s+(?:of\s+)?(\d+)\)?""", RegexOption.IGNORE_CASE)

    /** Reads the answer: its text without the note numbers, and the notes cited (0-based). */
    fun parse(output: String, count: Int): Answer {
        val t = output.trim()
        if (t.isEmpty() || t.uppercase().startsWith("NOT FOUND")) return Answer("", emptyList(), false)
        val cited = (brackets.findAll(t).flatMap { m -> m.groupValues[1].split(',').map { it.trim().toInt() } } +
            noteOf.findAll(t).map { it.groupValues[1].toInt() })
            .filter { it in 1..count }.map { it - 1 }.distinct().toList()
        val text = t.replace(brackets, "").replace(noteOf, "").replace(Regex("\\s+([.,;!?])"), "$1").trim()
        return Answer(text, cited, true)
    }

    fun keywords(output: String): List<String> =
        output.split(',', '\n', ';').map { it.trim().trim('.', '"', '*') }.filter { it.isNotEmpty() }

    private val QUESTION_WORDS = setOf(
        "what", "when", "where", "who", "how", "which", "why", "did", "do", "does", "is", "are", "was", "were", "have", "had",
        "cosa", "che", "quando", "dove", "chi", "come", "quale", "quali", "perché", "perche", "quanto", "quanti", "quante",
        "devo", "ho", "avevo", "ero", "c'è", "è",
    )

    /** Whether a search looks like a question worth answering, rather than words to find. */
    fun isQuestion(query: String): Boolean {
        val q = query.trim()
        if (q.endsWith("?")) return true
        val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.size >= 3 && words.first() in QUESTION_WORDS
    }
}
