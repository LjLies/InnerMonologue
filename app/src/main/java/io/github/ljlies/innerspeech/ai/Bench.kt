// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import io.github.ljlies.innerspeech.BuildConfig
import io.github.ljlies.innerspeech.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File

/**
 * Where the language model runs best, found by trying each [Processor]: the same note on each, in
 * a separate process ([BenchService]) so that a GPU driver that crashes or hangs takes down only
 * that. While the GPU runs, the screen showing the test times
 * its frames: long gaps mean the GPU starves the display (Knotwork's known problem,
 * research.md §2), and then the GPU isn't chosen even if it's faster.
 */
object Bench {
    /** How much faster than the CPU the GPU must be to be chosen ([Run.costMs]): being as fast isn't worth its risks. */
    const val GPU_MARGIN = 1.3

    /** A frame later than this while the GPU writes means the screen froze. */
    const val FREEZE_MS = 500L

    /**
     * The same while the GPU loads the model: a stutter once on loading is bearable, so only a
     * longer one counts (LjL, 2026-12-13; a run on his phone was failed for a freeze, perhaps then).
     */
    const val FREEZE_LOADING_MS = 1000L

    /** A processor that takes longer than this for the test is taken as hung. */
    const val TIMEOUT_MS = 4 * 60_000L

    /** How long after the test's process died it is started again, for the next processor. */
    private const val RESTART_MS = 2000L

    /**
     * One processor's run, with the steps of real notes: loading the model, reading the two sets
     * of instructions (tidying, to-dos), a note (tidied and searched for to-dos), then the note
     * again as the next one finds the model, loaded and with the instructions read. [tokens]
     * written in [writeMs], after the first of each answer, over both notes.
     */
    data class Run(val loadMs: Long, val readMs: Long, val noteMs: Long, val nextMs: Long, val tokens: Int, val writeMs: Long) {
        /** A note that comes when the model isn't loaded: after a break. */
        val afterBreakMs: Long get() = loadMs + readMs + noteMs

        /**
         * What the processors are compared on: a note after a break and one right after it, since
         * the model stays loaded for the next (LjL, 2026-12-13).
         */
        val costMs: Long get() = afterBreakMs + nextMs

        /** Words (tokens) a second while writing. */
        val perSecond: Double get() = if (writeMs > 0) tokens * 1000.0 / writeMs else 0.0
    }

    enum class Problem {
        /** The GPU wouldn't start or failed. */
        FAILED,

        /** The test process died on the GPU: a crash in the driver. */
        CRASHED,

        /** It took longer than [TIMEOUT_MS]. */
        HUNG,

        /** The screen stopped drawing while it ran. */
        FROZE,

        /** The screen wasn't watched all along (the user left), so a freeze can't be ruled out. */
        NOT_WATCHED,
    }

    data class Result(
        val key: String, val cpu: Run?, val ynnpack: Run?, val gpu: Run?, val gpuProblem: Problem?,
        val cpuError: String? = null, val ynnpackError: String? = null,
    ) {
        /** What Automatic uses. */
        val best: Processor get() = decide(cpu, ynnpack, gpu, gpuProblem)

        /** The faster of the CPU's two engines, if either worked. */
        val bestCpu: Run? get() = listOfNotNull(cpu, ynnpack).minByOrNull { it.costMs }
    }

    /**
     * The faster of the CPU's engines; the GPU only if it worked, didn't freeze the screen, and
     * was clearly faster than that.
     */
    fun decide(cpu: Run?, ynnpack: Run?, gpu: Run?, gpuProblem: Problem?): Processor {
        val onCpu = if (ynnpack != null && (cpu == null || ynnpack.costMs < cpu.costMs)) Processor.YNNPACK else Processor.CPU
        if (gpu == null || gpuProblem != null) return onCpu
        val cost = (if (onCpu == Processor.YNNPACK) ynnpack else cpu)?.costMs ?: return Processor.GPU // only the GPU worked
        return if (cost >= gpu.costMs * GPU_MARGIN) Processor.GPU else onCpu
    }

    /** A result holds for this model and this LiteRT-LM: either changing calls for a new test. */
    fun key(context: Context): String = Model.writer(context).let { m ->
        (if (m == Model.WRITER) "" else m.name + ":") + m.revision.take(12) + "/" + BuildConfig.LITERTLM_VERSION
    }

    /** Where to run the model, as set or as the test found. */
    fun processor(context: Context): Processor = when (Settings(context).processor) {
        Settings.PROCESSOR_GPU -> Processor.GPU
        Settings.PROCESSOR_YNNPACK -> Processor.YNNPACK
        Settings.PROCESSOR_CPU -> Processor.CPU
        else -> saved(context)?.takeIf { it.key == key(context) }?.best ?: untested(context)
    }

    /**
     * What Automatic uses until the test has run: YNNPACK, the fastest on the phones tried, with
     * no cache to make (docs/research.md §2). It's experimental, so XNNPACK if the app died
     * [MAX_DEATHS] times in a row while using it.
     */
    private fun untested(context: Context) = if (deaths(context) >= MAX_DEATHS) Processor.CPU else Processor.YNNPACK

    private const val MAX_DEATHS = 2

    private fun deaths(context: Context): Int =
        Settings(context).ynnpackDeaths?.split(' ')?.takeIf { it.size == 2 && it[0] == key(context) }?.get(1)?.toIntOrNull() ?: 0

    private fun inUse(context: Context) = File(context.noBackupFilesDir, "ynnpack.in-use")

    /** Marks that YNNPACK is about to be used, for [died] to find if that takes the app down. */
    fun usingYnnpack(context: Context) {
        runCatching { inUse(context).writeText(key(context)) }
    }

    /** YNNPACK was used and the app is still here. */
    fun usedYnnpack(context: Context) {
        inUse(context).delete()
        if (Settings(context).ynnpackDeaths != null) Settings(context).ynnpackDeaths = null
    }

    /** At start: counts it if the app died while using YNNPACK. Android may also have killed it, so once isn't held against it. */
    fun died(context: Context) {
        val f = inUse(context)
        if (!f.exists()) return
        val n = deaths(context) + 1
        if (runCatching { f.readText() }.getOrNull() == key(context)) Settings(context).ynnpackDeaths = "${key(context)} $n"
        f.delete()
    }

    fun saved(context: Context): Result? = Settings(context).benchResult?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }

    fun save(context: Context, r: Result) {
        Settings(context).benchResult = toJson(r).toString()
    }

    private fun runJson(r: Run?) = r?.let { JSONObject().put("load", it.loadMs).put("read", it.readMs).put("note", it.noteMs).put("next", it.nextMs).put("tokens", it.tokens).put("write", it.writeMs) }
    // A result from before the instructions were timed apart has no "read": it isn't comparable
    private fun runFrom(o: JSONObject?) = o?.let { Run(it.getLong("load"), it.getLong("read"), it.getLong("note"), it.getLong("next"), it.getInt("tokens"), it.getLong("write")) }

    fun toJson(r: Result): JSONObject = JSONObject().put("key", r.key).put("cpu", runJson(r.cpu)).put("ynnpack", runJson(r.ynnpack)).put("gpu", runJson(r.gpu))
        .put("problem", r.gpuProblem?.name).put("cpuError", r.cpuError).put("ynnpackError", r.ynnpackError)

    fun fromJson(o: JSONObject) = Result(
        o.getString("key"), runFrom(o.optJSONObject("cpu")), runFrom(o.optJSONObject("ynnpack")), runFrom(o.optJSONObject("gpu")),
        o.optString("problem").takeIf { it.isNotEmpty() && !o.isNull("problem") }?.let { Problem.valueOf(it) },
        o.optString("cpuError").takeIf { it.isNotEmpty() && !o.isNull("cpuError") },
        o.optString("ynnpackError").takeIf { it.isNotEmpty() && !o.isNull("ynnpackError") },
    )

    /** Marks that a test is running, for the processing (in the app's own process) to wait. */
    private fun flag(context: Context) = File(context.noBackupFilesDir, "bench.running")

    internal fun markRunning(context: Context, running: Boolean) {
        val f = flag(context)
        if (running) f.writeText(System.currentTimeMillis().toString()) else f.delete()
    }

    /** A test is running now (its process refreshes the mark; a stale one is from a crash). */
    fun running(context: Context): Boolean {
        val f = flag(context)
        return f.exists() && System.currentTimeMillis() - f.lastModified() < 30_000
    }

    @SuppressLint("StaticFieldLeak") // it holds the application context only
    private var shared: Runner? = null

    /** The one test runner, so the test goes on if its screen is left and opened again. */
    fun runner(context: Context): Runner = shared ?: Runner(context.applicationContext).also { shared = it }

    /** What the screen shows while the test runs. */
    sealed interface State {
        data object Idle : State
        data class Running(val on: Processor) : State
        data class Done(val result: Result) : State
    }

    /**
     * Runs the test from the screen: starts the test process, follows it, notices if it dies,
     * and takes the frame timings ([frame]) while the GPU runs.
     */
    class Runner(private val context: Context) {
        private val _state = MutableStateFlow<State>(State.Idle)
        val state: StateFlow<State> = _state.asStateFlow()
        private val main = Handler(Looper.getMainLooper())
        private val runs = mutableMapOf<Processor, Run>()

        /** What went wrong on the CPU, by engine; the GPU has [problem]. */
        private val errors = mutableMapOf<Processor, String>()

        /** Each run's memory and whether it made its cache, for the Timings. */
        private val notes = mutableMapOf<Processor, String>()

        /** Which processor the test process starts from: after one that crashed it, the next. */
        private var from = Processor.CPU
        private var problem: Problem? = null
        private var pid = 0
        private var bound = false
        private var finished = false
        private var worstGap = 0L
        private var worstLoadingGap = 0L
        private var startedAt = 0L
        private var gpuLoaded = false

        private val replies = Messenger(Handler(Looper.getMainLooper()) { msg -> onReply(msg); true })

        private val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder) {
                Messenger(service).send(Message.obtain(null, BenchService.MSG_RUN, from.ordinal, 0).apply { replyTo = replies })
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                // The process died: on the GPU, its driver crashed it
                if (!finished) lost(Problem.CRASHED, "crashed")
            }
        }

        private val timeout = Runnable {
            if (!finished) {
                unbind()
                if (pid != 0) Process.killProcess(pid)
                lost(Problem.HUNG, "hung")
            }
        }

        private val bind = Runnable {
            bound = context.bindService(
                Intent(context, BenchService::class.java), connection,
                // As important as the app on screen, where real notes run: without this Android may
                // keep the test's process off the fastest cores, and the CPU looks slower than it is
                // (docs/research.md §2)
                Context.BIND_AUTO_CREATE or Context.BIND_IMPORTANT,
            )
            main.postDelayed(timeout, TIMEOUT_MS)
        }

        private fun unbind() {
            if (bound) runCatching { context.unbindService(connection) }
            bound = false
        }

        private fun failed(on: Processor, onGpu: Problem, onCpu: String) {
            if (on == Processor.GPU) problem = onGpu else errors[on] = onCpu
        }

        /** The processor being tested took the test's process down: the next ones get a new one. */
        private fun lost(onGpu: Problem, onCpu: String) {
            val on = (_state.value as? State.Running)?.on ?: return
            failed(on, onGpu, onCpu)
            val next = Processor.entries.getOrNull(on.ordinal + 1) ?: return finish()
            main.removeCallbacks(timeout)
            unbind()
            from = next
            _state.value = State.Running(next)
            // Not at once, or it could be the dying process that is bound again
            main.postDelayed(bind, RESTART_MS)
        }

        fun start() {
            if (_state.value is State.Running) return
            runs.clear(); errors.clear(); notes.clear(); problem = null; from = Processor.CPU
            finished = false; worstGap = 0; worstLoadingGap = 0; gpuLoaded = false
            startedAt = System.currentTimeMillis()
            _state.value = State.Running(from)
            // The app's own copy of the model goes first: not two copies at once
            LoadedModel.releaseThen { main.post(bind) }
        }

        /** The time between two frames of the screen showing the test. */
        fun frame(gapMs: Long) {
            if (_state.value != State.Running(Processor.GPU) || problem != null) return
            if (gpuLoaded) worstGap = maxOf(worstGap, gapMs) else worstLoadingGap = maxOf(worstLoadingGap, gapMs)
        }

        /** The screen stopped being shown while the GPU ran. */
        fun notWatched() {
            if (_state.value == State.Running(Processor.GPU) && problem == null) problem = Problem.NOT_WATCHED
        }

        private fun onReply(msg: Message) {
            if (finished) return
            val data: Bundle = msg.data
            val on = Processor.of(data.getString("on"))
            when (msg.what) {
                BenchService.MSG_PHASE -> {
                    pid = data.getInt("pid")
                    _state.value = State.Running(on ?: return)
                    main.removeCallbacks(timeout)
                    main.postDelayed(timeout, TIMEOUT_MS)
                }
                BenchService.MSG_LOADED -> if (on == Processor.GPU) gpuLoaded = true
                BenchService.MSG_RUN_DONE -> {
                    runs[on ?: return] = Run(
                        data.getLong("load"), data.getLong("read"), data.getLong("note"), data.getLong("next"),
                        data.getInt("tokens"), data.getLong("write"),
                    )
                    data.getString("about")?.let { notes[on] = it }
                }
                BenchService.MSG_RUN_FAILED -> {
                    failed(on ?: return, Problem.FAILED, data.getString("error") ?: "?")
                }
                BenchService.MSG_ALL_DONE -> finish()
            }
        }

        private fun finish() {
            if (finished) return
            finished = true
            main.removeCallbacks(timeout)
            if (runs[Processor.GPU] != null && problem == null && (worstGap > FREEZE_MS || worstLoadingGap > FREEZE_LOADING_MS)) problem = Problem.FROZE
            unbind()
            val result = Result(
                key(context), runs[Processor.CPU], runs[Processor.YNNPACK], runs[Processor.GPU], problem,
                errors[Processor.CPU], errors[Processor.YNNPACK],
            )
            if (runs.isNotEmpty()) save(context, result)
            Timings.record(Timings.Kind.BENCH, startedAt, answer = summary(result))
            _state.value = State.Done(result)
        }

        /** The result in words, for Timings: so it needn't be copied from the screen. */
        private fun summary(r: Result): String {
            fun s(ms: Long) = String.format(java.util.Locale.ROOT, "%.1f s", ms / 1000.0)
            fun line(on: Processor, run: Run?, error: String?) = "${on.label}: " + (
                run?.let {
                    "a note after a break ${s(it.afterBreakMs)} (loading ${s(it.loadMs)}, reading the instructions ${s(it.readMs)}, " +
                        "the note ${s(it.noteMs)}), the next ${s(it.nextMs)}; " + String.format(java.util.Locale.ROOT, "%.0f", it.perSecond) +
                        " a second; in all ${s(it.costMs)}" + (notes[on]?.let { n -> "; $n" } ?: "")
                } ?: (error ?: "no result")
                )
            return listOf(
                line(Processor.CPU, r.cpu, r.cpuError),
                line(Processor.YNNPACK, r.ynnpack, r.ynnpackError),
                line(Processor.GPU, r.gpu, r.gpuProblem?.name),
                "Longest wait for the screen on the GPU: ${worstLoadingGap} ms while loading, ${worstGap} ms while writing" +
                    " (limits $FREEZE_LOADING_MS and $FREEZE_MS ms)",
                "Problem: ${r.gpuProblem?.name ?: "none"}. Automatic uses the ${r.best.label}.",
            ).joinToString("\n")
        }

        fun cancel() {
            if (finished || _state.value !is State.Running) return
            finished = true
            main.removeCallbacks(timeout)
            main.removeCallbacks(bind)
            unbind()
            if (pid != 0) Process.killProcess(pid)
            markRunning(context, false)
            _state.value = State.Idle
        }
    }
}
