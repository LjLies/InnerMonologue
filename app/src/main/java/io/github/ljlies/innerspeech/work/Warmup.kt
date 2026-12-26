// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.util.Log
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Bench
import io.github.ljlies.innerspeech.ai.LoadedModel
import io.github.ljlies.innerspeech.ai.Model
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.ai.Processor
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Loads the writing model and has it read its instructions while a note is still being dictated,
 * so that less of that wait (about 10 s after a break) is left when the note is done
 * (docs/plan.md G7). Speech recognition runs at the same time and comes first: until it's done
 * ([listened]) this runs at idle priority ([IdlePriority]). [report] goes into the Timings with how
 * that went.
 */
object Warmup {
    /**
     * Not at once: a recording thrown away right after starting shouldn't load anything, and the
     * speech engine gets a moment to load first.
     */
    const val START_AFTER_MS = 1000L

    /**
     * The nice value while the speech engine works. Not enough by itself: on a phone the live text
     * still stopped for up to 15 s (docs/research.md §2), so they also get the idle policy
     * ([IdlePriority]). It also marks the model's threads, for them to be found.
     */
    private const val LOW = 9

    /**
     * One thread, whose nice value the native threads that the runtime starts while loading the
     * model inherit (as Linux does): so they get a low priority without being known by name.
     */
    private val thread = Executors.newSingleThreadExecutor { Thread(it, "Warmup").apply { isDaemon = true } }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + thread)

    /**
     * Another, for switching the model's threads to the idle policy and back, also while a reading
     * keeps [thread] busy. It must not become idle itself: it may be started by [thread], so
     * it sets its own priority.
     */
    private val switcher = Executors.newSingleThreadExecutor {
        Thread({ Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT); it.run() }, "WarmupSwitcher").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    /** Whether some threads may have the idle policy; only for [switcher]'s thread. */
    private var someIdle = false

    /** Whether the speech engine is working on a recording. */
    @Volatile
    private var listening = false
    private var job: Job? = null

    /** What was done for the current recording, for its Timings entry. */
    @Volatile
    var report = NOTHING
        private set

    /** A recording starts: nothing done for it yet. */
    fun reset() {
        report = NOTHING
        listening = true
    }

    /** The recording is over and the speech engine done with it: full speed from here. */
    fun listened() {
        listening = false
        normalPriority()
        CoroutineScope(switcher).launch { fromIdle() }
    }

    /** The app's threads that have the low priority now. */
    private fun lowThreads(): List<Int> = IdlePriority.allThreads()
        .filter { tid -> runCatching { Process.getThreadPriority(tid) }.getOrNull() == LOW }

    /**
     * Gives every thread its normal priority back, also in the middle of a reading. More than one
     * look: a thread may have been started by a low one while the first was being taken.
     */
    private fun normalPriority() {
        repeat(3) {
            val low = lowThreads()
            if (low.isEmpty()) return
            for (tid in low) runCatching { Process.setThreadPriority(tid, Process.THREAD_PRIORITY_DEFAULT) }
        }
        lowThreads().let { if (it.isNotEmpty()) Log.w(TAG, "${it.size} threads still have a low priority") }
    }

    /** Starts getting ready in the background, if that's turned on and there's room. */
    @Synchronized
    fun start(context: Context) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        job = scope.launch {
            try {
                getReady(app)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Throwable: a model that can't load may fail with an Error from native code. The
                // note's own processing will try again, and tell the user if it fails too
                Log.w(TAG, "Couldn't get the model ready", e)
                report = "getting ready failed: $e"
            }
        }
    }

    /** Not needed after all: reads nothing more (what is being read now can't be interrupted). */
    @Synchronized
    fun stop() {
        job?.cancel()
    }

    private suspend fun getReady(app: Context) {
        whyNot(app)?.let { report = "didn't get ready: $it"; return }
        val system = instructions(Settings(app)) ?: return
        if (LoadedModel.loaded) {
            // Loaded with normal priority, by threads this doesn't know: reading now would hold up
            // the speech engine
            val read = LoadedModel.use(app) { it.hasRead(system) }
            report = if (read) "instructions already read" else "didn't get ready: the model was already loaded, without these instructions"
            return
        }
        val startedAt = SystemClock.elapsedRealtime()
        report = "getting ready: not done yet"
        Process.setThreadPriority(LOW)
        // The recording may have ended just before that
        if (!listening) normalPriority()
        // The threads started by loading take the idle policy from this one, as they do the priority
        withContext(switcher) { toIdle() }
        LoadedModel.use(app) {
            val idle = withContext(switcher) { toIdle() }
            if (idle == 0 && listening) {
                report = "didn't get ready: couldn't get the idle priority"
                return@use
            }
            val how = "$idle threads at idle priority"
            report = "getting ready: still reading, $how"
            it.read(system, thread)
            val s = (SystemClock.elapsedRealtime() - startedAt) / 1000.0
            report = "getting ready: instructions read, in ${"%.1f".format(java.util.Locale.ROOT, s)} s, $how"
        }
    }

    /**
     * On [switcher]'s thread: gives the model's threads the idle policy while the speech engine
     * works; how many have it. They are those with the low priority, which they took from the
     * thread that loaded the model.
     */
    private fun toIdle(): Int {
        if (!listening) return 0
        val there = IdlePriority.threads().toSet()
        val rest = lowThreads().filter { it !in there }
        someIdle = true
        if (rest.isEmpty()) return there.size
        IdlePriority.give(rest)
        return IdlePriority.threads().size
    }

    /** On [switcher]'s thread: back to normal, also in the middle of a reading. */
    private fun fromIdle() {
        if (!someIdle) return
        someIdle = false
        repeat(3) {
            val there = IdlePriority.threads()
            if (there.isEmpty()) return
            IdlePriority.takeBack(there)
        }
        val left = IdlePriority.threads()
        if (left.isEmpty()) return
        // It would stay slow: better load it again
        Log.w(TAG, "${left.size} threads of the model still have the idle policy; unloading it")
        LoadedModel.releaseThen { }
    }

    /**
     * The first instructions a new note will need: the same text as in [ProcessingService] and
     * [Understand], since what was read is found by its text. Not also those for the to-dos: a
     * reading can't be interrupted, and a note done during that one waited for it before its title
     * was written (docs/research.md §2). A note too long for one request uses others; most aren't.
     */
    internal fun instructions(settings: Settings): String? = when {
        settings.tidy -> NotePrompt.system(settings.writingStyle ?: NotePrompt.DEFAULT_STYLE, counts = settings.actions)
        settings.actions -> Understand.INSTRUCTIONS
        else -> null
    }

    private fun whyNot(app: Context): String? {
        val settings = Settings(app)
        if (!settings.readAhead) return "turned off"
        if (!settings.tidy && !settings.actions) return "notes aren't written"
        val model = Model.writer(app)
        if (!model.installed(app)) return "no model"
        if (Bench.running(app)) return "the speed test is running"
        if (LoadedModel.loaded) return null
        // Without its cache, XNNPACK and the GPU take many seconds of all the processor and twice
        // the memory to load: too much beside the speech recognition
        val on = Bench.processor(app)
        if (on != Processor.YNNPACK && !model.cacheReady(app, on == Processor.GPU)) return "no cache"
        val memory = ActivityManager.MemoryInfo().also { app.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        if (!roomFor(model.size, memory.availMem, memory.threshold, memory.lowMemory)) {
            return "${memory.availMem / 1_000_000} MB of memory free"
        }
        return null
    }

    /**
     * Whether a model of [size] fits in memory without Android having to stop other apps, such as
     * the speech engine. Loaded, it takes a little under half its file (1.1 GB for Gemma 4 E2B on
     * the phones tried); [threshold] is where Android starts stopping apps.
     */
    internal fun roomFor(size: Long, available: Long, threshold: Long, low: Boolean): Boolean =
        !low && available - threshold >= size / 2

    private const val NOTHING = "didn't get ready"
    private const val TAG = "Warmup"
}
