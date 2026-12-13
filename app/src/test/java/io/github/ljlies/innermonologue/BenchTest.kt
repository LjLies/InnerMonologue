// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.ai.Bench
import io.github.ljlies.innermonologue.ai.Bench.Problem
import io.github.ljlies.innermonologue.ai.Bench.Run
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BenchTest {
    private val cpu = Run(loadMs = 400, firstMs = 3000, totalMs = 9000, tokens = 64, againMs = 9000)

    @Test
    fun gpuOnlyIfClearlyFasterAndHarmless() {
        assertTrue(Bench.decide(cpu, Run(2000, 800, 4000, 64, 4000), null))
        // Faster, but not by 1.3x
        assertFalse(Bench.decide(cpu, Run(2000, 2000, 7500, 64, 7500), null))
        for (p in Problem.entries) assertFalse(Bench.decide(cpu, Run(2000, 800, 4000, 64, 4000), p))
        assertFalse(Bench.decide(cpu, null, Problem.CRASHED))
        // The CPU failed, the GPU worked
        assertTrue(Bench.decide(null, Run(2000, 800, 4000, 64, 4000), null))
        // Writing twice as fast, but slow to load (LjL's phone: GPU 15 s, CPU 6 s): not chosen
        assertFalse(Bench.decide(Run(6000, 2000, 9000, 64, 8000), Run(15000, 800, 4500, 64, 3500), null))
    }

    @Test
    fun aResultWithoutTheSecondAnswerIsTestedAgain() {
        val context = RuntimeEnvironment.getApplication()
        val key = Bench.key(context)
        Settings(context).benchResult = """{"key":"$key","cpu":{"load":400,"first":3000,"total":9000,"tokens":64},"gpu":{"load":2000,"first":800,"total":4000,"tokens":64}}"""
        assertNull(Bench.saved(context))
    }

    @Test
    fun wordsPerSecond() {
        assertEquals(10.5, cpu.perSecond, 0.01) // 63 tokens in 6 s
    }

    @Test
    fun resultKeptAndFollowsTheSetting() {
        val context = RuntimeEnvironment.getApplication()
        val r = Bench.Result(Bench.key(androidx.test.core.app.ApplicationProvider.getApplicationContext()), cpu, Run(2000, 800, 4000, 64, 4000), null)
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
