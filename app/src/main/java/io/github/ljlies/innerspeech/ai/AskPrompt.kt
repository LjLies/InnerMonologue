// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import io.github.ljlies.innerspeech.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Asking the notes a question ("when is the dentist?", "which notes are about cooking?"): the
 * best few notes found, each with its day and category, and the question go to the language
 * model, which answers from them and says which it used. Tried on Gemma 4 E2B (docs/research.md
 * §7; topic questions in tools/ask_topic_test.py).
 */
object AskPrompt {
    // LLM PROMPT: asking the notes: the instructions
    val SYSTEM = """
        You answer a person's question from their own voice notes, given below with the day each was recorded and its category. Use only what the notes say; don't add advice or anything else. Answer in one or two short sentences, in the language of the question. If the question asks which notes are about something, the answer is the notes on that subject, even when they say it in other words: say in a few words what they are about, in a sentence that is complete without the note numbers, without listing them. Write no note numbers in your sentences: put them only at the very end, in square brackets: [2] or [1, 3].
        If the notes don't answer the question, answer only: NOT FOUND
    """.trimIndent()

    // LLM PROMPT: asking the notes: added to the instructions when the question names a time
    /**
     * [SYSTEM] for a question that names a time ("my appointments between tomorrow and next week"):
     * the app works out the dates, which Gemma gets wrong, and gives both what is due and what was
     * written then ([RangeRequest]); Gemma tells which was asked for (LjL, 24 December;
     * tools/ask_range_test.py).
     */
    val SYSTEM_IN_RANGE = SYSTEM.replace(
        "\nIf the notes don't", "\n" + """
        The question may be about a time range. If so, the app has already worked out the dates: use the two lists for that range below, and don't work out dates yourself. For what the person said or wrote, answer from the notes written in it. For appointments, reminders and things to do, answer from the reminders due in it. Name each one that fits the question, with its day and time if it has one, and cite its number.
        """.trimIndent() + "\nIf the notes don't",
    )

    // LLM PROMPT: asking the notes: words to search for
    /**
     * Words to look for, when there's no search model to search by meaning: they find twice as
     * many notes by word as the question's own words (research.md §7).
     */
    val KEYWORDS = """
        You help search a person's voice notes, written in Italian or English. Given what they are looking for, write the words most likely to appear in the note itself: the key nouns and verbs, with common synonyms, each in both Italian and English. Leave out question words and words like "note", "said", "find". Answer with one line of 6 to 10 single words, separated by commas, and nothing else.
    """.trimIndent()

    /**
     * How many notes are given to the model in each round. A question is first answered from the
     * best 5; when the answer cites every one of them, there may be more, and it is asked again
     * with 10, then 20 (LjL, 20 December: 10 at once was slower, and most questions need fewer).
     */
    val ROUNDS = listOf(5, 10, 20)
    val MAX_NOTES = ROUNDS.last()

    /** How much of each note goes in, for [count] notes: all of them stay well inside the model's 4096 tokens. */
    fun noteChars(count: Int): Int = if (count <= 10) 800 else 400

    private val day = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)

    // LLM PROMPT: asking the notes: the question and the notes found
    /** [about]: something to say of the notes, before the question ([RangeRequest.nothingThen]). */
    fun user(question: String, notes: List<Note>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault(), about: String? = null): String = buildString {
        val chars = noteChars(notes.size)
        append("Today: ").append(day.format(today)).append("\n\nNotes:\n")
        notes.forEachIndexed { i, n ->
            val d = Instant.ofEpochMilli(n.created).atZone(zone).toLocalDate()
            append('[').append(i + 1).append("] ").append(day.format(d))
            if (n.category.isNotBlank()) append(" · ").append(n.category.trim())
            append(": ").append(n.displayTitle).append('\n')
            append(n.displayBody.take(chars).trim()).append("\n\n")
        }
        if (about != null) append(about).append("\n\n")
        append("Question: ").append(question.trim())
    }

    /**
     * What the Timings log keeps of [user]'s request: the question and each note's number, day
     * and title, not its text, which made the log very long once asking went in rounds (LjL).
     */
    fun logged(question: String, notes: List<Note>, zone: ZoneId = ZoneId.systemDefault(), about: String? = null): String = buildString {
        notes.forEachIndexed { i, n ->
            val d = Instant.ofEpochMilli(n.created).atZone(zone).toLocalDate()
            append('[').append(i + 1).append("] ").append(short.format(d)).append(": ").append(n.displayTitle).append('\n')
        }
        if (about != null) append(about).append('\n')
        append("Question: ").append(question.trim())
    }

    private val short = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

    data class Answer(val text: String, val cited: List<Int>, val found: Boolean)

    private val brackets = Regex("""\s*\[(\d+(?:\s*,\s*\d+)*)]""")

    /** Numbers in a row inside a sentence: "[1], [2] and [3]", taken out together with what joins them. */
    private val bracketRun = Regex("""\s*\[\d+(?:\s*,\s*\d+)*](?:\s*,?\s*(?:and|or|e|o|ed)?\s*\[\d+(?:\s*,\s*\d+)*])+""", RegexOption.IGNORE_CASE)
    private val noteOf = Regex("""\s*\(?\bnot[ea]s?\s+(?:of\s+)?(\d+)\)?""", RegexOption.IGNORE_CASE)

    /** Reads the answer: its text without the note numbers, and the notes cited (0-based). */
    fun parse(output: String, count: Int): Answer {
        val t = output.trim()
        if (t.isEmpty() || t.uppercase().startsWith("NOT FOUND")) return Answer("", emptyList(), false)
        // "There are no notes about gardening. [NOT FOUND]"
        if (t.contains("NOT FOUND") && !brackets.containsMatchIn(t)) return Answer("", emptyList(), false)
        val cited = (brackets.findAll(t).flatMap { m -> m.groupValues[1].split(',').map { it.trim().toInt() } } +
            noteOf.findAll(t).map { it.groupValues[1].toInt() })
            .filter { it in 1..count }.map { it - 1 }.distinct().toList()
        val text = t.replace(bracketRun, "").replace(brackets, "").replace(noteOf, "").replace(Regex("\\s+([.,;!?])"), "$1").trim()
            // "The notes about app coding are [2, 3, 4, 5]." lost its list: the notes are shown below it
            .replace(listEnd, "$1:")
            // "… projects. [2] mentions …": a sentence that began with its number
            .replace(Regex("""([.!?]\s+)(\p{Ll})""")) { it.groupValues[1] + it.groupValues[2].uppercase() }
        return Answer(text.replaceFirstChar { it.uppercase() }, cited, true)
    }

    /**
     * What is read aloud: [text], and when it ends on a colon ("The notes about app coding are:"),
     * the titles of the notes it introduces, which the screen shows under it (LjL, 20 December).
     */
    fun spoken(text: String, titles: List<String>): String =
        if (text.endsWith(":") && titles.isNotEmpty()) text + " " + titles.joinToString(", ") + "." else text

    /** A sentence that ends on "are" or "is" once its note numbers are gone, in English or Italian. */
    private val listEnd = Regex("""(?<!\p{L})(are|is|include|includes|sono|è|riguardano)\s*\.$""", RegexOption.IGNORE_CASE)

    fun keywords(output: String): List<String> =
        output.split(',', '\n', ';').map { it.trim().trim('.', '"', '*') }.filter { it.isNotEmpty() }

    /** Words a question begins with, in the languages the app knows (data/Language.kt). */
    val QUESTION_WORDS = setOf(
        "what", "when", "where", "who", "how", "which", "why", "did", "do", "does", "is", "are", "was", "were", "have", "had",
        "cosa", "che", "quando", "dove", "chi", "come", "quale", "quali", "perché", "perche", "quanto", "quanti", "quante",
        "devo", "ho", "avevo", "ero", "c'è", "è",
        "wann", "wo", "wer", "wie", "welche", "welcher", "welches", "warum", "wieviel", "wohin", "muss", "habe", "hatte",
        "quoi", "quand", "où", "qui", "comment", "quels", "quelles", "pourquoi", "combien",
        "qu'est-ce", "est-ce", "ai-je", "dois-je",
        "qué", "cuándo", "cuando", "dónde", "donde", "quién", "quien", "cómo", "cuál", "cuáles", "cual", "cuales",
        "cuánto", "cuántos", "cuántas", "tenía",
    )

    /**
     * Phrases that open a question or a request to the notes without a question word ("please
     * tell me…", "vorrei sapere…"; LjL, 20 December). Not "per favore", which an Italian doesn't
     * put before a question. Typed or said in the search box only: the assistant tells notes
     * from requests with its own rules (voice/RequestDetector.kt), where these begin notes too.
     */
    val OPENERS = listOf(
        "please", "tell me", "i'd like to know", "i would like to know", "i want to know", "i wonder",
        "can you", "could you", "do you know", "show me which", "show me what",
        "dimmi", "mi dici", "mi sai dire", "puoi dirmi", "vorrei sapere", "voglio sapere", "sai",
        "bitte", "sag mir", "ich möchte wissen", "ich will wissen", "weißt du", "kannst du", "zeig mir",
        "dis-moi", "dites-moi", "je voudrais savoir", "je veux savoir", "peux-tu", "pouvez-vous", "montre-moi",
        "dime", "por favor", "quiero saber", "me gustaría saber", "quisiera saber", "puedes decirme", "muéstrame",
    )

    /** The opener [query] begins with ([OPENERS]), as typed, or null. */
    fun opener(query: String): String? {
        val q = query.trim().lowercase().replace('’', '\'')
        val o = OPENERS.firstOrNull { q.startsWith(it) && q.length > it.length && !q[it.length].isLetterOrDigit() } ?: return null
        return query.trim().take(o.length)
    }

    /** Whether a search looks like a question worth answering, rather than words to find. */
    fun isQuestion(query: String): Boolean {
        val q = query.trim()
        if (q.endsWith("?")) return true
        val words = q.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.size >= 3 && (words.first() in QUESTION_WORDS || opener(q) != null)
    }
}
