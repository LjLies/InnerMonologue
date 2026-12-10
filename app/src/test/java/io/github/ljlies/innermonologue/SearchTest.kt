// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.SearchModel
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Search
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {
    @Test
    fun wordMatchesFirstThenCloseInMeaning() {
        // Scores like EmbeddingGemma 2's in our test: the right note ~0.78, wrong ones ~0.62-0.72
        val scores = listOf(1L to 0.62f, 2L to 0.78f, 3L to 0.72f, 4L to 0.71f, 5L to 0.69f, 6L to 0.66f)
        val r = Search.combine(exact = listOf(5L), scores = scores)
        assertEquals(listOf(5L), r.exact)
        // Within 0.08 of the best and at least 0.68; the word match isn't repeated
        assertEquals(listOf(2L, 3L, 4L), r.related)
        assertEquals(listOf(5L, 2L, 3L, 4L), r.all)
    }

    @Test
    fun nonsenseFindsNothingByMeaning() {
        // "zzz qwerty" peaked at 0.67
        assertEquals(emptyList<Long>(), Search.combine(emptyList(), listOf(1L to 0.67f, 2L to 0.65f)).related)
    }

    @Test
    fun atMostFiveRelated() {
        val r = Search.combine(emptyList(), (1L..10L).map { it to 0.80f })
        assertEquals(Search.MAX_RELATED, r.related.size)
    }

    @Test
    fun vectorsSurviveTheDatabase() {
        val v = floatArrayOf(0.5f, -0.25f, 1e-7f, 3f)
        assertArrayEquals(v, NoteStore.blobToFloats(NoteStore.floatsToBlob(v)), 0f)
    }

    @Test
    fun similarityOfUnitVectors() {
        val a = SearchModel.normalize(floatArrayOf(3f, 4f))
        assertEquals(1f, SearchModel.similarity(a, a), 1e-6f)
        assertEquals(0f, SearchModel.similarity(a, floatArrayOf(1f)), 0f) // different sizes
        assertEquals(0.6f, a[0], 1e-6f)
    }
}
