// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import android.content.Context
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.AskPrompt
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.ai.SearchModel
import io.github.ljlies.innermonologue.store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Search: the notes containing the words first (full-text index), then the ones closest in
 * meaning (the search model's vectors), then, for a longer query, those with some of its words.
 * A word search finds what you remember saying; a meaning search finds it when you remember what
 * it was about but not the words. Notes with only some of the words come last: put before the
 * meaning ones, they pushed the right note down (34 of 36 test queries found it first, 31 then;
 * research.md §7).
 */
object Search {
    /**
     * EmbeddingGemma 2 scores in our test (docs/research.md §2): right notes 0.68-0.83, the best
     * wrong one 0.62-0.75, nonsense up to 0.67. So: only scores of at least [FLOOR], close to the
     * best one ([MARGIN]), at most [MAX_RELATED] of them. To be tuned on real notes.
     */
    const val FLOOR = 0.68f
    const val MARGIN = 0.08f
    const val MAX_RELATED = 5

    data class Results(
        /** Notes containing every word, newest first. */
        val exact: List<Long>,
        /** Notes close in meaning that don't contain every word, closest first. */
        val related: List<Long>,
        /** For a longer query, notes with some of its words that aren't above, best first. */
        val partial: List<Long> = emptyList(),
        /** The next ones close in meaning, not shown, given to the model with the rest when asking. */
        val alsoRelated: List<Long> = emptyList(),
    ) {
        val all: List<Long> get() = exact + related + partial

        /** What a question is answered from, best first ([AskPrompt.MAX_NOTES] of them are sent). */
        val forAsk: List<Long> get() = exact + related + alsoRelated + partial.filter { it !in alsoRelated }
    }

    /** What the search model's vector of [note] is made from, to know when it's outdated. */
    fun key(note: Note): String = SearchModel.ID + ":" + note.searchText.hashCode()

    /** Combines the word matches with the meaning scores (note id to similarity). */
    fun combine(exact: List<Long>, scores: List<Pair<Long, Float>>, partial: List<Long> = emptyList()): Results {
        val sorted = scores.sortedByDescending { it.second }
        val best = sorted.firstOrNull()?.second
        val related = if (best == null) emptyList() else sorted.asSequence()
            .filter { it.second >= FLOOR && it.second >= best - MARGIN && it.first !in exact }
            .take(maxOf(MAX_RELATED, AskPrompt.MAX_NOTES)).map { it.first }.toList()
        val shown = related.take(MAX_RELATED)
        return Results(exact, shown, partial.filter { it !in exact && it !in shown }, related.drop(MAX_RELATED))
    }

    /** Words that frame a question about the notes ("which notes are about…") and say nothing of what. */
    private val FRAME = setOf(
        "are", "is", "do", "i", "me", "my", "need", "to", "of", "in", "on", "talks", "mention", "mentions",
        "parlano", "parla", "di", "riguardano", "riguarda", "mi", "mente",
    )

    /**
     * What the search model is given for [query]: the words without the frame of a question.
     * "Which notes are about cooking?" is closest in meaning to notes about notes, which is most
     * of LjL's (the app is a notes app); "cooking" finds the recipes (research.md §7). The query
     * as typed if nothing is left.
     */
    fun meaningQuery(query: String): String {
        val asked = AskPrompt.opener(query)?.let { query.trim().drop(it.length) } ?: query
        val kept = Regex("""[\p{L}\p{N}'’-]+""").findAll(asked).map { it.value }
            .filter { w ->
                val l = w.lowercase().replace('’', '\'').removeSuffix("'s")
                l !in NoteStore.STOPWORDS && l !in FRAME && l !in AskPrompt.QUESTION_WORDS
            }
            .toList()
        return if (kept.isEmpty()) query.trim() else kept.joinToString(" ")
    }

    /** Searches the notes for [query]; null if it's blank. */
    suspend fun run(context: Context, query: String): Results? = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext null
        val store = context.store
        val exact = store.search(query)
        val partial = store.searchSome(query)
        val useMeaning = Settings(context).smartSearch && Model.SEARCH.installed(context)
        val vector = if (useMeaning) SearchModel.embed(context, meaningQuery(query)) else null
        val scores = if (vector == null) emptyList() else store.vectors(::key).map { (id, v) -> id to SearchModel.similarity(vector, v) }
        combine(exact, scores, partial)
    }
}
