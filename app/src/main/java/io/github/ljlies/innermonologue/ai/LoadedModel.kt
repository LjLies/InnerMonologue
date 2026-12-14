// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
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

    /**
     * Runs [block] with the model, loading it first if needed ([onLoading] is told), after any
     * other user is done with it. It stays loaded [KEEP_LOADED_MS] after the last use.
     */
    suspend fun <T> use(context: Context, onLoading: () -> Unit = {}, block: suspend (NoteModel) -> T): T = lock.withLock {
        unload?.cancel()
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
        try {
            block(m)
        } finally {
            unload = scope.launch {
                delay(KEEP_LOADED_MS)
                release()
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
