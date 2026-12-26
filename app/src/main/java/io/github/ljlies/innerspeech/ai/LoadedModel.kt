// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.content.Context
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private const val PENDING_FILE = "compare-pending.json"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()
    @Volatile
    private var model: NoteModel? = null

    /** Whether the model is in memory now. */
    val loaded: Boolean get() = model != null

    /** Which file and backend [model] was loaded with: a change in the settings loads anew. */
    private var loadedAs: String? = null
    private var unload: Job? = null

    /** Requests waiting to be sent again on the other processors ([Compare]); under [lock]. */
    private val pending = mutableListOf<Compare.Asked>()
    private var pendingFile: File? = null

    private val _waiting = MutableStateFlow(0)
    private val _comparing = MutableStateFlow(false)

    /** How many requests wait to be compared, and whether a comparison is running (Timings screen). */
    val waiting: StateFlow<Int> = _waiting.asStateFlow()
    val comparing: StateFlow<Boolean> = _comparing.asStateFlow()

    /** Reads the requests that were waiting to be compared when the app last stopped. */
    fun init(context: Context) {
        val f = File(context.filesDir, PENDING_FILE)
        pendingFile = f
        val kept = if (f.exists()) runCatching { Compare.fromJson(f.readText()) }.getOrDefault(emptyList()) else emptyList()
        synchronized(pending) {
            pending.clear()
            pending += kept.takeLast(Compare.MAX_PENDING)
            _waiting.value = pending.size
        }
    }

    private fun savePending() {
        val f = pendingFile ?: return
        runCatching { if (pending.isEmpty()) f.delete() else f.writeText(Compare.toJson(pending)) }
    }

    /**
     * Runs [block] with the model, loading it first if needed ([onLoading] is told), after any
     * other user is done with it. It stays loaded [KEEP_LOADED_MS] after the last use.
     */
    suspend fun <T> use(context: Context, onLoading: () -> Unit = {}, block: suspend (NoteModel) -> T): T = lock.withLock {
        unload?.cancel()
        val app = context.applicationContext
        val on = Bench.processor(app)
        val wanted = Model.writer(app).file(app).absolutePath + " " + on.name
        if (model != null && loadedAs != wanted) closeModel()
        val m = model ?: run {
            onLoading()
            // Not two copies of the model at once: the speed test's ends within minutes
            while (Bench.running(app)) delay(2000)
            if (on == Processor.YNNPACK) Bench.usingYnnpack(app)
            try {
                NoteModel.load(app, on).also { model = it; loadedAs = wanted }
            } catch (e: Exception) {
                Bench.usedYnnpack(app)
                throw e
            }
        }
        if (m.processor == Processor.YNNPACK) {
            Bench.usingYnnpack(app)
            dropUnusedCache(app)
        }
        if (Compare.enabled(app)) m.onAnswer = { asked ->
            synchronized(pending) {
                if (pending.size >= Compare.MAX_PENDING) pending.removeAt(0)
                pending += asked
                _waiting.value = pending.size
                savePending()
            }
        }
        try {
            block(m)
        } finally {
            m.onAnswer = null
            if (on == Processor.YNNPACK) Bench.usedYnnpack(app)
            unload = scope.launch {
                delay(KEEP_LOADED_MS)
                comparePending(app)
                release()
            }
        }
    }

    /**
     * YNNPACK uses no cache: what an earlier version or the speed test made for the others, 0.8 GB
     * or more, would only take room. Comparing needs it, so it's kept while that's on.
     */
    private fun dropUnusedCache(app: Context) {
        if (Bench.processor(app) != Processor.YNNPACK || Compare.enabled(app) || Bench.running(app)) return
        val writer = Model.writer(app)
        if (writer.cacheSize(app) > 0) writer.deleteCache(app)
    }

    /** The comparison was turned off: the cache it needed can go now, if notes don't use it. */
    fun comparingOff(context: Context) {
        val app = context.applicationContext
        scope.launch { lock.withLock { dropUnusedCache(app) } }
    }

    /**
     * [Compare]'s debug mode, run when the model would be unloaded anyway ([KEEP_LOADED_MS] after
     * its last use), so that notes in between keep the instructions it has read: unloads the
     * model, loads it on each other [Processor] in turn, sends it the requests the first one
     * answered and records whether the answers are the same. Holds the model while it runs (minutes):
     * whoever needs it next waits. Nothing to do if no request is waiting.
     */
    suspend fun comparePending(context: Context) = lock.withLock {
        val app = context.applicationContext
        val asked = synchronized(pending) {
            pending.toList().also {
                pending.clear()
                _waiting.value = 0
                savePending()
            }
        }
        if (asked.isEmpty()) return@withLock
        _comparing.value = true
        try {
            compare(app, asked)
        } finally {
            _comparing.value = false
        }
    }

    /**
     * Runs [comparePending] now (the Timings screen's button, so that a batch of notes is
     * compared when LjL says, and the log shared): after whoever is using the model is done.
     */
    fun compareNow(context: Context) {
        val app = context.applicationContext
        scope.launch { comparePending(app) }
    }

    private suspend fun compare(app: Context, asked: List<Compare.Asked>) {
        closeModel()
        while (Bench.running(app)) delay(2000)
        for ((first, group) in asked.groupBy { it.on }) {
            for (other in Processor.entries) if (other != first) compareOn(app, group, other)
        }
    }

    /** Sends [group] again to the model on [on]. */
    private suspend fun compareOn(app: Context, group: List<Compare.Asked>, on: Processor) {
        val startedAt = System.currentTimeMillis()
        val other = try {
            NoteModel.load(app, on, quiet = true)
        } catch (e: Exception) {
            Timings.record(Timings.Kind.COMPARE, startedAt, answer = "Couldn't load the model to compare on the ${on.label}: $e")
            return
        }
        try {
            if (other.processor != on) {
                Timings.record(Timings.Kind.COMPARE, startedAt, gpu = other.onGpu, model = other.name, answer = "The ${on.label} didn't start: nothing to compare with")
                return
            }
            for (a in group) {
                val start = System.currentTimeMillis()
                val answer = try {
                    Timings.about(a.about) { other.generate(a.system, a.prompt, a.kind, a.logged) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timings.record(Timings.Kind.COMPARE, start, gpu = other.onGpu, model = other.name, sent = a.logged, answer = "${a.kind.name}: failed on the ${on.label}: $e", about = a.about)
                    continue
                }
                val (same, text) = Compare.report(a, answer, on)
                Timings.record(Timings.Kind.COMPARE, start, chars = answer.length, gpu = other.onGpu, model = other.name, sent = a.logged, answer = text, same = same, about = a.about)
            }
        } finally {
            other.close()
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
