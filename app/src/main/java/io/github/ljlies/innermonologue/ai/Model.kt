// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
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
    private val revision: String,
    val size: Long,
    val sha256: String,
) {
    /** Gemma 4 E2B (Apache-2.0): titles, categories and tidy text. */
    WRITER(
        "Gemma 4 E2B", "gemma-4-E2B-it.litertlm", "litert-community/gemma-4-E2B-it-litert-lm",
        "0cf3bf1bda4b23e529296ca85ea8ba97807e027c", 2_588_147_712L,
        "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c",
    ),

    /** EmbeddingGemma 2, text 270M (Apache-2.0): search by meaning. */
    SEARCH(
        "EmbeddingGemma 2", "embeddinggemma-2-text-270m.litertlm", "litert-community/embeddinggemma-2-text-270m-litert-lm",
        "9be6e8b90982095dc05c2bd162e4b954ee4dbac7", 164_626_432L,
        "2d079ee2f6f066b1f368e8d7c819f55214eaef1d0513b312321901f30ab286fb",
    );

    val url: String get() = "https://huggingface.co/$repo/resolve/$revision/$fileName"

    fun file(context: Context) = File(dir(context), fileName)
    fun partial(context: Context) = File(dir(context), "$fileName.part")
    fun installed(context: Context): Boolean = file(context).let { it.isFile && it.length() == size }

    fun delete(context: Context) {
        file(context).delete()
        partial(context).delete()
        refresh(context)
    }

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
        fun dir(context: Context) = File(context.filesDir, "models").apply { mkdirs() }

        fun refreshAll(context: Context) = entries.forEach { it.refresh(context) }
    }
}
