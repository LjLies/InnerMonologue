// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import android.content.Context
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.ai.SearchModel
import io.github.ljlies.innermonologue.store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Search: the notes containing the words first (full-text index), then the ones closest in
 * meaning (the search model's vectors). A word search finds what you remember saying; a meaning
 * search finds it when you remember what it was about but not the words.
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
        /**
         * Notes containing every word, newest first; for a longer query, then those containing
         * some of its words, best first.
         */
        val exact: List<Long>,
        /** Notes close in meaning that don't contain every word, closest first. */
        val related: List<Long>,
    ) {
        val all: List<Long> get() = exact + related
    }

    /** What the search model's vector of [note] is made from, to know when it's outdated. */
    fun key(note: Note): String = SearchModel.ID + ":" + note.searchText.hashCode()

    /** Combines the word matches with the meaning scores (note id to similarity). */
    fun combine(exact: List<Long>, scores: List<Pair<Long, Float>>): Results {
        val sorted = scores.sortedByDescending { it.second }
        val best = sorted.firstOrNull()?.second ?: return Results(exact, emptyList())
        val related = sorted.asSequence()
            .filter { it.second >= FLOOR && it.second >= best - MARGIN && it.first !in exact }
            .take(MAX_RELATED).map { it.first }.toList()
        return Results(exact, related)
    }

    /** Searches the notes for [query]; null if it's blank. */
    suspend fun run(context: Context, query: String): Results? = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext null
        val store = context.store
        val exact = store.search(query) + store.searchSome(query)
        val useMeaning = Settings(context).smartSearch && Model.SEARCH.installed(context)
        val vector = if (useMeaning) SearchModel.embed(context, query) else null
        if (vector == null) return@withContext Results(exact, emptyList())
        val scores = store.vectors(::key).map { (id, v) -> id to SearchModel.similarity(vector, v) }
        combine(exact, scores)
    }
}
