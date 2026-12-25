// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

/**
 * Runs [Bench]'s test in its own process (`:bench` in the manifest): the model on each
 * [Processor] in turn, with the same note, through the same [NoteModel] real notes use,
 * reporting to the screen through a [Messenger].
 * If the GPU's driver crashes, only this process dies, and the screen notices. When done, the
 * process ends itself, so nothing of the GPU stays loaded.
 */
class BenchService : Service() {
    private var started = false

    private val incoming = Messenger(Handler(Looper.getMainLooper()) { msg ->
        if (msg.what == MSG_RUN && !started) {
            started = true
            val reply = msg.replyTo
            val from = msg.arg1
            thread(name = "bench") { runAll(reply, Processor.entries.drop(from)) }
        }
        true
    })

    override fun onBind(intent: Intent?): IBinder = incoming.binder

    private fun send(to: Messenger, what: Int, data: Bundle = Bundle()) {
        runCatching { to.send(Message.obtain(null, what).apply { this.data = data }) }
    }

    private fun runAll(reply: Messenger, processors: List<Processor>) {
        val keepMarked = thread(isDaemon = true, name = "bench-mark") {
            try {
                while (true) {
                    Bench.markRunning(this, true)
                    Thread.sleep(10_000)
                }
            } catch (e: InterruptedException) {
                // done
            }
        }
        for (on in processors) {
            fun about() = Bundle().apply { putString("on", on.name) }
            send(reply, MSG_PHASE, about().apply { putInt("pid", Process.myPid()) })
            try {
                val (run, note) = runOne(on) { send(reply, MSG_LOADED, about()) }
                send(reply, MSG_RUN_DONE, about().apply {
                    putLong("load", run.loadMs)
                    putLong("read", run.readMs)
                    putLong("note", run.noteMs)
                    putLong("next", run.nextMs)
                    putInt("tokens", run.tokens)
                    putLong("write", run.writeMs)
                    putString("about", note)
                })
            } catch (e: Throwable) {
                Log.w(TAG, "Test on ${on.label} failed", e)
                send(reply, MSG_RUN_FAILED, about().apply { putString("error", e.message ?: e.toString()) })
            }
        }
        keepMarked.interrupt()
        Bench.markRunning(this, false)
        send(reply, MSG_ALL_DONE)
        // Nothing of the GPU's state lingers: the process goes
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, 500)
    }

    private fun runOne(on: Processor, onLoaded: () -> Unit): Pair<Bench.Run, String> {
        val file = Model.writer(this)
        val before = file.cacheWritten(this)
        var (model, loadMs) = load(on)
        var made = ""
        if (file.cacheWritten(this) != before) {
            // This load made the cache, which happens once: what counts is the loads after it
            made = "; cache made first, in ${loadMs / 1000} s"
            model.close()
            load(on).let { (m, ms) -> model = m; loadMs = ms }
        }
        try {
            onLoaded()
            val tidy = NotePrompt.system(counts = true)
            val actions = ActionPrompt.system(ActionPrompt.TimeMethod.F)
            val writing = Writing()
            return runBlocking {
                val readMs = timed { model.read(tidy); model.read(actions) }
                suspend fun note() = timed {
                    writing.answer(model, tidy, NotePrompt.user(SAMPLE, listOf("Casa", "Lavoro", "Salute"), "Italian"), TIDY_TOKENS)
                    writing.answer(model, actions, ActionPrompt.user(SAMPLE, "Italian"), ACTIONS_TOKENS)
                }
                val first = note()
                Bench.Run(loadMs, readMs, first, note(), writing.tokens, writing.ms) to memory() + made
            }
        } finally {
            model.close()
        }
    }

    /** The model on [on], and how long it took to load. */
    private fun load(on: Processor): Pair<NoteModel, Long> {
        val t0 = SystemClock.elapsedRealtime()
        val model = NoteModel.load(this, on, quiet = true)
        if (model.processor != on) {
            model.close()
            error("${on.label} didn't start")
        }
        return model to SystemClock.elapsedRealtime() - t0
    }

    private inline fun timed(block: () -> Unit): Long {
        val t0 = SystemClock.elapsedRealtime()
        block()
        return SystemClock.elapsedRealtime() - t0
    }

    /** Counts the tokens written after each answer's first, and the time they took. */
    private class Writing {
        var tokens = 0
        var ms = 0L

        suspend fun answer(model: NoteModel, system: String, prompt: String, most: Int) {
            var n = 0
            var first = 0L
            var last = 0L
            model.generate(system, prompt, maxTokens = most) {
                last = SystemClock.elapsedRealtime()
                if (n++ == 0) first = last
            }
            if (n > 1) {
                tokens += n - 1
                ms += last - first
            }
        }
    }

    /**
     * The memory this process holds with the model loaded: its own, and that of files, which
     * Android can take back. What the GPU's driver holds outside the process isn't in it.
     */
    private fun memory(): String {
        val status = runCatching { java.io.File("/proc/self/status").readLines() }.getOrDefault(emptyList())
        fun mb(key: String) = status.firstOrNull { it.startsWith("$key:") }?.filter { it.isDigit() }?.toLongOrNull()?.let { "${it / 1000} MB" } ?: "?"
        return "memory ${mb("RssAnon")}, files ${mb("RssFile")}"
    }

    companion object {
        private const val TAG = "Bench"
        const val MSG_RUN = 1
        const val MSG_PHASE = 2
        const val MSG_RUN_DONE = 3
        const val MSG_RUN_FAILED = 4
        const val MSG_ALL_DONE = 5
        const val MSG_LOADED = 6

        /** At most this many tokens of each answer, so that every processor writes about as much. */
        private const val TIDY_TOKENS = 100
        private const val ACTIONS_TOKENS = 40

        // LLM PROMPT: speed test: the sample voice note
        /** A voice note as long as many real ones: about half a minute of speech. */
        private val SAMPLE = """
            allora ehm stavo pensando alla questione del giardino, cioè il problema è che le piante di pomodoro l'anno
            scorso si sono ammalate tutte, forse era la peronospora, forse troppa acqua, non lo so, comunque quest'anno
            voglio fare le cose per bene. Allora prima cosa devo comprare un fungicida, quello a base di rame che diceva
            il signore del vivaio. E poi la rosa, la rosa va potata prima della fine di febbraio, me lo dimentico sempre.
        """.trimIndent().replace("\n", " ")
    }
}
