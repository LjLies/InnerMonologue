// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.Bench
import io.github.ljlies.innermonologue.ai.Bench.Problem
import io.github.ljlies.innermonologue.ai.Bench.Run
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BenchTest {
    private val cpu = Run(loadMs = 400, firstMs = 3000, totalMs = 9000, tokens = 64)

    @Test
    fun gpuOnlyIfClearlyFasterAndHarmless() {
        assertTrue(Bench.decide(cpu, Run(2000, 800, 4000, 64), null))
        // Faster, but not by 1.3x
        assertFalse(Bench.decide(cpu, Run(2000, 2000, 7500, 64), null))
        for (p in Problem.entries) assertFalse(Bench.decide(cpu, Run(2000, 800, 4000, 64), p))
        assertFalse(Bench.decide(cpu, null, Problem.CRASHED))
        // The CPU failed, the GPU worked
        assertTrue(Bench.decide(null, Run(2000, 800, 4000, 64), null))
    }

    @Test
    fun wordsPerSecond() {
        assertEquals(10.5, cpu.perSecond, 0.01) // 63 tokens in 6 s
    }

    @Test
    fun resultKeptAndFollowsTheSetting() {
        val context = RuntimeEnvironment.getApplication()
        val r = Bench.Result(Bench.key(androidx.test.core.app.ApplicationProvider.getApplicationContext()), cpu, Run(2000, 800, 4000, 64), null)
        Bench.save(context, r)
        assertEquals(r, Bench.saved(context))
        assertTrue(Bench.useGpu(context))
        Settings(context).processor = Settings.PROCESSOR_CPU
        assertFalse(Bench.useGpu(context))
        Settings(context).processor = Settings.PROCESSOR_AUTO
        // A test made with another model or runtime doesn't count
        Bench.save(context, r.copy(key = "old"))
        assertFalse(Bench.useGpu(context))
        Bench.save(context, r.copy(gpuProblem = Problem.FROZE))
        assertFalse(Bench.useGpu(context))
    }
}
