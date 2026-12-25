// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Which of the phone's cores the app's own threads may run on. Android has no call for it, but
 * its `taskset` command can set it for threads of the same app; the kernel's files under /proc
 * tell whether it did. Not on the main thread: it runs a command.
 */
internal object Cores {
    private const val TAG = "Cores"
    private const val TIMEOUT_S = 5L

    /** The slowest cores, as a mask (bit 0 is core 0); null if all are the same, or it can't be told. */
    val slow: Long? by lazy { slowest(topSpeeds()) }

    /** Every core, as a mask. */
    private val all: Long get() = mask(coreFolders().map { it.first })

    private fun coreFolders(): List<Pair<Int, File>> =
        File("/sys/devices/system/cpu").listFiles().orEmpty().mapNotNull { f ->
            Regex("cpu(\\d+)").matchEntire(f.name)?.let { it.groupValues[1].toInt() to f }
        }

    /** The top speed of each core, null for one that doesn't say. */
    private fun topSpeeds(): Map<Int, Long?> = coreFolders().associate { (n, folder) ->
        n to runCatching { File(folder, "cpufreq/cpuinfo_max_freq").readText().trim().toLong() }.getOrNull()
    }

    fun slowest(speeds: Map<Int, Long?>): Long? {
        val known = speeds.mapNotNull { (n, speed) -> speed?.let { n to it } }
        if (known.isEmpty() || known.size < speeds.size) return null
        val lowest = known.minOf { it.second }
        if (known.all { it.second == lowest }) return null
        return mask(known.filter { it.second == lowest }.map { it.first })
    }

    private fun mask(cores: List<Int>): Long = cores.fold(0L) { m, n -> m or (1L shl n) }

    /** The app's threads, by their ids. */
    fun threads(): List<Int> = File("/proc/self/task").list().orEmpty().mapNotNull { it.toIntOrNull() }

    /** The cores in [status], a thread's status file: "Cpus_allowed:	ff", in groups of 8 digits if there are many. */
    fun allowed(status: String): Long? = status.lineSequence().firstOrNull { it.startsWith("Cpus_allowed:") }
        ?.substringAfter(':')?.trim()?.replace(",", "")?.toLongOrNull(16)

    /** The app's threads that may run only on [cores]. */
    fun threadsOn(cores: Long): List<Int> = threads().filter { tid ->
        runCatching { allowed(File("/proc/self/task/$tid/status").readText()) }.getOrNull() == cores
    }

    /** Lets [threads] run only on [cores]. Whether it worked is for [threadsOn] to say. */
    fun move(threads: List<Int>, cores: Long) {
        if (threads.isEmpty()) return
        val hex = java.lang.Long.toHexString(cores)
        try {
            val command = threads.joinToString("; ") { "/system/bin/taskset -p $hex $it" }
            val p = ProcessBuilder("/system/bin/sh", "-c", command).redirectErrorStream(true).redirectOutput(File("/dev/null")).start()
            if (!p.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) p.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't choose the cores", e)
        }
    }

    /** Lets [threads] run on every core again. */
    fun free(threads: List<Int>) = move(threads, all)
}
