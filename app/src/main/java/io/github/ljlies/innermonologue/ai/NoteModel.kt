// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * The language model, loaded with LiteRT-LM. Load it once for a batch of notes and [close] it
 * afterwards: it holds about 1.6 GB while loaded. Not thread-safe: one generation at a time.
 *
 * As in Anti-Vocale's LlmManager (docs/research.md §3): a fresh conversation per request (a
 * shared one runs out of state), greedy decoding (a note is content, not chat), a guard against
 * repetition loops, and a time limit.
 */
class NoteModel private constructor(private val engine: Engine, val onGpu: Boolean) : AutoCloseable {

    /**
     * Generates an answer; [onText] gets the text so far as it grows. Stops early, keeping what
     * came before, if the model starts repeating itself.
     */
    suspend fun generate(system: String, prompt: String, onText: (String) -> Unit = {}): String = withContext(Dispatchers.IO) {
        val conversation = engine.createConversation(
            ConversationConfig(
                systemInstruction = Contents.of(system),
                samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
                maxOutputToken = MAX_OUTPUT_TOKENS,
            ),
        )
        val out = StringBuilder()
        var looped: String? = null
        try {
            withTimeout(TIMEOUT_MS) {
                conversation.sendMessageAsync(prompt)
                    .takeWhile { message ->
                        for (c in message.contents.contents) if (c is Content.Text) out.append(c.text)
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
        (looped ?: out.toString()).trim()
    }

    override fun close() {
        runCatching { engine.close() }
    }

    companion object {
        private const val TAG = "NoteModel"
        private const val MAX_TOKENS = 4096
        private const val MAX_OUTPUT_TOKENS = 1024
        private const val TIMEOUT_MS = 6 * 60_000L

        /**
         * Loads the model (takes seconds; not on the main thread). On the GPU if [gpu], falling
         * back to the CPU if the GPU won't start.
         */
        fun load(context: Context, gpu: Boolean): NoteModel {
            val path = Model.WRITER.file(context).absolutePath
            fun engine(backend: Backend): Engine {
                val onGpu = backend is Backend.GPU
                val cache = Model.WRITER.cacheSetting(context, onGpu)
                return Engine(
                    EngineConfig(modelPath = path, backend = backend, maxNumTokens = MAX_TOKENS, cacheDir = cache),
                ).apply {
                    initialize()
                    Model.WRITER.cacheOk(context, cache, onGpu)
                }
            }
            if (gpu) {
                try {
                    return NoteModel(engine(Backend.GPU()), onGpu = true)
                } catch (e: Exception) {
                    Log.w(TAG, "The GPU backend didn't start; using the CPU", e)
                }
            }
            return NoteModel(engine(Backend.CPU()), onGpu = false)
        }
    }
}
