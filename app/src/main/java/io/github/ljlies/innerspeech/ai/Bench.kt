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
 * Whether the language model runs better on the CPU or the GPU, found by trying both: the same
 * piece of a note on each, in a separate process ([BenchService]) so that a GPU driver that
 * crashes or hangs takes down only that. While the GPU runs, the screen showing the test times
 * its frames: long gaps mean the GPU starves the display (Knotwork's known problem,
 * research.md §2), and then the GPU isn't chosen even if it's faster.
 */
object Bench {
    /** How much faster the GPU must be to be chosen ([Run.costMs]): being as fast isn't worth its risks. */
    const val GPU_MARGIN = 1.3

    /** A frame later than this while the GPU writes means the screen froze. */
    const val FREEZE_MS = 500L

    /**
     * The same while the GPU loads the model: a stutter once on loading is bearable, so only a
     * longer one counts (LjL, 2026-12-13; a run on his phone was failed for a freeze, perhaps then).
     */
    const val FREEZE_LOADING_MS = 1000L

    /** A backend that takes longer than this for the test is taken as hung. */
    const val TIMEOUT_MS = 4 * 60_000L

    /**
     * One backend's run: loading, then the time to the first word and the whole answer just after
     * loading (reading the instructions included), and the whole answer again on the loaded model,
     * as the next note finds it.
     */
    data class Run(val loadMs: Long, val firstMs: Long, val totalMs: Long, val tokens: Int, val againMs: Long) {
        /**
         * What a loading costs the notes, the measure the backends are compared on: loading and
         * two answers, since the model stays loaded for the next (LjL, 2026-12-13).
         */
        val costMs: Long get() = loadMs + totalMs + againMs

        /** Words (tokens) a second while writing. */
        val perSecond: Double get() = if (totalMs > firstMs && tokens > 1) (tokens - 1) * 1000.0 / (totalMs - firstMs) else 0.0
    }

    enum class Problem {
        /** The GPU backend wouldn't start or failed (the model fell back to the CPU). */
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

    data class Result(val key: String, val cpu: Run?, val gpu: Run?, val gpuProblem: Problem?, val cpuError: String? = null) {
        val gpuBetter: Boolean get() = decide(cpu, gpu, gpuProblem)
    }

    /** The GPU only if it worked, didn't freeze the screen, and was clearly faster. */
    fun decide(cpu: Run?, gpu: Run?, gpuProblem: Problem?): Boolean {
        if (gpu == null || gpuProblem != null) return false
        if (cpu == null) return true // the CPU failed and the GPU worked
        return cpu.costMs >= gpu.costMs * GPU_MARGIN
    }

    /** A result holds for this model and this LiteRT-LM: either changing calls for a new test. */
    fun key(context: Context): String = Model.writer(context).let { m ->
        (if (m == Model.WRITER) "" else m.name + ":") + m.revision.take(12) + "/" + BuildConfig.LITERTLM_VERSION
    }

    /** Whether to run the model on the GPU, as set or as the test found. */
    fun useGpu(context: Context): Boolean {
        val s = Settings(context)
        return when (s.processor) {
            Settings.PROCESSOR_GPU -> true
            Settings.PROCESSOR_CPU -> false
            else -> saved(context)?.takeIf { it.key == key(context) }?.gpuBetter ?: false
        }
    }

    fun saved(context: Context): Result? = Settings(context).benchResult?.let { runCatching { fromJson(JSONObject(it)) }.getOrNull() }

    fun save(context: Context, r: Result) {
        Settings(context).benchResult = toJson(r).toString()
    }

    private fun runJson(r: Run?) = r?.let { JSONObject().put("load", it.loadMs).put("first", it.firstMs).put("total", it.totalMs).put("tokens", it.tokens).put("again", it.againMs) }
    // A result from before the second answer was timed has no "again": it isn't comparable
    private fun runFrom(o: JSONObject?) = o?.let { Run(it.getLong("load"), it.getLong("first"), it.getLong("total"), it.getInt("tokens"), it.getLong("again")) }

    fun toJson(r: Result): JSONObject = JSONObject().put("key", r.key).put("cpu", runJson(r.cpu)).put("gpu", runJson(r.gpu))
        .put("problem", r.gpuProblem?.name).put("cpuError", r.cpuError)

    fun fromJson(o: JSONObject) = Result(
        o.getString("key"), runFrom(o.optJSONObject("cpu")), runFrom(o.optJSONObject("gpu")),
        o.optString("problem").takeIf { it.isNotEmpty() && !o.isNull("problem") }?.let { Problem.valueOf(it) },
        o.optString("cpuError").takeIf { it.isNotEmpty() && !o.isNull("cpuError") },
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
        data class Running(val gpu: Boolean) : State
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
        private var cpu: Run? = null
        private var cpuError: String? = null
        private var gpu: Run? = null

        /** The CPU with YNNPACK: measured for the Timings, with no say in what Automatic picks. */
        private var ynnpack: Run? = null
        private var ynnpackError: String? = null
        private var onYnnpack = false

        /** Each run's memory and whether it wrote its cache again, for the Timings. */
        private val notes = mutableMapOf<String, String>()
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
                Messenger(service).send(Message.obtain(null, BenchService.MSG_RUN).apply { replyTo = replies })
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                // The process died: on the GPU, its driver crashed it
                if (!finished) {
                    failed(Problem.CRASHED, "crashed")
                    finish()
                }
            }
        }

        private val timeout = Runnable {
            if (!finished) {
                failed(Problem.HUNG, "hung")
                if (pid != 0) Process.killProcess(pid)
                finish()
            }
        }

        /** The backend being tested took the test down with it. */
        private fun failed(onGpu: Problem, onCpu: String) {
            if (_state.value == State.Running(gpu = true)) problem = onGpu
            else if (onYnnpack) ynnpackError = onCpu
            else cpuError = onCpu
        }

        fun start() {
            if (_state.value is State.Running) return
            cpu = null; cpuError = null; ynnpack = null; ynnpackError = null; onYnnpack = false; notes.clear(); gpu = null; problem = null; finished = false; worstGap = 0; worstLoadingGap = 0; gpuLoaded = false
            startedAt = System.currentTimeMillis()
            _state.value = State.Running(gpu = false)
            // The app's own copy of the model goes first: not two copies at once
            LoadedModel.releaseThen {
                main.post {
                    bound = context.bindService(Intent(context, BenchService::class.java), connection, Context.BIND_AUTO_CREATE)
                    main.postDelayed(timeout, TIMEOUT_MS)
                }
            }
        }

        /** The time between two frames of the screen showing the test. */
        fun frame(gapMs: Long) {
            if (_state.value != State.Running(gpu = true) || problem != null) return
            if (gpuLoaded) worstGap = maxOf(worstGap, gapMs) else worstLoadingGap = maxOf(worstLoadingGap, gapMs)
        }

        /** The screen stopped being shown while the GPU ran. */
        fun notWatched() {
            if (_state.value == State.Running(gpu = true) && problem == null) problem = Problem.NOT_WATCHED
        }

        private fun onReply(msg: Message) {
            val data: Bundle = msg.data
            when (msg.what) {
                BenchService.MSG_PHASE -> {
                    pid = data.getInt("pid")
                    onYnnpack = data.getBoolean("ynnpack")
                    _state.value = State.Running(gpu = data.getBoolean("gpu"))
                    main.removeCallbacks(timeout)
                    main.postDelayed(timeout, TIMEOUT_MS)
                }
                BenchService.MSG_LOADED -> if (data.getBoolean("gpu")) gpuLoaded = true
                BenchService.MSG_RUN_DONE -> {
                    val run = Run(data.getLong("load"), data.getLong("first"), data.getLong("total"), data.getInt("tokens"), data.getLong("again"))
                    if (data.getBoolean("gpu")) gpu = run else if (data.getBoolean("ynnpack")) ynnpack = run else cpu = run
                    data.getString("note")?.let { notes[if (data.getBoolean("gpu")) "GPU" else if (data.getBoolean("ynnpack")) Compare.YNNPACK else "CPU"] = it }
                }
                BenchService.MSG_RUN_FAILED -> {
                    failed(Problem.FAILED, data.getString("error") ?: "?")
                }
                BenchService.MSG_ALL_DONE -> finish()
            }
        }

        private fun finish() {
            if (finished) return
            finished = true
            main.removeCallbacks(timeout)
            if (gpu != null && problem == null && (worstGap > FREEZE_MS || worstLoadingGap > FREEZE_LOADING_MS)) problem = Problem.FROZE
            if (bound) runCatching { context.unbindService(connection) }
            bound = false
            val result = Result(key(context), cpu, gpu, problem, cpuError)
            if (cpu != null || gpu != null) save(context, result)
            Timings.record(Timings.Kind.BENCH, startedAt, answer = summary(result))
            _state.value = State.Done(result)
        }

        /** The result in words, for Timings: so it needn't be copied from the screen. */
        private fun summary(r: Result): String {
            fun s(ms: Long) = String.format(java.util.Locale.ROOT, "%.1f s", ms / 1000.0)
            fun line(name: String, run: Run?, error: String?) = "$name: " + (
                run?.let {
                    "loading ${s(it.loadMs)}, answer ${s(it.totalMs)} (first word ${s(it.firstMs)}, " +
                        String.format(java.util.Locale.ROOT, "%.0f", it.perSecond) + " a second), again ${s(it.againMs)}; in all ${s(it.costMs)}" + (notes[name]?.let { n -> "; $n" } ?: "")
                } ?: (error ?: "no result")
                )
            return listOf(
                line("CPU", r.cpu, r.cpuError),
                line("GPU", r.gpu, r.gpuProblem?.name),
                line(Compare.YNNPACK, ynnpack, ynnpackError),
                "Longest wait for the screen on the GPU: ${worstLoadingGap} ms while loading, ${worstGap} ms while writing" +
                    " (limits $FREEZE_LOADING_MS and $FREEZE_MS ms)",
                "Problem: ${r.gpuProblem?.name ?: "none"}. Automatic uses the ${if (r.gpuBetter) "GPU" else "CPU"}.",
            ).joinToString("\n")
        }

        fun cancel() {
            if (finished || _state.value !is State.Running) return
            finished = true
            main.removeCallbacks(timeout)
            if (bound) runCatching { context.unbindService(connection) }
            bound = false
            if (pid != 0) Process.killProcess(pid)
            markRunning(context, false)
            _state.value = State.Idle
        }
    }
}
