// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import org.robolectric.RuntimeEnvironment
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Segment
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.data.firstWords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class NoteStoreTest {
    private val store = NoteStore(RuntimeEnvironment.getApplication(), name = null) // in memory

    private fun add(created: Long, title: String, body: String, transcript: String = "", category: String = "") =
        store.add(Note(0, created, title = title, body = body, transcript = transcript, category = category, stage = Stage.DONE))

    @Test
    fun addsUpdatesAndDeletes() {
        val id = store.add(Note(0, 1000, transcript = "ciao", segments = listOf(Segment(0, 500, "ciao")), tags = listOf("a", "b")))
        assertEquals(Stage.RECORDING, store.get(id)!!.stage)
        assertEquals(listOf(Segment(0, 500, "ciao")), store.get(id)!!.segments)
        assertEquals(listOf("a", "b"), store.get(id)!!.tags)
        store.update(id) { it.copy(title = "Saluti", stage = Stage.DONE, tidied = true) }
        assertEquals("Saluti", store.notes.value.single().title)
        assertTrue(store.notes.value.single().tidied)
        store.delete(id)
        assertNull(store.get(id))
        assertTrue(store.notes.value.isEmpty())
    }

    @Test
    fun newestFirst() {
        add(1000, "old", "")
        add(3000, "new", "")
        add(2000, "middle", "")
        assertEquals(listOf("new", "middle", "old"), store.notes.value.map { it.title })
    }

    @Test
    fun searchesWordsAsPrefixesAcrossFields() {
        val garden = add(1000, "Note sul giardino", "- Comprare un fungicida", transcript = "allora ehm il giardino", category = "Casa")
        val trip = add(2000, "Lisbon trip", "- Check flights from Milan", category = "Travel")
        assertEquals(listOf(garden), store.search("fungic"))
        assertEquals(listOf(garden), store.search("GIARD"))
        assertEquals(listOf(trip), store.search("milan flight"))
        assertEquals(listOf(trip), store.search("travel"))
        assertEquals(emptyList<Long>(), store.search("milan giardino"))
        assertEquals(listOf(trip, garden), store.search("  "))
        // The index follows updates
        store.update(garden) { it.copy(body = "- Potare la rosa") }
        assertEquals(emptyList<Long>(), store.search("fungicida"))
        assertEquals(listOf(garden), store.search("rosa"))
    }

    @Test
    fun aSentenceFindsNotesWithSomeOfItsWords() {
        val dentist = add(1000, "Dentista", "Appuntamento dal dentista martedì")
        val books = add(2000, "Libri da comprare", "- Il nome della rosa")
        add(3000, "Spesa", "- Latte\n- Pane")
        add(4000, "Idee", "Una nota su qualcosa")
        // Not every word is in the note, so the plain search finds nothing
        val query = "trovami quella nota dove ho parlato del dentista"
        assertEquals(emptyList<Long>(), store.search(query))
        assertEquals(listOf(dentist), store.searchSome(query))
        // One word each, as rare: the newer first
        assertEquals(listOf(books, dentist), store.searchSome("the books and the dentist rosa"))
        // Rarer words count more: now two notes have "rosa", one "dentista"
        add(5000, "Giardino", "Potare la rosa")
        assertEquals(dentist, store.searchSome("the books and the dentist rosa").first())
        // Short queries need every word
        assertEquals(emptyList<Long>(), store.searchSome("dentista libri"))
    }

    @Test
    fun searchIgnoresAccents() {
        val id = add(1000, "Perché sì", "Città e caffè")
        assertEquals(listOf(id), store.search("perche citta caffe"))
    }

    @Test
    fun ftsQueryQuotesNothingDangerous() {
        assertEquals("milan* flight*", NoteStore.ftsQuery("Milan, flight!"))
        assertEquals("a* or* b*", NoteStore.ftsQuery("a OR \"b\""))
        assertNull(NoteStore.ftsQuery("*** ()"))
    }

    @Test
    fun categoriesByUse() {
        add(1, "", "", category = "Lavoro")
        add(2, "", "", category = "Casa")
        add(3, "", "", category = "Casa")
        add(4, "", "", category = "")
        assertEquals(listOf("Casa", "Lavoro"), store.categories())
    }

    @Test
    fun vectorsAreKeptPerTextAndDroppedWithTheNote() {
        val a = add(1000, "Dentista", "Spostare l'appuntamento")
        val b = add(2000, "Spesa", "- Latte")
        val key = { n: Note -> "m:" + n.searchText.hashCode() }
        assertEquals(setOf(a, b), store.needingVectors(key).map { it.id }.toSet())
        store.setVector(a, key(store.get(a)!!), floatArrayOf(1f, 0f))
        assertEquals(listOf(b), store.needingVectors(key).map { it.id })
        assertEquals(setOf(a), store.vectors(key).keys)
        // Changing the text makes the vector outdated
        store.update(a) { it.copy(body = "Spostare l'appuntamento a martedì") }
        assertEquals(setOf(a, b), store.needingVectors(key).map { it.id }.toSet())
        assertTrue(store.vectors(key).isEmpty())
        store.setVector(a, key(store.get(a)!!), floatArrayOf(0f, 1f))
        store.delete(a)
        assertTrue(store.vectors(key).isEmpty())
        // Notes still on their way aren't indexed yet
        store.add(Note(0, 3000, transcript = "in arrivo", stage = Stage.TIDYING))
        assertEquals(listOf(b), store.needingVectors(key).map { it.id })
    }

    @Test
    fun displayFallsBackToTheTranscript() {
        val n = Note(0, 0, transcript = "domani devo ricordarmi di chiamare il dentista per spostare l'appuntamento")
        assertEquals("domani devo ricordarmi di chiamare il dentista…", n.displayTitle)
        assertEquals(n.transcript, n.displayBody)
        assertEquals("uno due", "uno due".firstWords(7))
    }
}
