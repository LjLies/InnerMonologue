// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import android.util.Log
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Search
import io.github.ljlies.innermonologue.store
import io.github.ljlies.innermonologue.voice.Speaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Answers questions from the notes with the language model ([AskPrompt]). One question at a
 * time; a new one replaces the one before. The model is the one the notes' processing uses
 * ([LoadedModel]): a question waits for the note being processed, not for all of them. The
 * answer is read aloud as the "Read answers aloud" setting says ([Speaker]).
 */
object Asker {
    private const val TAG = "Asker"

    sealed interface State {
        val question: String

        /** Waiting for the model: it's busy with a note, or being loaded. */
        data class Preparing(override val question: String) : State
        data class Answering(override val question: String, val text: String) : State

        /** [notes] are the ids of the notes the answer came from. */
        data class Answered(override val question: String, val text: String, val notes: List<Long>) : State
        data class NotFound(override val question: String) : State
        data class Failed(override val question: String, val message: String) : State
    }

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()
    private var job: Job? = null

    /** [byVoice]: the question was spoken, which the "Read answers aloud" setting may ask for. */
    fun ask(context: Context, question: String, results: Search.Results?, byVoice: Boolean = false) {
        val app = context.applicationContext
        job?.cancel()
        Speaker.stop()
        _state.value = State.Preparing(question)
        job = scope.launch {
            try {
                answer(app, question, results)
                if (Speaker.wanted(app, byVoice)) when (val s = _state.value) {
                    is State.Answered -> Speaker.speak(app, s.text)
                    is State.NotFound -> Speaker.speak(app, app.getString(R.string.ask_not_found))
                    else -> Unit
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.e(TAG, "Asking failed", e)
                _state.value = State.Failed(question, e.message ?: e.toString())
            }
        }
    }

    fun clear() {
        job?.cancel()
        Speaker.stop()
        _state.value = null
    }

    private suspend fun answer(context: Context, question: String, results: Search.Results?) = lock.withLock {
        LoadedModel.use(context) { m ->
            val store = context.store
            var ids = results?.forAsk.orEmpty()
            if (results == null || results.related.isEmpty() && ids.size < AskPrompt.MAX_NOTES) {
                // No search by meaning: the model's words for what's asked find more by word
                val keywords = AskPrompt.keywords(m.generate(AskPrompt.KEYWORDS, question, Timings.Kind.KEYWORDS))
                ids = (ids + store.searchSome(keywords.joinToString(" "), minWords = 1)).distinct()
            }
            val byId = store.notes.value.associateBy { it.id }
            val notes = ids.mapNotNull { byId[it] }.take(AskPrompt.MAX_NOTES)
            if (notes.isEmpty()) {
                _state.value = State.NotFound(question)
                return@use
            }
            _state.value = State.Answering(question, "")
            val out = m.generate(AskPrompt.SYSTEM, AskPrompt.user(question, notes, LocalDate.now()), Timings.Kind.ASK) { text ->
                if (!text.trimStart().uppercase().startsWith("NOT")) {
                    _state.value = State.Answering(question, AskPrompt.parse(text, notes.size).text)
                }
            }
            val a = AskPrompt.parse(out, notes.size)
            _state.value = if (a.found) State.Answered(question, a.text, a.cited.map { notes[it].id }) else State.NotFound(question)
        }
    }
}
