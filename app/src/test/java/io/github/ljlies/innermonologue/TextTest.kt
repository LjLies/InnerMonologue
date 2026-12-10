// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.transcribe.EngineTest
import io.github.ljlies.innermonologue.ui.NoteLine
import io.github.ljlies.innermonologue.ui.formatDuration
import io.github.ljlies.innermonologue.ui.parseNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextTest {
    @Test
    fun noteMarkup() {
        val lines = parseNote("## Spesa\n\n- pane\n  - integrale\n* latte\n\n\nPoi passare in farmacia.\n\n")
        assertEquals(
            listOf(
                NoteLine.Heading("Spesa"), NoteLine.Gap,
                NoteLine.Bullet("pane", 0), NoteLine.Bullet("integrale", 1), NoteLine.Bullet("latte", 0),
                NoteLine.Gap, NoteLine.Paragraph("Poi passare in farmacia."),
            ),
            lines,
        )
    }

    @Test
    fun engineTestMatching() {
        val said = EngineTest.sentence("it")
        assertTrue(EngineTest.matches(said, "domani mattina devo comprare il pane e chiamare la nonna alle 10"))
        assertTrue(EngineTest.matches(said, "Domani mattina, devo comprare il pane, e chiamare la nonna alle dieci!"))
        assertFalse(EngineTest.matches(said, "grazie per la visione"))
        assertFalse(EngineTest.matches(said, ""))
    }

    @Test
    fun durations() {
        assertEquals("0:07", formatDuration(7_400))
        assertEquals("12:34", formatDuration((12 * 60 + 34) * 1000L))
        assertEquals("1:02:03", formatDuration((3600 + 2 * 60 + 3) * 1000L))
    }
}
