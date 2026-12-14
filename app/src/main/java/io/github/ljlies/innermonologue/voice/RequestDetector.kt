// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.voice

import java.text.Normalizer

/**
 * Tells, from the words heard so far, whether the person is dictating a note or making a
 * request (a question for the notes, or words to find), while they speak (docs/design.md, "The
 * assistant"). Plain rules on the live text, no model: it is asked every time the engine writes
 * something, and it doesn't depend on any language model runtime.
 *
 * Unsure counts as a note: a note is never cut off, a request is. So a request needs a clear
 * sign (the engine's "?", a question word or "find" first), and turns into a note when it goes
 * on like one. A note never turns back.
 */
object RequestDetector {
    enum class Kind {
        /** Not enough to tell yet: treated as a note. */
        UNSURE,
        NOTE,

        /** A question to answer from the notes. */
        QUESTION,

        /** Words to find in the notes. */
        SEARCH;

        val isRequest: Boolean get() = this == QUESTION || this == SEARCH
    }

    /** Fewer words than this, without a "?", aren't enough to call a request. */
    const val MIN_WORDS = 3

    /** A request this long is a note being dictated. */
    const val MAX_WORDS = 30

    /** Speaking this long is a note, whatever it started like. */
    const val MAX_SPEECH_MS = 15_000L

    /** After a sentence that isn't a question, this many more words make it a note. */
    private const val WORDS_AFTER = 4

    /**
     * What [text] is, given what it was before ([previous]): a note stays a note. [speechMs] is
     * how long the person has been speaking.
     */
    fun next(previous: Kind, text: String, speechMs: Long = 0): Kind =
        if (previous == Kind.NOTE) Kind.NOTE else read(text, speechMs)

    /** What [text] looks like on its own. */
    fun read(text: String, speechMs: Long = 0): Kind {
        val words = words(text)
        if (words.isEmpty()) return Kind.UNSURE
        if (words.size > MAX_WORDS || speechMs > MAX_SPEECH_MS) return Kind.NOTE
        if (goesOnAfterStatement(text)) return Kind.NOTE
        // The engine heard a question: that beats an opening ("Devo comprare il latte?")
        val asked = text.trimEnd().endsWith("?") || firstSentence(text).endsWith("?")
        if (!asked && startsWith(words, NOTE_OPENINGS)) return Kind.NOTE
        val search = startsWith(words, SEARCH_OPENINGS)
        val question = startsWith(words, QUESTION_OPENINGS)
        if (search && words.size >= 2) return Kind.SEARCH // "find" and what
        if (!asked && words.size < MIN_WORDS) return Kind.UNSURE
        return when {
            search -> Kind.SEARCH
            asked || question -> Kind.QUESTION
            else -> Kind.UNSURE
        }
    }

    /**
     * What to search for in a request: without its search opening ("find", "cerca") and the
     * final "?". A question is searched for whole, as typed in the search bar.
     */
    fun query(text: String): String {
        val t = text.trim().trimEnd('?', '.', '!', ' ')
        val opening = SEARCH_OPENINGS.filter { o -> words(t).take(o.size) == o }.maxByOrNull { it.size } ?: return t
        val tokens = wordPattern.findAll(t).toList()
        if (tokens.size <= opening.size) return t
        return t.substring(tokens[opening.size].range.first).trim()
    }

    private val wordPattern = Regex("[\\p{L}\\p{N}]+(?:['’][\\p{L}\\p{N}]+)*")

    /** Lower case, accents kept apart from letters and dropped, apostrophes kept inside words. */
    internal fun words(text: String): List<String> =
        Regex("[\\p{L}\\p{N}]+(?:['’][\\p{L}\\p{N}]+)*").findAll(
            Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), ""),
        ).map { it.value.replace('’', '\'') }.toList()

    private fun startsWith(words: List<String>, openings: List<List<String>>): Boolean =
        openings.any { o -> words.size >= o.size && words.subList(0, o.size) == o }

    private val sentenceEnd = Regex("[.!?…]+(?=\\s+\\S)")

    private fun firstSentence(text: String): String {
        val t = text.trim()
        val end = sentenceEnd.find(t) ?: return t
        return t.substring(0, end.range.last + 1)
    }

    /**
     * A sentence that isn't a question, followed by more words: dictating. A question can be
     * followed by another ("When is it? At what time?"), and a few words after a full stop may
     * just be the engine taking a pause for an end.
     */
    private fun goesOnAfterStatement(text: String): Boolean {
        val t = text.trim()
        for (m in sentenceEnd.findAll(t)) {
            if (m.value.contains('?')) continue
            if (words(t.substring(m.range.last + 1)).size >= WORDS_AFTER) return true
        }
        return false
    }

    private fun list(vararg s: String) = s.map { words(it) }

    /** Openings of a note, a to-do or a reminder: never a request. */
    private val NOTE_OPENINGS = list(
        // English
        "remind me", "reminder", "note that", "note to self", "memo", "idea", "to do", "todo",
        "i have to", "i've got to", "i need to", "i must", "i should", "i want to", "i'd like to",
        "don't forget", "do not forget", "remember to", "remember that",
        // Italian
        "ricordami", "ricordarmi", "ricorda", "ricordati", "ricordarsi", "promemoria", "nota", "appunto", "idea",
        "devo", "dovrei", "bisogna", "voglio", "vorrei", "non dimenticare", "non scordare", "da fare",
    )

    /** Openings of words to find. */
    private val SEARCH_OPENINGS = list(
        // English
        "find", "search", "search for", "look for", "look up", "show me", "open my note", "open the note",
        // Italian
        "cerca", "cercami", "trova", "trovami", "mostrami", "fammi vedere", "apri la nota", "ricerca",
    )

    /**
     * Openings of a question. Not "do" alone ("do the laundry" is a to-do), nor Italian's "ho",
     * "c'è", "devo" (AskPrompt takes those in a typed search): spoken, they begin notes as often;
     * Italian yes-or-no questions are told by the engine's "?".
     */
    private val QUESTION_OPENINGS = list(
        // English
        "what", "what's", "when", "when's", "where", "where's", "who", "who's", "whose", "how", "how's", "which", "why",
        "did", "didn't", "do i", "do you", "do we", "does", "is", "isn't", "are", "aren't", "was", "were",
        "have i", "has", "had i", "can you", "could you", "tell me",
        "domanda", "question",
        // Italian
        "cosa", "che cosa", "cos'e", "quando", "dove", "dov'e", "chi", "come", "com'e", "quale", "qual", "quali",
        "perche", "quanto", "quanta", "quanti", "quante", "dimmi", "sai",
    )
}
