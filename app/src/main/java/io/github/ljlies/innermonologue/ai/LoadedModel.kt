// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The one copy of the writing model, shared by the notes' processing and the questions: loading
 * it takes seconds and reading each set of instructions more ([NoteModel]), so whoever comes
 * next within [KEEP_LOADED_MS] finds it loaded with what it has read. One user at a time.
 */
object LoadedModel {
    const val KEEP_LOADED_MS = 10 * 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()
    private var model: NoteModel? = null

    /** Which file and backend [model] was loaded with: a change in the settings loads anew. */
    private var loadedAs: String? = null
    private var unload: Job? = null

    /** Requests waiting to be sent again on the other processor ([Compare]); under [lock]. */
    private val pending = mutableListOf<Compare.Asked>()
    private var compare: Job? = null

    /** How long the model must be idle before a comparison takes it over. */
    private const val COMPARE_AFTER_MS = 5_000L

    /**
     * Runs [block] with the model, loading it first if needed ([onLoading] is told), after any
     * other user is done with it. It stays loaded [KEEP_LOADED_MS] after the last use.
     */
    suspend fun <T> use(context: Context, onLoading: () -> Unit = {}, block: suspend (NoteModel) -> T): T = lock.withLock {
        unload?.cancel()
        compare?.cancel() // waits until this user is done too
        val app = context.applicationContext
        val gpu = Bench.useGpu(app)
        val wanted = Model.writer(app).file(app).absolutePath + if (gpu) " gpu" else " cpu"
        if (model != null && loadedAs != wanted) closeModel()
        val m = model ?: run {
            onLoading()
            // Not two copies of the model at once: the speed test's ends within minutes
            while (Bench.running(app)) delay(2000)
            NoteModel.load(app, gpu).also { model = it; loadedAs = wanted }
        }
        if (Compare.enabled(app)) m.onAnswer = { asked ->
            if (pending.size >= Compare.MAX_PENDING) pending.removeAt(0)
            pending += asked
        }
        try {
            block(m)
        } finally {
            m.onAnswer = null
            if (pending.isNotEmpty()) compare = scope.launch {
                delay(COMPARE_AFTER_MS)
                compareNow(app)
            }
            unload = scope.launch {
                delay(KEEP_LOADED_MS)
                release()
            }
        }
    }

    /**
     * [Compare]'s debug mode: unloads the model, loads it on the other processor, sends it the
     * requests the first one answered and records whether the answers are the same. Holds the
     * model while it runs (a minute or more): whoever needs it next waits, then loads it again.
     */
    private suspend fun compareNow(app: Context) = lock.withLock {
        val asked = pending.toList()
        pending.clear()
        if (asked.isEmpty()) return@withLock
        closeModel()
        while (Bench.running(app)) delay(2000)
        for ((gpu, group) in asked.groupBy { it.onGpu }) {
            val startedAt = System.currentTimeMillis()
            val other = try {
                NoteModel.load(app, gpu = !gpu, quiet = true)
            } catch (e: Exception) {
                Timings.record(Timings.Kind.COMPARE, startedAt, answer = "Couldn't load the model to compare: $e")
                continue
            }
            try {
                if (other.onGpu == gpu) {
                    Timings.record(Timings.Kind.COMPARE, startedAt, gpu = other.onGpu, model = other.name, answer = "The GPU didn't start: nothing to compare with")
                    continue
                }
                for (a in group) {
                    val start = System.currentTimeMillis()
                    val answer = try {
                        other.generate(a.system, a.prompt, a.kind, a.logged)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Timings.record(Timings.Kind.COMPARE, start, gpu = other.onGpu, model = other.name, sent = a.logged, answer = "${a.kind.name}: failed on the other processor: $e")
                        continue
                    }
                    val (same, text) = Compare.report(a, answer)
                    Timings.record(Timings.Kind.COMPARE, start, chars = answer.length, gpu = other.onGpu, model = other.name, sent = a.logged, answer = text, same = same)
                }
            } finally {
                other.close()
            }
        }
    }

    /**
     * Loads the model in the background, if it's installed and not loaded, so that a question
     * about to come is answered sooner (the assistant, once the words look like one).
     */
    fun warm(context: Context) {
        val app = context.applicationContext
        if (model != null || lock.isLocked || !Model.writer(app).installed(app)) return
        scope.launch { runCatching { use(app) { } } }
    }

    /** Unloads the model now, once its current user is done with it. */
    suspend fun release() = lock.withLock {
        unload?.cancel()
        closeModel()
    }

    /** [release], then [then] (on a background thread). */
    fun releaseThen(then: () -> Unit) {
        scope.launch {
            release()
            then()
        }
    }

    private fun closeModel() {
        model?.close()
        model = null
        loadedAs = null
    }
}
