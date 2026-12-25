// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ai.Bench
import io.github.ljlies.innerspeech.ai.Bench.Problem
import io.github.ljlies.innerspeech.ai.Bench.Run
import io.github.ljlies.innerspeech.ai.Processor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BenchTest {
    /** A run that costs [after] for a note after a break and [next] for the one after it. */
    private fun run(after: Long, next: Long) = Run(loadMs = after / 4, readMs = after / 4, noteMs = after / 2, nextMs = next, tokens = 200, writeMs = 10_000)

    private val xnnpack = run(16_000, 8_000)
    private val ynnpack = run(12_000, 7_000)
    private val fastGpu = run(6_000, 4_000)

    @Test
    fun gpuOnlyIfClearlyFasterAndHarmless() {
        assertEquals(Processor.GPU, Bench.decide(xnnpack, ynnpack, fastGpu, null))
        for (p in Problem.entries) assertEquals(Processor.YNNPACK, Bench.decide(xnnpack, ynnpack, fastGpu, p))
        assertEquals(Processor.YNNPACK, Bench.decide(xnnpack, ynnpack, null, Problem.CRASHED))
        // 1.3x faster than XNNPACK, but not than YNNPACK
        assertEquals(Processor.YNNPACK, Bench.decide(xnnpack, ynnpack, run(10_000, 8_000), null))
        // As fast after a break, slower in a row (a phone's GPU on real notes): not chosen
        assertEquals(Processor.YNNPACK, Bench.decide(xnnpack, ynnpack, run(12_000, 12_000), null))
        // The CPU failed, the GPU worked
        assertEquals(Processor.GPU, Bench.decide(null, null, fastGpu, null))
    }

    @Test
    fun theFasterOfTheCpusEngines() {
        assertEquals(Processor.YNNPACK, Bench.decide(xnnpack, ynnpack, null, null))
        assertEquals(Processor.CPU, Bench.decide(ynnpack, xnnpack, null, null))
        assertEquals(Processor.CPU, Bench.decide(xnnpack, null, null, null))
        assertEquals(Processor.YNNPACK, Bench.decide(null, ynnpack, null, null))
        assertEquals(Processor.CPU, Bench.decide(null, null, null, Problem.FAILED))
    }

    @Test
    fun aResultWithoutTheInstructionsApartIsTestedAgain() {
        val context = RuntimeEnvironment.getApplication()
        val key = Bench.key(context)
        Settings(context).benchResult = """{"key":"$key","cpu":{"load":400,"first":3000,"total":9000,"tokens":64,"again":9000},"gpu":{"load":2000,"first":800,"total":4000,"tokens":64,"again":4000}}"""
        assertNull(Bench.saved(context))
        assertEquals(Processor.YNNPACK, Bench.processor(context))
    }

    @Test
    fun whatANoteCosts() {
        val r = Run(loadMs = 1000, readMs = 5000, noteMs = 7000, nextMs = 6000, tokens = 180, writeMs = 9000)
        assertEquals(13_000, r.afterBreakMs)
        assertEquals(19_000, r.costMs)
        assertEquals(20.0, r.perSecond, 0.01)
    }

    @Test
    fun resultKeptAndFollowsTheSetting() {
        val context = RuntimeEnvironment.getApplication()
        val r = Bench.Result(Bench.key(context), xnnpack, ynnpack, fastGpu, null)
        Bench.save(context, r)
        assertEquals(r, Bench.saved(context))
        assertEquals(Processor.GPU, Bench.processor(context))
        for ((setting, on) in listOf(Settings.PROCESSOR_CPU to Processor.CPU, Settings.PROCESSOR_YNNPACK to Processor.YNNPACK, Settings.PROCESSOR_GPU to Processor.GPU)) {
            Settings(context).processor = setting
            assertEquals(on, Bench.processor(context))
        }
        Settings(context).processor = Settings.PROCESSOR_AUTO
        // A test made with another model or runtime doesn't count
        Bench.save(context, r.copy(key = "old"))
        assertEquals(Processor.YNNPACK, Bench.processor(context))
        val failed = r.copy(cpu = null, gpuProblem = Problem.FROZE, cpuError = "crashed", ynnpackError = "x")
        Bench.save(context, failed)
        assertEquals(failed, Bench.saved(context))
        assertEquals(Processor.YNNPACK, Bench.processor(context))
    }

    @Test
    fun untestedYnnpackIsLeftAfterTwoDeathsInARow() {
        val context = RuntimeEnvironment.getApplication()
        fun die() { Bench.usingYnnpack(context); Bench.died(context) }
        Bench.died(context) // nothing was running
        die()
        assertEquals(Processor.YNNPACK, Bench.processor(context))
        Bench.usingYnnpack(context)
        Bench.usedYnnpack(context) // it worked: the count starts again
        die()
        assertEquals(Processor.YNNPACK, Bench.processor(context))
        die()
        assertEquals(Processor.CPU, Bench.processor(context))
        // The speed test's result counts more
        Bench.save(context, Bench.Result(Bench.key(context), xnnpack, ynnpack, null, null))
        assertEquals(Processor.YNNPACK, Bench.processor(context))
    }
}
