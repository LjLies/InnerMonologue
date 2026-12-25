// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.content.Context
import android.os.StatFs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * The models the app downloads, in LiteRT-LM format from Google's litert-community repositories
 * on Hugging Face, each pinned to a revision and checked against its SHA-256. Why these:
 * docs/research.md §2.
 */
enum class Model(
    /** As shown to the user. */
    val title: String,
    val fileName: String,
    private val repo: String,
    val revision: String,
    val size: Long,
    val sha256: String,
    /**
     * Room LiteRT-LM's cache of the model takes (CPU: XNNPACK's repacked weights), with a margin.
     * Measured on x86 (docs/research.md §2): Gemma 4 E2B 788 MB, EmbeddingGemma 2 71 MB.
     */
    val cacheBytes: Long,
) {
    /** Gemma 4 E2B (Apache-2.0): titles, categories and tidy text. */
    WRITER(
        "Gemma 4 E2B", "gemma-4-E2B-it.litertlm", "litert-community/gemma-4-E2B-it-litert-lm",
        "0cf3bf1bda4b23e529296ca85ea8ba97807e027c", 2_588_147_712L,
        "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c", 950_000_000L,
    ),

    /**
     * Gemma 4 E4B (Apache-2.0), the larger choice for writing: in the time test it worked out 33
     * of 40 reminder times alone, against 21 for E2B (docs/research.md §6), at about twice the
     * time and memory. Offered for trying; E2B stays the default.
     */
    WRITER_LARGE(
        "Gemma 4 E4B", "gemma-4-E4B-it.litertlm", "litert-community/gemma-4-E4B-it-litert-lm",
        "f254b5ba6e36f7d89cc7892e268e9877bc20f0a0", 3_659_530_240L,
        "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0", 2_500_000_000L,
    ),

    /** EmbeddingGemma 2, text 270M (Apache-2.0): search by meaning. */
    SEARCH(
        "EmbeddingGemma 2", "embeddinggemma-2-text-270m.litertlm", "litert-community/embeddinggemma-2-text-270m-litert-lm",
        "9be6e8b90982095dc05c2bd162e4b954ee4dbac7", 164_626_432L,
        "2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb", 100_000_000L,
    );

    val url: String get() = "https://huggingface.co/$repo/resolve/$revision/$fileName"

    fun file(context: Context) = File(dir(context), fileName)
    fun partial(context: Context) = File(dir(context), "$fileName.part")
    fun installed(context: Context): Boolean = file(context).let { it.isFile && it.length() == size }

    fun delete(context: Context) {
        file(context).delete()
        partial(context).delete()
        deleteCache(context)
        refresh(context)
    }

    /*
     * The cache. LiteRT-LM writes it on the first load, next to nothing else, in [cacheDir]; it
     * makes later loads take a fraction of a second and, on the CPU, under half the memory (the
     * weights are read from it instead of being repacked in RAM). But it's big, and filling the
     * disk crashes the app and leaves the phone with no space at all (LjL, 2026-12-10). So:
     * - it's only made when it leaves [RESERVE_BYTES] free; otherwise the model runs without one;
     * - it counts as complete once a load has succeeded with it ([cacheOk] marker, one for each
     *   backend: the GPU keeps its own compiled programs); with no marker at all at start, what's
     *   there is a load cut short and is deleted.
     */

    private fun cacheFiles(context: Context): List<File> =
        cacheDir(context).listFiles()?.filter { it.name.startsWith(fileName) && !it.name.endsWith(".ok") } ?: emptyList()

    private fun okMarker(context: Context, gpu: Boolean) = File(cacheDir(context), "$fileName.${if (gpu) "gpu" else "cpu"}.ok")

    private fun anyMarker(context: Context) = okMarker(context, false).exists() || okMarker(context, true).exists()

    fun cacheSize(context: Context): Long = cacheFiles(context).sumOf { it.length() }

    /** When each of the cache's files was last written. */
    fun cacheWritten(context: Context): Map<String, Long> = cacheFiles(context).associate { it.name to it.lastModified() }

    fun deleteCache(context: Context) {
        cacheFiles(context).forEach { it.delete() }
        okMarker(context, false).delete()
        okMarker(context, true).delete()
        // Earlier builds' single marker
        File(cacheDir(context), "$fileName.ok").delete()
    }

    /** Whether a complete cache for [gpu]'s backend is there, before a load. */
    fun cacheReady(context: Context, gpu: Boolean = false): Boolean =
        okMarker(context, gpu).exists() && cacheFiles(context).isNotEmpty()

    /**
     * The cache setting for loading the model: its cache folder if the cache is complete, or if
     * there's room to make it; LiteRT-LM's ":nocache" if not.
     */
    fun cacheSetting(context: Context, gpu: Boolean = false): String {
        val dir = cacheDir(context)
        if (cacheReady(context, gpu)) return dir.path
        if (!anyMarker(context)) deleteCache(context) // leftovers of a load cut short
        return if (freeBytes(dir) >= cacheBytes + RESERVE_BYTES) dir.path else NO_CACHE
    }

    /** After a successful load with [setting]: the cache is complete. */
    fun cacheOk(context: Context, setting: String, gpu: Boolean = false) {
        if (setting != NO_CACHE && cacheFiles(context).isNotEmpty()) okMarker(context, gpu).createNewFile()
    }

    /** At start: deletes caches that never completed (the app was killed while writing them). */
    fun deleteIncompleteCache(context: Context) {
        val old = File(cacheDir(context), "$fileName.ok")
        if (old.exists()) old.renameTo(okMarker(context, false))
        if (!anyMarker(context)) cacheFiles(context).forEach { it.delete() }
        // Version 0.1.0-alpha1 put the cache straight in the cache folder, with no marker
        context.cacheDir.listFiles()?.filter { it.isFile && it.name.startsWith(fileName) }?.forEach { it.delete() }
    }

    /** The room the cache takes: none for a writing model on YNNPACK, which uses no cache. */
    fun cacheRoom(context: Context): Long =
        if (this in WRITERS && Bench.processor(context) == Processor.YNNPACK) 0 else cacheBytes

    /** Whether the model has a complete cache, doesn't need one, or there's room to make one when it's next loaded. */
    fun cacheFits(context: Context): Boolean =
        cacheRoom(context) == 0L || anyMarker(context) || freeBytes(cacheDir(context)) >= cacheBytes + RESERVE_BYTES

    /** Download progress and the installed state, for the screens. */
    sealed interface State {
        data object Missing : State
        data class Downloading(val bytes: Long, val total: Long) : State
        data object Verifying : State
        data class Failed(val message: String) : State
        data object Installed : State
    }

    private val _state = MutableStateFlow<State>(State.Missing)
    val state: StateFlow<State> = _state.asStateFlow()

    internal fun set(state: State) {
        _state.value = state
    }

    /** Re-reads the installed state (at start, and after a deletion). */
    fun refresh(context: Context) {
        val s = _state.value
        if (s is State.Downloading || s is State.Verifying) return
        _state.value = if (installed(context)) State.Installed
        else if (s is State.Failed) s
        else State.Missing
    }

    companion object {
        /** What must stay free on the phone, whatever the app downloads or caches. */
        const val RESERVE_BYTES = 300L * 1000 * 1000
        const val NO_CACHE = ":nocache"

        fun dir(context: Context) = File(context.filesDir, "models").apply { mkdirs() }
        fun cacheDir(context: Context) = File(context.cacheDir, "models").apply { mkdirs() }
        fun freeBytes(dir: File): Long = runCatching { StatFs(dir.path).availableBytes }.getOrDefault(0L)

        fun refreshAll(context: Context) = entries.forEach { it.refresh(context) }

        /** The models that can write notes; the person picks one ([Settings.writer]). */
        val WRITERS = listOf(WRITER, WRITER_LARGE)

        /**
         * The writing model in use: the one picked, or, if it isn't downloaded, the other one if
         * that is (so deleting one doesn't leave the app without), else the one picked.
         */
        fun writer(context: Context): Model {
            val picked = WRITERS.firstOrNull { it.name == io.github.ljlies.innerspeech.Settings(context).writer } ?: WRITER
            if (picked.installed(context)) return picked
            return WRITERS.firstOrNull { it.installed(context) } ?: picked
        }
    }
}
