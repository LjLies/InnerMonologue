// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Where the app's own threads run, and whether only when nothing else wants to. Android has no
 * call for either, but its `taskset` and `chrt` commands can set them for threads of the same app;
 * the kernel's files under /proc tell whether they did. Not on the main thread: it runs a command.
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

    /** The scheduling policy in [stat], a thread's stat file: its 41st field, after a name that can contain anything. */
    fun policy(stat: String): Int? = stat.substringAfterLast(')', "").trim().split(' ').getOrNull(41 - 3)?.toIntOrNull()

    private fun read(tid: Int, file: String): String? = runCatching { File("/proc/self/task/$tid/$file").readText() }.getOrNull()

    /** A way to keep the model's threads out of the speech engine's way, and to undo it. */
    interface Aside {
        /** For the Timings: "9 threads" and this. */
        val where: String

        /** The app's threads that are out of the way now: whether [put] and [back] worked. */
        fun there(): List<Int>
        fun put(threads: List<Int>)
        fun back(threads: List<Int>)
    }

    /** Only on the slow cores, those of the mask [cores]. */
    class OnSlowCores(private val cores: Long) : Aside {
        override val where = "on ${java.lang.Long.bitCount(cores)} slow cores"
        override fun there() = threads().filter { tid -> read(tid, "status")?.let(::allowed) == cores }
        override fun put(threads: List<Int>) = move(threads, cores)
        override fun back(threads: List<Int>) = move(threads, all)

        private fun move(threads: List<Int>, cores: Long) {
            val hex = java.lang.Long.toHexString(cores)
            command(threads.map { "/system/bin/taskset -p $hex $it" })
        }
    }

    /**
     * On every core, with Linux's idle policy: a normal thread that wakes up on a core takes it
     * from an idle one at once, whichever app or group it's in, unlike with a nice value.
     */
    object Idle : Aside {
        private const val SCHED_IDLE = 5
        override val where = "on all cores at idle priority"
        override fun there() = threads().filter { tid -> read(tid, "stat")?.let(::policy) == SCHED_IDLE }
        override fun put(threads: List<Int>) = command(threads.map { "/system/bin/chrt -i -p $it 0" })
        override fun back(threads: List<Int>) = command(threads.map { "/system/bin/chrt -o -p $it 0" })
    }

    /** Runs [commands]. Whether they worked is for [Aside.there] to say. */
    private fun command(commands: List<String>) {
        if (commands.isEmpty()) return
        try {
            val p = ProcessBuilder("/system/bin/sh", "-c", commands.joinToString("; ")).redirectErrorStream(true).redirectOutput(File("/dev/null")).start()
            if (!p.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) p.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't change where or when the threads run", e)
        }
    }
}
