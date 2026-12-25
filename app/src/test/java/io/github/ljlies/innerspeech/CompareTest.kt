// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.Compare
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
    private fun asked(answer: String, onGpu: Boolean = true) = Compare.Asked("system", "prompt", Kind.ACTIONS, "prompt", answer, onGpu)

    @Test
    fun sameAnswers() {
        assertNull(Compare.firstDifference("abc", "abc"))
        val (same, text) = Compare.report(asked("[]"), "[]")
        assertTrue(same)
        assertEquals("ACTIONS: same answer on GPU and CPU\n--- both:\n[]", text)
    }

    @Test
    fun whereAnswersPart() {
        assertEquals(2, Compare.firstDifference("abc", "abd"))
        assertEquals(3, Compare.firstDifference("abc", "abcd"))
        assertEquals(0, Compare.firstDifference("", "x"))
    }

    @Test
    fun differentAnswersShowBothAndWhere() {
        val (same, text) = Compare.report(asked("{\"todos\":[\"buy milk\"]}", onGpu = false), "{\"todos\":[]}")
        assertFalse(same)
        val lines = text.lines()
        assertEquals("ACTIONS: DIFFERENT answers, from character 10 (CPU «{\"todos\":[\"buy milk\"]}», GPU «{\"todos\":[]}»)", lines[0])
        assertEquals(listOf("--- CPU:", "{\"todos\":[\"buy milk\"]}", "--- GPU:", "{\"todos\":[]}"), lines.drop(1))
    }

    @Test
    fun theSecondCanBeTheCpuWithYnnpack() {
        assertEquals("ACTIONS: same answer on CPU and CPU with YNNPACK\n--- both:\n[]", Compare.report(asked("[]", onGpu = false), "[]", Compare.YNNPACK).second)
    }

    @Test
    fun longAnswersAreCutAroundTheDifference() {
        val a = "x".repeat(100) + "A" + "y".repeat(100)
        val b = "x".repeat(100) + "B" + "y".repeat(100)
        val first = Compare.report(asked(a), b).second.lines()[0]
        assertEquals("ACTIONS: DIFFERENT answers, from character 100 (GPU «…" + "x".repeat(20) + "A" + "y".repeat(19) + "…», CPU «…" + "x".repeat(20) + "B" + "y".repeat(19) + "…»)", first)
    }

    @Test
    fun waitingRequestsAreKeptAndReadBack() {
        val list = listOf(asked("TODO: Buy milk\n«ü»"), asked("NONE", onGpu = false).copy(kind = Kind.TIDY, logged = "short"))
        assertEquals(list, Compare.fromJson(Compare.toJson(list)))
    }
}
