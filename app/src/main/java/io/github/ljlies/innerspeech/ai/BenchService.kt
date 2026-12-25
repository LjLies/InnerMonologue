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
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

/**
 * Runs [Bench]'s test in its own process (`:bench` in the manifest): the model on the CPU, then
 * on the GPU, then on the CPU with YNNPACK (only measured, [Bench.Runner]), each on the same
 * piece of a note, reporting to the screen through a [Messenger].
 * If the GPU's driver crashes, only this process dies, and the screen notices. When done, the
 * process ends itself, so nothing of the GPU stays loaded.
 */
class BenchService : Service() {
    private var started = false

    private val incoming = Messenger(Handler(Looper.getMainLooper()) { msg ->
        if (msg.what == MSG_RUN && !started) {
            started = true
            val reply = msg.replyTo
            thread(name = "bench") { runAll(reply) }
        }
        true
    })

    override fun onBind(intent: Intent?): IBinder = incoming.binder

    private fun send(to: Messenger, what: Int, data: Bundle = Bundle()) {
        runCatching { to.send(Message.obtain(null, what).apply { this.data = data }) }
    }

    private fun runAll(reply: Messenger) {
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
        // YNNPACK last: if it crashes, the two results that count are in
        for ((gpu, ynnpack) in listOf(false to false, true to false, false to true)) {
            send(reply, MSG_PHASE, Bundle().apply { putBoolean("gpu", gpu); putBoolean("ynnpack", ynnpack); putInt("pid", Process.myPid()) })
            try {
                val (run, note) = runOne(gpu, ynnpack) { send(reply, MSG_LOADED, Bundle().apply { putBoolean("gpu", gpu) }) }
                send(reply, MSG_RUN_DONE, Bundle().apply {
                    putBoolean("gpu", gpu)
                    putBoolean("ynnpack", ynnpack)
                    putLong("load", run.loadMs)
                    putLong("first", run.firstMs)
                    putLong("total", run.totalMs)
                    putInt("tokens", run.tokens)
                    putLong("again", run.againMs)
                    putString("note", note)
                })
            } catch (e: Throwable) {
                Log.w(TAG, "Test on ${if (gpu) "GPU" else if (ynnpack) "CPU with YNNPACK" else "CPU"} failed", e)
                send(reply, MSG_RUN_FAILED, Bundle().apply { putBoolean("gpu", gpu); putBoolean("ynnpack", ynnpack); putString("error", e.message ?: e.toString()) })
            }
        }
        keepMarked.interrupt()
        Bench.markRunning(this, false)
        send(reply, MSG_ALL_DONE)
        // Nothing of the GPU's state lingers: the process goes
        Handler(Looper.getMainLooper()).postDelayed({ Process.killProcess(Process.myPid()) }, 500)
    }

    private fun runOne(gpu: Boolean, ynnpack: Boolean, onLoaded: () -> Unit): Pair<Bench.Run, String> {
        val model = Model.writer(this)
        // YNNPACK keeps no cache of the weights: it stays away from XNNPACK's
        val cache = if (ynnpack) Model.NO_CACHE else model.cacheSetting(this, gpu)
        val before = model.cacheWritten(this)
        val t0 = SystemClock.elapsedRealtime()
        NoteModel.cpuEngine(ynnpack)
        val engine = Engine(
            EngineConfig(
                modelPath = model.file(this).absolutePath,
                backend = if (gpu) Backend.GPU() else Backend.CPU(),
                maxNumTokens = 4096, cacheDir = cache,
            ),
        )
        try {
            engine.initialize()
            model.cacheOk(this, cache, gpu)
            val loaded = SystemClock.elapsedRealtime()
            onLoaded()
            // Once just loaded, then again on the loaded model, as the next note finds it
            val (first, total, chunks) = answer(engine)
            val (_, again, _) = answer(engine)
            return Bench.Run(loaded - t0, first, total, chunks, again) to
                memory() + NoteModel.rewritten(before, model.cacheWritten(this)).replace(", but", "; cache")
        } finally {
            runCatching { engine.close() }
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

    /** The sample note through [engine] in a new conversation: time to the first word, total, chunks. */
    private fun answer(engine: Engine): Triple<Long, Long, Int> {
        val conversation = engine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(NotePrompt.system()),
                samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
                maxOutputToken = ANSWER_TOKENS,
            ),
        )
        var first = 0L
        var chunks = 0
        val sent = SystemClock.elapsedRealtime()
        try {
            runBlocking {
                conversation.sendMessageStream(NotePrompt.user(SAMPLE, listOf("Casa", "Lavoro", "Salute"))).collect {
                    if (chunks++ == 0) first = SystemClock.elapsedRealtime()
                }
            }
        } finally {
            runCatching { conversation.close() }
        }
        val end = SystemClock.elapsedRealtime()
        return Triple((if (first == 0L) end else first) - sent, end - sent, chunks)
    }

    companion object {
        private const val TAG = "Bench"
        const val MSG_RUN = 1
        const val MSG_PHASE = 2
        const val MSG_RUN_DONE = 3
        const val MSG_RUN_FAILED = 4
        const val MSG_ALL_DONE = 5
        const val MSG_LOADED = 6

        /** Tokens of answer: enough to time the writing. */
        private const val ANSWER_TOKENS = 64

        // LLM PROMPT: speed test: the sample voice note
        /** A rambling voice note: 308 of Gemma's tokens; about 650 with the instructions. */
        private val SAMPLE = """
            allora ehm stavo pensando alla questione del giardino, cioè il problema è che le piante di pomodoro l'anno
            scorso si sono ammalate tutte, forse era la peronospora, forse troppa acqua, non lo so, comunque quest'anno
            voglio fare le cose per bene. Allora prima cosa devo comprare un fungicida, quello a base di rame che diceva
            il signore del vivaio, come si chiama, quello vicino alla stazione, va be'. Poi l'orto lo sposto verso il muro
            dove c'è più sole, perché davanti alla siepe d'estate dopo le tre è tutto in ombra e i pomodori soffrono.
            Ah, e serve una prolunga per il tubo dell'acqua, almeno quindici metri, no anzi venti per stare tranquilli.
            Poi la signora Rossi mi diceva di piantare il basilico vicino ai pomodori che li protegge dagli insetti, non
            so se è vero ma tanto il basilico mi serve comunque. E poi la rosa, la rosa va potata prima della fine di
            febbraio, me lo dimentico sempre, quindi segnatelo. Ultima cosa, chiedere a Marco se mi presta il
            motocoltivatore per sabato prossimo, che da solo con la vanga non ce la faccio, l'anno scorso mi è venuto il
            mal di schiena per una settimana. Ecco, credo sia tutto, ah no, anche il concime, quello organico, due sacchi.
        """.trimIndent().replace("\n", " ")
    }
}
