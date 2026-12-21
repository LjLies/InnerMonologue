// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.Timings
import io.github.ljlies.innermonologue.ai.Timings.Entry
import io.github.ljlies.innermonologue.ai.Timings.Kind
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class) // for org.json
class TimingsTest {
    private val entries = listOf(
        Entry(1, Kind.LOAD, 4000, gpu = true),
        Entry(2, Kind.ACTIONS, 2100, firstMs = 1500, chars = 30, reused = false),
        Entry(3, Kind.ACTIONS, 900, firstMs = 300, chars = 40, reused = true),
        Entry(4, Kind.ACTIONS, 700, firstMs = 200, chars = 20, reused = true),
        Entry(5, Kind.TRANSCRIBE, 12000, chars = 300),
        Entry(6, Kind.COMPARE, 3000, chars = 20, gpu = false, sent = "note", answer = "ACTIONS: same answer on GPU and CPU", same = true),
    )

    @Test
    fun keptAndReadBack() {
        assertEquals(entries, Timings.fromJson(Timings.toJson(entries)))
    }

    @Test
    fun averagesByKindAndByWhetherTheInstructionsWereRead() {
        val s = Timings.summary(entries)
        assertEquals(listOf(Kind.LOAD, Kind.ACTIONS, Kind.ACTIONS, Kind.TRANSCRIBE, Kind.COMPARE), s.map { it.kind })
        val reused = s.first { it.kind == Kind.ACTIONS && it.reused == true }
        assertEquals(2, reused.count)
        assertEquals(800L, reused.meanMs)
        assertEquals(250L, reused.meanFirstMs)
        assertEquals(null, s.first { it.kind == Kind.TRANSCRIBE }.meanFirstMs)
    }
}
