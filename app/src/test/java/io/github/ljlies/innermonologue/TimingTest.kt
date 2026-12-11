// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.Segment
import io.github.ljlies.innermonologue.data.Timing
import io.github.ljlies.innermonologue.data.Word
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // for org.json
@Config(sdk = [35])
class TimingTest {
    private val text = "I need bread. And milk too! Then call Anna."

    private fun word(range: IntRange) = text.substring(range)

    @Test
    fun sentences() {
        assertEquals(listOf("I need bread.", "And milk too!", "Then call Anna."), Timing.sentences(text).map { text.substring(it) })
        // No punctuation: pieces of 15 words
        val long = (1..20).joinToString(" ") { "w$it" }
        assertEquals(2, Timing.sentences(long).size)
    }

    @Test
    fun estimatedByLength() {
        val pieces = Timing.estimate(text, 4100)
        assertEquals(3, pieces.size)
        assertEquals(0L, pieces[0].startMs)
        assertEquals(4100L, pieces[2].endMs)
        // Halfway through: in the second sentence
        val (sentence, w) = Timing.at(text, pieces, 2050)!!
        assertEquals("And milk too!", text.substring(sentence.first, sentence.last + 1))
        assertEquals("milk", word(w))
        // A tap on "call" plays from a little before it
        val t = Timing.timeAt(pieces, text.indexOf("call"))!!
        assertEquals(true, t in 2700L..3300L)
    }

    @Test
    fun engineTimingsWhenTheyMatch() {
        val segments = listOf(
            Segment(500, 1500, "I need bread."),
            Segment(2000, 3000, "And milk too!", words = listOf(Word(2000, "And"), Word(2300, "milk"), Word(2700, "too"))),
            Segment(3500, 5000, "Then call Anna."),
        )
        val pieces = Timing.layout(text, segments, 6000)
        assertEquals(false, pieces[0].estimated)
        assertEquals(2300L, Timing.timeAt(pieces, text.indexOf("milk") + 1)) // the word's own time
        assertEquals("milk", word(Timing.at(text, pieces, 2400)!!.second))
        assertEquals(500L, Timing.timeAt(pieces, 0))
        // Pieces that aren't in the transcript (it was edited): estimated instead
        val other = Timing.layout(text, listOf(Segment(0, 100, "something else")), 6000)
        assertEquals(true, other.all { it.estimated })
        // Well after the end: nothing is being said
        assertNull(Timing.at(text, pieces, 60_000))
    }

    @Test
    fun timingsSurviveTheDatabase() {
        val s = listOf(Segment(1, 2, "a b", estimated = true), Segment(3, 4, "c", words = listOf(Word(3, "c"))))
        assertEquals(s, Note.segmentsFromJson(Note.segmentsToJson(s)))
        // Segments saved by the first version
        assertEquals(listOf(Segment(0, 5, "x")), Note.segmentsFromJson("""[{"s":0,"e":5,"t":"x"}]"""))
    }
}
