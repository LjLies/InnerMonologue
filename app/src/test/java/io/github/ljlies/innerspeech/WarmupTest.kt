// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import androidx.test.core.app.ApplicationProvider
import io.github.ljlies.innerspeech.ai.ActionPrompt
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.record.Listening
import io.github.ljlies.innerspeech.work.Warmup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WarmupTest {
    private val settings = Settings(ApplicationProvider.getApplicationContext())
    private val actions = ActionPrompt.system(ActionPrompt.TimeMethod.F)

    @Test
    fun readsWhatAShortNoteWillNeed() {
        assertEquals(listOf(NotePrompt.system(counts = true), actions), Warmup.instructions(settings))
        settings.writingStyle = "- Short."
        assertEquals(listOf(NotePrompt.system("- Short.", counts = true), actions), Warmup.instructions(settings))
        settings.actions = false
        assertEquals(listOf(NotePrompt.system("- Short.")), Warmup.instructions(settings))
        settings.actions = true
        settings.tidy = false
        assertEquals(listOf(actions), Warmup.instructions(settings))
    }

    @Test
    fun onlyWithRoomToSpare() {
        val size = 2_600_000_000L
        assertTrue(Warmup.roomFor(size, available = 2_000_000_000, threshold = 500_000_000, low = false))
        assertFalse(Warmup.roomFor(size, available = 1_700_000_000, threshold = 500_000_000, low = false))
        assertFalse(Warmup.roomFor(size, available = 2_000_000_000, threshold = 500_000_000, low = true))
    }

    @Test
    fun saysHowTheListeningWent() {
        val l = Listening(1_000)
        l.text(3_000)
        l.text(3_500)
        l.text(7_500)
        l.stopped(11_000)
        assertEquals(1_200, l.finishMs(12_200))
        assertEquals(
            "9.9 s of sound in 10.0 s; first text after 2.0 s, then at most 4.0 s without more; at most 0.3 s of sound waiting for the speech engine",
            l.report(audioMs = 9_900, queuedMs = 300, complete = true),
        )
        assertEquals(
            "1.0 s of sound in 1.0 s; no text while recording; at most 0.0 s of sound waiting for the speech engine; the speech engine didn't hear it all",
            Listening(0).apply { stopped(1_000) }.report(1_000, 0, complete = false),
        )
    }
}
