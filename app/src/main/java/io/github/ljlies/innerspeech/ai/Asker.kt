// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.content.Context
import android.util.Log
import intime.InTime
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.data.Search
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.voice.Speaker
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
import java.time.LocalDateTime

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

        /**
         * [notes] are the ids of the notes the answer came from. [searching]: it cited every note
         * it was given, so it is being asked again with more ([AskPrompt.ROUNDS]).
         */
        data class Answered(
            override val question: String, val text: String, val notes: List<Long>, val searching: Boolean = false,
        ) : State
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
                // Only the last round's answer is read aloud
                if (Speaker.wanted(app, byVoice)) when (val s = _state.value) {
                    is State.Answered -> Speaker.speak(app, spoken(app, s))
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

    private fun spoken(context: Context, a: State.Answered): String {
        val byId = context.store.notes.value.associateBy { it.id }
        return AskPrompt.spoken(a.text, a.notes.mapNotNull { byId[it]?.displayTitle })
    }

    fun clear() {
        job?.cancel()
        Speaker.stop()
        _state.value = null
    }

    /**
     * Answers a question that names a time ("my appointments between tomorrow and next week") from
     * what was due and written then, which the search can't find ([RangeRequest]). False if the
     * question names none, or if the answer isn't there: the time may be about something else
     * ("what should I buy before Christmas?"), and the notes the search found are tried.
     */
    private suspend fun answerInRange(context: Context, m: NoteModel, question: String, results: Search.Results?, asked: Long): Boolean {
        val store = context.store
        val now = LocalDateTime.now()
        val range = InTime.range(question, null, now) ?: return false
        val request = RangeRequest.build(
            question, range, store.notes.value, store.activeReminders.value, results?.forAsk.orEmpty(), now,
        ) ?: return false
        _state.value = State.Answering(question, "")
        val out = Timings.about(Timings.About(request.notes.distinct(), asked)) {
            m.generate(AskPrompt.SYSTEM_IN_RANGE, request.text, Timings.Kind.ASK, logged = request.logged) { text ->
                if (!text.trimStart().uppercase().startsWith("NOT")) {
                    _state.value = State.Answering(question, AskPrompt.parse(text, request.notes.size).text)
                }
            }
        }
        val a = AskPrompt.parse(out, request.notes.size)
        if (!a.found) return false
        // A reminder and its note have a number each, and stand for the same note
        _state.value = State.Answered(question, a.text, a.cited.map { request.notes[it] }.distinct())
        return true
    }

    private suspend fun answer(context: Context, question: String, results: Search.Results?) = lock.withLock {
        LoadedModel.use(context) { m ->
            val asked = System.currentTimeMillis()
            val store = context.store
            if (answerInRange(context, m, question, results, asked)) return@use
            var ids = results?.forAsk.orEmpty()
            if (results == null || results.related.isEmpty() && ids.size < AskPrompt.ROUNDS.first()) {
                // No search by meaning: the model's words for what's asked find more by word
                val keywords = AskPrompt.keywords(Timings.about(Timings.About(question = asked)) { m.generate(AskPrompt.KEYWORDS, question, Timings.Kind.KEYWORDS) })
                ids = (ids + store.searchSome(keywords.joinToString(" "), minWords = 1)).distinct()
            }
            val byId = store.notes.value.associateBy { it.id }
            val candidates = ids.mapNotNull { byId[it] }.take(AskPrompt.MAX_NOTES)
            if (candidates.isEmpty()) {
                _state.value = State.NotFound(question)
                return@use
            }
            var answered: State.Answered? = null
            for ((round, size) in AskPrompt.ROUNDS.withIndex()) {
                val notes = candidates.take(size)
                val first = answered == null
                if (first) _state.value = State.Answering(question, "")
                val out = Timings.about(Timings.About(notes.map { it.id }, asked)) {
                    m.generate(
                        AskPrompt.SYSTEM, AskPrompt.user(question, notes, LocalDate.now()), Timings.Kind.ASK,
                        logged = AskPrompt.logged(question, notes),
                    ) { text ->
                        // Later rounds write over the earlier answer only once they're done
                        if (first && !text.trimStart().uppercase().startsWith("NOT")) {
                            _state.value = State.Answering(question, AskPrompt.parse(text, notes.size).text)
                        }
                    }
                }
                val a = AskPrompt.parse(out, notes.size)
                // A later round that finds nothing keeps the earlier answer
                if (!a.found) break
                val more = round < AskPrompt.ROUNDS.lastIndex && a.cited.size == notes.size && candidates.size > notes.size
                answered = State.Answered(question, a.text, a.cited.map { notes[it].id }, searching = more)
                _state.value = answered
                if (!more) break
            }
            _state.value = answered?.copy(searching = false) ?: State.NotFound(question)
        }
    }
}
