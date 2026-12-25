// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.record

import java.util.Locale

/**
 * How well the speech engine and the microphone kept up during a recording, for the Timings: the
 * writing model may be getting ready at the same time ([io.github.ljlies.innerspeech.work.Warmup]).
 * Times are in ms, on one clock.
 */
class Listening(private val startedAt: Long) {
    private var firstTextAt: Long? = null
    private var lastTextAt = startedAt
    private var longestWait = 0L
    private var stoppedAt = startedAt

    /** The engine sent more text. */
    fun text(now: Long) {
        if (firstTextAt == null) firstTextAt = now
        else longestWait = maxOf(longestWait, now - lastTextAt)
        lastTextAt = now
    }

    /** The microphone was stopped. */
    fun stopped(now: Long) {
        stoppedAt = now
    }

    /** From the end of the recording until the engine was done. */
    fun finishMs(now: Long): Long = now - stoppedAt

    /**
     * In words, for the Timings. [audioMs] of sound were saved: clearly less than the time that
     * passed means some was lost. [queuedMs]: the most sound that waited for the engine to take it.
     */
    fun report(audioMs: Long, queuedMs: Long, complete: Boolean): String = buildString {
        append("${s(audioMs)} of sound in ${s(stoppedAt - startedAt)}")
        val first = firstTextAt
        if (first == null) append("; no text while recording")
        else append("; first text after ${s(first - startedAt)}, then at most ${s(longestWait)} without more")
        append("; at most ${s(queuedMs)} of sound waiting for the speech engine")
        if (!complete) append("; the speech engine didn't hear it all")
    }

    private fun s(ms: Long) = String.format(Locale.ROOT, "%.1f s", ms / 1000.0)
}
