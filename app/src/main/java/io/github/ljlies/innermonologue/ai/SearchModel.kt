// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.EmbeddingEngine
import com.google.ai.edge.litertlm.EmbeddingEngineConfig
import com.google.ai.edge.litertlm.EmbeddingOptions
import com.google.ai.edge.litertlm.InputData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Turns text into vectors with the search model ([Model.SEARCH], EmbeddingGemma 2), for search by
 * meaning. One engine for the whole app (indexing and searching), loaded on first use and closed
 * after a minute unused. Plain text in, no task prefixes: they didn't help in our test
 * (docs/research.md §2).
 */
object SearchModel {
    /** Stored with each vector: vectors made by another model must be made again. */
    const val ID = "embeddinggemma-2-text-270m"

    private const val TAG = "SearchModel"
    private const val IDLE_CLOSE_MS = 60_000L
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: EmbeddingEngine? = null
    private var closer: Job? = null

    /** The vector for [text] (unit length), or null if the model isn't installed or failed. */
    suspend fun embed(context: Context, text: String): FloatArray? = withContext(Dispatchers.IO) {
        if (!Model.SEARCH.installed(context)) return@withContext null
        mutex.withLock {
            try {
                val e = engine ?: run {
                    val cache = Model.SEARCH.cacheSetting(context)
                    EmbeddingEngine(
                        EmbeddingEngineConfig(modelPath = Model.SEARCH.file(context).absolutePath, backend = Backend.CPU(), cacheDir = cache),
                    ).also {
                        it.initialize()
                        Model.SEARCH.cacheOk(context, cache)
                        engine = it
                    }
                }
                closeLater()
                normalize(e.computeEmbedding(listOf(InputData.Text(text)), EmbeddingOptions(normalize = true)).embedding)
            } catch (t: Throwable) {
                Log.e(TAG, "Embedding failed", t)
                null
            }
        }
    }

    private fun closeLater() {
        closer?.cancel()
        closer = scope.launch {
            delay(IDLE_CLOSE_MS)
            mutex.withLock {
                runCatching { engine?.close() }
                engine = null
            }
        }
    }

    fun normalize(v: FloatArray): FloatArray {
        var sum = 0.0
        for (x in v) sum += x * x
        val n = sqrt(sum).toFloat()
        return if (n > 0f) FloatArray(v.size) { v[it] / n } else v
    }

    /** Cosine of two unit vectors. */
    fun similarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size) return 0f
        var s = 0f
        for (i in a.indices) s += a[i] * b[i]
        return s
    }
}
