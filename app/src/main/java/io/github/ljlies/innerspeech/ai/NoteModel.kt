// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.content.Context
import android.util.Log
import io.github.ljlies.innerspeech.R
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.ExperimentalFlags
import com.google.ai.edge.litertlm.InputData
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.ResponseCallback
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.Session
import com.google.ai.edge.litertlm.SessionConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * The language model, loaded with LiteRT-LM. Load it once for a batch of notes and [close] it
 * afterwards: it holds about 1.6 GB while loaded. Not thread-safe: one generation at a time.
 *
 * As in Anti-Vocale's LlmManager (docs/research.md §3): a fresh state per request (a shared one
 * runs out of room), greedy decoding (a note is content, not chat), a guard against repetition
 * loops, and a time limit.
 *
 * The instructions are read once: for each set of instructions (the system text itself is the
 * key, so instructions changed in the settings are new ones) a session that has read them is
 * kept, and each request continues a copy of it. Same answers, and on the test machine 0.9 s a
 * to-do request instead of 2.1 s (docs/research.md §6). If that way fails, a plain conversation.
 */
@OptIn(ExperimentalApi::class) // renderMessageIntoString, Session.clone: checked at run time, with a fallback
class NoteModel private constructor(
    private val engine: Engine,
    val onGpu: Boolean,
    val name: String,
    /** Records no PRIME or request timings: a copy that only checks answers ([Compare]). */
    private val quiet: Boolean = false,
) : AutoCloseable {

    /** Told each request and its answer, for [Compare]'s debug mode; null when it's off. */
    @Volatile
    var onAnswer: ((Compare.Asked) -> Unit)? = null


    private class Primed(val session: Session, val preface: String, val renderer: Conversation)

    /** Sessions that have read some instructions, newest last; at most [PRIMED]. */
    private val primed = LinkedHashMap<String, Primed>()
    private var sessionsWork = true

    private val sampler = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0)

    /**
     * Generates an answer; [onText] gets the text so far as it grows. Stops early, keeping what
     * came before, if the model starts repeating itself. [kind] is what the Timings screen calls it.
     */
    suspend fun generate(
        system: String,
        prompt: String,
        kind: Timings.Kind = Timings.Kind.OTHER,
        /** What the Timings log shows as sent, when the request itself is too long to keep. */
        logged: String = prompt,
        onText: (String) -> Unit = {},
    ): String = answer(system, prompt, kind, logged, onText).also { text ->
        onAnswer?.invoke(Compare.Asked(system, prompt, kind, logged, text, onGpu, Timings.currentAbout))
    }

    private suspend fun answer(system: String, prompt: String, kind: Timings.Kind, logged: String, onText: (String) -> Unit): String = withContext(Dispatchers.IO) {
        if (sessionsWork) {
            try {
                return@withContext generateReusing(system, prompt, kind, logged, onText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Reusing the instructions failed; reading them each time from now on", e)
                Timings.record(Timings.Kind.OTHER, System.currentTimeMillis(), model = name, sent = logged, answer = "Reusing the instructions failed: $e")
                sessionsWork = false
                dropPrimed()
            }
        }
        generateFresh(system, prompt, kind, logged, onText)
    }

    private fun primedFor(system: String): Pair<Primed, Boolean> {
        primed.remove(system)?.let { primed[system] = it; return it to true }
        val startedAt = System.currentTimeMillis()
        val renderer = engine.createConversation(ConversationConfig(systemInstruction = Contents.of(system), samplerConfig = sampler))
        try {
            // What comes before the request in the model's own format: the part two requests share
            val a = renderer.renderMessageIntoString(Message.user("A"), emptyMap())
            val b = renderer.renderMessageIntoString(Message.user("B"), emptyMap())
            val n = a.commonPrefixWith(b).length
            check(n > system.length / 2) { "The instructions aren't where they were expected" }
            val preface = a.substring(0, n)
            val session = engine.createSession(SessionConfig(sampler))
            try {
                session.runPrefill(listOf(InputData.Text(preface)))
            } catch (e: Exception) {
                runCatching { session.close() }
                throw e
            }
            val p = Primed(session, preface, renderer)
            primed[system] = p
            while (primed.size > PRIMED) primed.remove(primed.keys.first())?.let { close(it) }
            if (!quiet) Timings.record(Timings.Kind.PRIME, startedAt, gpu = onGpu, model = name)
            return p to false
        } catch (e: Exception) {
            runCatching { renderer.close() }
            throw e
        }
    }

    private suspend fun generateReusing(system: String, prompt: String, kind: Timings.Kind, logged: String, onText: (String) -> Unit): String {
        val (p, reused) = primedFor(system)
        val full = p.renderer.renderMessageIntoString(Message.user(prompt), emptyMap())
        check(full.startsWith(p.preface)) { "The request doesn't follow the instructions" }
        val startedAt = System.currentTimeMillis()
        var firstAt: Long? = null
        val session = p.session.clone()
        val out = StringBuilder()
        var looped: String? = null
        val chunks = Channel<Result<String?>>(Channel.UNLIMITED)
        try {
            session.generateContentStream(
                listOf(InputData.Text(full.substring(p.preface.length))),
                object : ResponseCallback {
                    override fun onNext(response: String) { chunks.trySend(Result.success(response)) }
                    override fun onDone() { chunks.trySend(Result.success(null)) }
                    override fun onError(throwable: Throwable) {
                        // The token limit ends an answer like onDone does
                        val limit = throwable.message.orEmpty().let { "Max number of tokens" in it || "CANCELLED" in it }
                        chunks.trySend(if (limit) Result.success(null) else Result.failure(throwable))
                    }
                },
            )
            withTimeout(TIMEOUT_MS) {
                while (true) {
                    val chunk = chunks.receive().getOrThrow() ?: break
                    if (firstAt == null && chunk.isNotEmpty()) firstAt = System.currentTimeMillis()
                    out.append(chunk)
                    looped = NotePrompt.cutLoop(out.toString())
                    onText(looped ?: out.toString())
                    if (looped != null || out.length > MAX_OUTPUT_CHARS) {
                        runCatching { session.cancelProcess() }
                        break
                    }
                }
            }
        } catch (e: CancellationException) {
            runCatching { session.cancelProcess() }
            throw e
        } finally {
            runCatching { session.close() }
        }
        val text = (looped ?: out.toString()).trim()
        if (!quiet) Timings.record(kind, startedAt, firstAt, text.length, reused = reused, gpu = onGpu, model = name, sent = logged, answer = text)
        return text
    }

    private suspend fun generateFresh(system: String, prompt: String, kind: Timings.Kind, logged: String, onText: (String) -> Unit): String {
        val startedAt = System.currentTimeMillis()
        var firstAt: Long? = null
        val conversation = engine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(system),
                samplerConfig = sampler,
                maxOutputToken = MAX_OUTPUT_TOKENS,
            ),
        )
        val out = StringBuilder()
        var looped: String? = null
        try {
            withTimeout(TIMEOUT_MS) {
                conversation.sendMessageStream(prompt)
                    .takeWhile { message ->
                        for (c in message.contents.contents) if (c is Content.Text) out.append(c.text)
                        if (firstAt == null && out.isNotEmpty()) firstAt = System.currentTimeMillis()
                        looped = NotePrompt.cutLoop(out.toString())
                        onText(looped ?: out.toString())
                        looped == null
                    }
                    .collect {}
            }
        } catch (e: CancellationException) {
            runCatching { conversation.cancelProcess() }
            throw e
        } finally {
            if (looped != null) runCatching { conversation.cancelProcess() }
            runCatching { conversation.close() }
        }
        val text = (looped ?: out.toString()).trim()
        if (!quiet) Timings.record(kind, startedAt, firstAt, text.length, reused = false, gpu = onGpu, model = name, sent = logged, answer = text)
        return text
    }

    private fun close(p: Primed) {
        runCatching { p.session.close() }
        runCatching { p.renderer.close() }
    }

    private fun dropPrimed() {
        primed.values.forEach(::close)
        primed.clear()
    }

    override fun close() {
        dropPrimed()
        runCatching { engine.close() }
    }

    companion object {
        private const val TAG = "NoteModel"
        private const val MAX_TOKENS = 4096
        private const val MAX_OUTPUT_TOKENS = 1024

        /** About [MAX_OUTPUT_TOKENS] tokens: sessions have no output limit of their own. */
        private const val MAX_OUTPUT_CHARS = MAX_OUTPUT_TOKENS * 4

        /**
         * Sets of instructions kept read: a note's to-do and tidy prompts and a question's, since
         * notes and questions share the model ([LoadedModel]), plus one (a long note's second part,
         * or the keywords for a question).
         */
        private const val PRIMED = 4
        private const val TIMEOUT_MS = 6 * 60_000L

        /**
         * Has the engines created from now on, in this process, run on the CPU with XNNPACK, not
         * LiteRT-LM's experimental YNNPACK ([ynnpack], for the speed test and [Compare] only): on a computer
         * YNNPACK was slower with Gemma 4 E2B and took 0.8 GB more memory (docs/research.md §2).
         */
        fun cpuEngine(ynnpack: Boolean = false) {
            ExperimentalFlags.enableYnnpack = ynnpack
        }

        /**
         * Loads the model (takes seconds; not on the main thread). On the GPU if [gpu], falling
         * back to the CPU if the GPU won't start. The Timings entry says whether the cache was
         * used, made or left out (and why), and whether the GPU failed: a load without the cache
         * takes several times as long, and LjL's shared Timings are how that shows. [quiet]: see
         * the constructor (the LOAD entry is still recorded). [ynnpack]: see [cpuEngine].
         */
        fun load(context: Context, gpu: Boolean, quiet: Boolean = false, ynnpack: Boolean = false): NoteModel {
            cpuEngine(ynnpack)
            val startedAt = System.currentTimeMillis()
            val how = mutableListOf<String>()
            val model = loadEngine(context, gpu, how, quiet, ynnpack)
            Timings.record(Timings.Kind.LOAD, startedAt, gpu = model.onGpu, model = model.name, answer = how.joinToString("\n"))
            return model
        }

        private fun loadEngine(context: Context, gpu: Boolean, how: MutableList<String>, quiet: Boolean, ynnpack: Boolean): NoteModel {
            val model = Model.writer(context)
            val path = model.file(context).absolutePath
            fun engine(backend: Backend): Engine {
                val onGpu = backend is Backend.GPU
                val ready = model.cacheReady(context, onGpu)
                val cache = if (ynnpack) Model.NO_CACHE else model.cacheSetting(context, onGpu)
                val before = model.cacheWritten(context)
                if (cache == Model.NO_CACHE && !ynnpack) tellNoCacheRoom(context, model)
                val engine = Engine(
                    EngineConfig(modelPath = path, backend = backend, maxNumTokens = MAX_TOKENS, cacheDir = cache),
                ).apply {
                    initialize()
                    model.cacheOk(context, cache, onGpu)
                }
                how += if (ynnpack) "YNNPACK, which keeps no cache" else cacheReport(model, context, cache, ready, before)
                return engine
            }
            if (gpu) {
                try {
                    return NoteModel(engine(Backend.GPU()), onGpu = true, name = model.title, quiet = quiet)
                } catch (e: Exception) {
                    Log.w(TAG, "The GPU backend didn't start; using the CPU", e)
                    how += "GPU didn't start, CPU used: ${e.message ?: e}"
                }
            }
            return NoteModel(engine(Backend.CPU()), onGpu = false, name = model.title + if (ynnpack) " (YNNPACK)" else "", quiet = quiet)
        }

        /** A load without the cache is several times slower: say why, and what would help. */
        private fun tellNoCacheRoom(context: Context, model: Model) {
            val app = context.applicationContext
            val needed = android.text.format.Formatter.formatShortFileSize(app, model.cacheBytes + Model.RESERVE_BYTES)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                android.widget.Toast.makeText(app, app.getString(R.string.toast_no_cache_room, needed), android.widget.Toast.LENGTH_LONG).show()
            }
        }

        /**
         * Which of the cache's files a load that found it complete wrote all the same: LiteRT-LM
         * does so when they don't suit it (made by another version), and the load is then slow.
         */
        fun rewritten(before: Map<String, Long>, after: Map<String, Long>): String =
            after.filter { (name, time) -> before[name] != time }.keys.sorted()
                .let { if (it.isEmpty()) "" else ", but written again: " + it.joinToString() }

        private fun mb(bytes: Long) = "${bytes / 1_000_000} MB"

        /** One line on the cache for the LOAD entry. */
        private fun cacheReport(model: Model, context: Context, setting: String, wasReady: Boolean, before: Map<String, Long>): String {
            val free = Model.freeBytes(Model.cacheDir(context))
            return when {
                setting == Model.NO_CACHE ->
                    "no cache: ${mb(free)} free, it needs ${mb(model.cacheBytes + Model.RESERVE_BYTES)}"
                wasReady -> "cache used (${mb(model.cacheSize(context))})" + rewritten(before, model.cacheWritten(context))
                else -> "cache made (${mb(model.cacheSize(context))}, ${mb(free)} left free)"
            }
        }
    }
}
