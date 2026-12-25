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
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch

/**
 * Loads the writing model and has it read its instructions while a note is still being dictated,
 * so that less of that wait (about 10 s after a break) is left when the note is done
 * (docs/plan.md G7). Speech recognition runs at the same time and comes first: this runs at a low
 * priority until it's done ([listened]), and [report] goes into the Timings with how that went.
 */
object Warmup {
    /**
     * Not at once: a recording thrown away right after starting shouldn't load anything, and the
     * speech engine gets a moment to load first.
     */
    const val START_AFTER_MS = 1000L

    /**
     * The nice value while the speech engine works: where both want a core, the engine gets nearly
     * all of it, and cores it leaves free are used in full. Not 10 or more
     * ([Process.THREAD_PRIORITY_BACKGROUND]), which can also confine threads to the slow cores.
     */
    private const val LOW = 9

    /**
     * One thread, whose nice value the native threads that the runtime starts while loading the
     * model inherit (as Linux does): so they get a low priority without being known by name.
     */
    private val thread = Executors.newSingleThreadExecutor { Thread(it, "Warmup").apply { isDaemon = true } }.asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + thread)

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
    }

    /** The app's threads that have the low priority now. */
    private fun lowThreads(): List<Int> = File("/proc/self/task").list().orEmpty().mapNotNull { it.toIntOrNull() }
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
        val all = instructions(Settings(app))
        val startedAt = SystemClock.elapsedRealtime()
        report = "getting ready: 0 of ${all.size} instructions read"
        Process.setThreadPriority(LOW)
        // The recording may have ended just before that
        if (!listening) normalPriority()
        // The most seen: none are left once the speech engine is done
        var low = 0
        for ((i, system) in all.withIndex()) {
            // One use of the model for each: a note already waiting for it goes in between
            LoadedModel.use(app) {
                low = maxOf(low, lowThreads().size)
                it.read(system, thread)
            }
            low = maxOf(low, lowThreads().size)
            val s = (SystemClock.elapsedRealtime() - startedAt) / 1000.0
            report = "getting ready: ${i + 1} of ${all.size} instructions read, in ${"%.1f".format(java.util.Locale.ROOT, s)} s, $low threads at low priority"
        }
    }

    /**
     * The instructions a new note will need, in the order it needs them: the same texts as in
     * [ProcessingService] and [Understand], since what was read is found by its text. A note too
     * long for one request uses others for the tidying; most aren't.
     */
    internal fun instructions(settings: Settings): List<String> = buildList {
        if (settings.tidy) add(NotePrompt.system(settings.writingStyle ?: NotePrompt.DEFAULT_STYLE, counts = settings.actions))
        if (settings.actions) add(Understand.INSTRUCTIONS)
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
