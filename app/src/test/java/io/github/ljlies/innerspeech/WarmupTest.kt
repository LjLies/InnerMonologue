// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import androidx.test.core.app.ApplicationProvider
import io.github.ljlies.innerspeech.ai.ActionPrompt
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.record.Listening
import io.github.ljlies.innerspeech.work.Cores
import io.github.ljlies.innerspeech.work.Warmup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WarmupTest {
    private val settings = Settings(ApplicationProvider.getApplicationContext())
    private val actions = ActionPrompt.system(ActionPrompt.TimeMethod.F)

    @Test
    fun readsWhatAShortNoteNeedsFirst() {
        assertEquals(NotePrompt.system(counts = true), Warmup.instructions(settings))
        settings.writingStyle = "- Short."
        assertEquals(NotePrompt.system("- Short.", counts = true), Warmup.instructions(settings))
        settings.actions = false
        assertEquals(NotePrompt.system("- Short."), Warmup.instructions(settings))
        settings.actions = true
        settings.tidy = false
        assertEquals(actions, Warmup.instructions(settings))
        settings.actions = false
        assertNull(Warmup.instructions(settings))
    }

    @Test
    fun onlyWithRoomToSpare() {
        val size = 2_600_000_000L
        assertTrue(Warmup.roomFor(size, available = 2_000_000_000, threshold = 500_000_000, low = false))
        assertFalse(Warmup.roomFor(size, available = 1_700_000_000, threshold = 500_000_000, low = false))
        assertFalse(Warmup.roomFor(size, available = 2_000_000_000, threshold = 500_000_000, low = true))
    }

    @Test
    fun findsTheSlowCores() {
        val oneThreeFour = (0..3).associateWith { 1_804_800L } + (4..6).associateWith { 2_419_200L } + (7 to 2_841_600L)
        assertEquals(0x0fL, Cores.slowest(oneThreeFour))
        // The slow ones last
        assertEquals(0x0cL, Cores.slowest(mapOf(0 to 3_000L, 1 to 3_000L, 2 to 2_000L, 3 to 2_000L)))
        // All the same, or not known: nowhere to go
        assertNull(Cores.slowest((0..7).associateWith { 2_000L }))
        assertNull(Cores.slowest(oneThreeFour + (7 to null)))
        assertNull(Cores.slowest(emptyMap()))
    }

    @Test
    fun readsWhereAThreadMayRun() {
        assertEquals(0x0fL, Cores.allowed("Name:\tmodel\nCpus_allowed:\t0f\nCpus_allowed_list:\t0-3\n"))
        assertEquals(0xffL, Cores.allowed("Cpus_allowed:\t00000000,000000ff\n"))
        assertNull(Cores.allowed("Name:\tmodel\n"))
    }

    @Test
    fun readsAThreadsPolicy() {
        // The fields from the 3rd on; the name (2nd) can have spaces and brackets
        fun stat(policy: Int) = "123 (a (b) c) S " + (4..40).joinToString(" ") { "0" } + " $policy 0 0"
        assertEquals(5, Cores.policy(stat(5)))
        assertEquals(0, Cores.policy(stat(0)))
        assertNull(Cores.policy("123 (a) S 1"))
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
