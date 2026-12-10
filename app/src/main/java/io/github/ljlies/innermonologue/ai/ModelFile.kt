// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * The language model that tidies notes: Gemma 4 E2B (Apache-2.0) in LiteRT-LM format, from
 * Google's litert-community repository on Hugging Face, pinned to a revision and checked against
 * its SHA-256. Why this one: docs/research.md §2.
 */
object ModelFile {
    const val NAME = "Gemma 4 E2B"
    const val FILE = "gemma-4-E2B-it.litertlm"
    private const val REVISION = "0cf3bf1bda4b23e529296ca85ea8ba97807e027c"
    const val URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/$REVISION/$FILE"
    const val SIZE = 2_588_147_712L
    const val SHA256 = "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c"

    fun dir(context: Context) = File(context.filesDir, "models").apply { mkdirs() }
    fun file(context: Context) = File(dir(context), FILE)
    fun partial(context: Context) = File(dir(context), "$FILE.part")

    fun installed(context: Context): Boolean = file(context).let { it.isFile && it.length() == SIZE }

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
}
