// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Linux's idle policy for the app's own threads: a normal thread that wakes up on a core takes it
 * from an idle one at once, whichever app or group it's in, unlike with a nice value. Android has
 * no call for it, but its `chrt` command can set it for threads of the same app. Not on the main
 * thread: it runs a command.
 */
internal object IdlePriority {
    private const val TAG = "IdlePriority"
    private const val TIMEOUT_S = 5L

    /** SCHED_IDLE, as the kernel numbers the policies. */
    private const val SCHED_IDLE = 5

    /** The app's threads, by their ids. */
    fun allThreads(): List<Int> = File("/proc/self/task").list().orEmpty().mapNotNull { it.toIntOrNull() }

    /** Those with the idle policy now: whether [give] and [takeBack] worked. */
    fun threads(): List<Int> = allThreads().filter { tid ->
        runCatching { policy(File("/proc/self/task/$tid/stat").readText()) }.getOrNull() == SCHED_IDLE
    }

    /** The scheduling policy in [stat], a thread's stat file: its 41st field, after a name that can contain anything. */
    fun policy(stat: String): Int? = stat.substringAfterLast(')', "").trim().split(' ').getOrNull(41 - 3)?.toIntOrNull()

    fun give(threads: List<Int>) = chrt("-i", threads)

    fun takeBack(threads: List<Int>) = chrt("-o", threads)

    private fun chrt(policy: String, threads: List<Int>) {
        if (threads.isEmpty()) return
        val commands = threads.joinToString("; ") { "/system/bin/chrt $policy -p $it 0" }
        try {
            val p = ProcessBuilder("/system/bin/sh", "-c", commands).redirectErrorStream(true).redirectOutput(File("/dev/null")).start()
            if (!p.waitFor(TIMEOUT_S, TimeUnit.SECONDS)) p.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't change the threads' policy", e)
        }
    }
}
