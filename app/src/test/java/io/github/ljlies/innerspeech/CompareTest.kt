// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.Compare
import io.github.ljlies.innerspeech.ai.Processor
import io.github.ljlies.innerspeech.ai.Timings.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class) // for org.json
class CompareTest {
    private fun asked(answer: String, on: Processor = Processor.GPU) = Compare.Asked("system", "prompt", Kind.ACTIONS, "prompt", answer, on)

    @Test
    fun sameAnswers() {
        assertNull(Compare.firstDifference("abc", "abc"))
        val (same, text) = Compare.report(asked("[]"), "[]", Processor.CPU)
        assertTrue(same)
        assertEquals("ACTIONS: same answer on GPU and CPU with XNNPACK\n--- both:\n[]", text)
    }

    @Test
    fun whereAnswersPart() {
        assertEquals(2, Compare.firstDifference("abc", "abd"))
        assertEquals(3, Compare.firstDifference("abc", "abcd"))
        assertEquals(0, Compare.firstDifference("", "x"))
    }

    @Test
    fun differentAnswersShowBothAndWhere() {
        val (same, text) = Compare.report(asked("{\"todos\":[\"buy milk\"]}", on = Processor.CPU), "{\"todos\":[]}", Processor.GPU)
        assertFalse(same)
        val lines = text.lines()
        assertEquals("ACTIONS: DIFFERENT answers, from character 10 (CPU with XNNPACK «{\"todos\":[\"buy milk\"]}», GPU «{\"todos\":[]}»)", lines[0])
        assertEquals(listOf("--- CPU with XNNPACK:", "{\"todos\":[\"buy milk\"]}", "--- GPU:", "{\"todos\":[]}"), lines.drop(1))
    }

    @Test
    fun theSecondCanBeTheCpuWithYnnpack() {
        assertEquals("ACTIONS: same answer on CPU with XNNPACK and CPU with YNNPACK\n--- both:\n[]", Compare.report(asked("[]", on = Processor.CPU), "[]", Processor.YNNPACK).second)
    }

    @Test
    fun longAnswersAreCutAroundTheDifference() {
        val a = "x".repeat(100) + "A" + "y".repeat(100)
        val b = "x".repeat(100) + "B" + "y".repeat(100)
        val first = Compare.report(asked(a), b, Processor.CPU).second.lines()[0]
        assertEquals("ACTIONS: DIFFERENT answers, from character 100 (GPU «…" + "x".repeat(20) + "A" + "y".repeat(19) + "…», CPU with XNNPACK «…" + "x".repeat(20) + "B" + "y".repeat(19) + "…»)", first)
    }

    @Test
    fun waitingRequestsAreKeptAndReadBack() {
        val list = listOf(asked("TODO: Buy milk\n«ü»"), asked("NONE", on = Processor.CPU).copy(kind = Kind.TIDY, logged = "short"))
        assertEquals(list, Compare.fromJson(Compare.toJson(list)))
    }

    @Test
    fun requestsKeptByAnEarlierVersionAreRead() {
        fun kept(gpu: Boolean) = """[{"system":"s","prompt":"p","kind":"TIDY","logged":"p","answer":"a","gpu":$gpu}]"""
        assertEquals(Processor.GPU, Compare.fromJson(kept(true)).single().on)
        assertEquals(Processor.CPU, Compare.fromJson(kept(false)).single().on)
    }
}
