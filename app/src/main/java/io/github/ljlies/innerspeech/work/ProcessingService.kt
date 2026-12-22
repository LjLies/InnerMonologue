// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.ljlies.innerspeech.App
import io.github.ljlies.innerspeech.MainActivity
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.LoadedModel
import io.github.ljlies.innerspeech.ai.Bench
import io.github.ljlies.innerspeech.ai.Model
import io.github.ljlies.innerspeech.ai.SearchModel
import io.github.ljlies.innerspeech.data.Search
import io.github.ljlies.innerspeech.ai.NoteModel
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.data.Doable
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.NoteStore
import io.github.ljlies.innerspeech.data.Kind
import io.github.ljlies.innerspeech.data.Language
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.remind.Reminders
import io.github.ljlies.innerspeech.record.RecordingService
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.transcribe.Engines
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What the processing is doing, for the screens. [title] and [body]: the note so far, while it's
 * being transcribed or written, shown in its place as it grows; empty until there's some.
 */
data class Work(
    val noteId: Long, val step: Step, val title: String = "", val body: String = "",
) {
    enum class Step { TRANSCRIBING, LOADING_MODEL, UNDERSTANDING, TIDYING }
}

/** A swipe finishes the card in the store. Cancel just the child doing inference, not the queue. */
internal suspend fun whilePending(
    store: NoteStore, id: Long, pending: (Note) -> Boolean = { !it.understood }, generate: suspend () -> Boolean,
): Boolean = coroutineScope {
    var command = false
    val request = launch {
        if (store.get(id)?.let(pending) == true) command = generate()
    }
    val watcher = launch {
        store.notes.first { notes -> notes.none { it.id == id && pending(it) } }
        request.cancel()
    }
    request.join()
    watcher.cancel()
    command
}

/**
 * Takes notes the rest of the way: transcribes recordings whose live transcription fell short,
 * then has the language model write the title, category and tidy text. Runs while there's
 * something to do, newest note first, then waits 10 minutes with the model loaded
 * for the next one, and stops (unloading it).
 */
class ProcessingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null

    @Volatile
    private var again = false

    /** Told when there's a new note while the model waits, loaded. */
    private val wake = Channel<Unit>(Channel.CONFLATED)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, App.NOTIFY_WORK, notification(), type)
        again = true
        wake.trySend(Unit)
        running = this
        if (job?.isActive != true) job = scope.launch {
            try {
                while (true) {
                    again = false
                    runQueue()
                    index()
                    if (again) continue
                    // Kept loaded for a while, with the instructions it has read, so the next note
                    // doesn't load it and read them again (docs/research.md §6)
                    _work.value = null
                    notify(R.string.notify_ready)
                    // The wake-up that started this run is still queued: without this the wait
                    // ended at once and the model was unloaded after every note
                    wake.tryReceive()
                    if (again) continue
                    // The model itself is kept by LoadedModel; this keeps the app running as long
                    val woken = withTimeoutOrNull(LoadedModel.KEEP_LOADED_MS) { wake.receive() }
                    if (woken == null) {
                        // The CPU/GPU comparison (a debug mode) runs now that the model would be
                        // unloaded anyway, while this service keeps the app running
                        LoadedModel.comparePending(this@ProcessingService)
                        if (!again) break
                    } else if (!again) break
                    notify(R.string.notify_working)
                }
            } finally {
                _work.value = null
                // Not shown again by screenChanged() once it's gone
                running = null
                ServiceCompat.stopForeground(this@ProcessingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun runQueue() {
        val store = store
        // Notes that can't move on now (no engine, an error): left for the next run
        val skipped = mutableSetOf<Long>()
        while (true) {
            val notes = store.notes.value
            fun next(stage: Stage) = notes.firstOrNull { it.stage == stage && it.id !in skipped }
            val note = next(Stage.TRANSCRIBING) ?: next(Stage.TIDYING) ?: return
            // Not while it's still being recorded
            if (RecordingService.state.value.noteId == note.id) {
                skipped += note.id
                continue
            }
            val moved = Timings.about(Timings.About(listOf(note.id))) {
                when (note.stage) {
                    Stage.TRANSCRIBING -> transcribe(store, note)
                    else -> tidy(store, note)
                }
            }
            if (!moved) skipped += note.id
        }
    }

    /** Makes the search model's vectors of notes that have none, or whose text changed. */
    private suspend fun index() {
        if (!indexing(this)) return
        val store = store
        for (note in store.needingVectors(Search::key)) {
            if (again) return // new notes to process first
            val startedAt = System.currentTimeMillis()
            val vector = SearchModel.embed(this, note.searchText) ?: return
            Timings.record(Timings.Kind.INDEX, startedAt, chars = note.searchText.length, about = Timings.About(listOf(note.id)))
            store.setVector(note.id, Search.key(note), vector)
        }
    }

    private suspend fun transcribe(store: NoteStore, note: Note): Boolean {
        val settings = Settings(this)
        val engine = Engines.find(this, settings.engine)
        val file = store.audioFile(note)
        if (engine == null || file == null || !file.exists()) {
            store.update(note.id) { it.copy(problem = if (engine == null) RecordingService.NO_ENGINE else getString(R.string.problem_no_audio)) }
            return false
        }
        _work.value = Work(note.id, Work.Step.TRANSCRIBING)
        return try {
            val startedAt = System.currentTimeMillis()
            val result = Engines.open(this, engine).transcribeFile(file, settings.noteLanguage.ifBlank { null }) { text ->
                _work.value = Work(note.id, Work.Step.TRANSCRIBING, body = text)
            }
            Timings.record(Timings.Kind.TRANSCRIBE, startedAt, chars = result.text.length)
            store.update(note.id) {
                it.copy(
                    transcript = result.text.ifBlank { it.transcript },
                    segments = result.segments,
                    stage = Stage.TIDYING,
                    problem = null,
                )
            }
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Transcription failed", e)
            store.update(note.id) { it.copy(problem = e.message ?: e.toString()) }
            false
        }
    }

    private suspend fun extract(store: NoteStore, model: NoteModel, note: Note, expand: Boolean = false, initial: Doable? = null): Boolean {
        _work.value = Work(note.id, Work.Step.UNDERSTANDING)
        val command = whilePending(store, note.id, pending = {
            if (initial != null) it.stage == Stage.DONE && it.expectedItems == 1 && it.understood
            else !it.understood && it.stage == note.stage
        }) {
            try {
                Understand.run(this, store, model, note, expand, initial)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Looking for to-dos failed", e)
                false
            }
        }
        // The item shown at once may have been reworded: so is its notification, if it's showing
        if (initial != null) Reminders.refresh(this, note.id)
        // A failed request (including a generation timeout) mustn't hold up the queue.
        if (initial == null && store.get(note.id)?.understood == false) store.update(note.id) {
            if (it.stage == note.stage) it.copy(understood = true) else it
        }
        // One look again is all: the answer is the same each time, so the button goes whatever
        // it found (LjL, 20 December: it came back after each try, four times in a row)
        if (expand) store.update(note.id) { it.copy(expectedReminders = -1, expectedTodos = -1) }
        return command
    }

    private suspend fun tidy(store: NoteStore, note: Note): Boolean {
        val settings = Settings(this)
        val understand = settings.actions && !note.understood
        val write = settings.tidy && !note.tidied
        if (note.transcript.isBlank() || !(understand || write) || !Model.writer(this).installed(this)) {
            store.update(note.id) {
                it.copy(stage = Stage.DONE, problem = null, understood = it.understood || it.expectedItems > 0)
            }
            return true
        }
        return try {
            val parts = NotePrompt.chunks(note.transcript)
            val language = Understand.languageOf(this, store, note)
            val counting = understand && write && parts.size == 1
            val actionsFirst = understand && !counting
            _work.value = Work(note.id, if (actionsFirst) Work.Step.UNDERSTANDING else Work.Step.LOADING_MODEL)
            LoadedModel.use(this) { model ->
                if (actionsFirst) {
                    val command = extract(store, model, note, expand = note.expectedItems > 0)
                    if (command || !write) {
                        store.update(note.id) { it.copy(stage = Stage.DONE, problem = null) }
                        return@use true
                    }
                }
                _work.value = Work(note.id, Work.Step.TIDYING)
                val categories = NoteStore.categoriesOf(store.notes.value.filter { it.id != note.id })
                val style = settings.writingStyle ?: NotePrompt.DEFAULT_STYLE
                // Publish completed count lines once. A swipe or pin change during the rest
                // of tidying must survive the final answer.
                var published = note.expectedReminders >= 0 && note.expectedTodos >= 0
                // Starter topics are labels in the app's language, whatever the note's (one set of
                // categories for someone who speaks two languages)
                val starterLanguage = resources.configuration.locales[0].getDisplayLanguage(Locale.ENGLISH)
                val request = NotePrompt.user(parts.first(), categories, language, starterLanguage)
                val first = NotePrompt.parse(
                    model.generate(NotePrompt.system(style, counts = counting), request, Timings.Kind.TIDY) { text ->
                        val d = NotePrompt.draft(text)
                        if (counting && !published && d.reminders != null && d.todos != null) {
                            store.update(note.id) { if (it.understood) it else it.counted(d.reminders, d.todos) }
                            published = true
                        }
                        _work.value = Work(note.id, Work.Step.TIDYING, d.title, d.body)
                    },
                    categories,
                )
                val body = StringBuilder(first.body)
                for (part in parts.drop(1)) {
                    val text = model.generate(NotePrompt.systemContinuation(style), NotePrompt.userContinuation(part, language), Timings.Kind.TIDY_PART) { text ->
                        _work.value = Work(
                            note.id, Work.Step.TIDYING, first.title, body.toString() + "\n\n" + NotePrompt.cleanBody(text, part = true),
                        )
                    }
                    body.append("\n\n").append(NotePrompt.cleanBody(text, part = true))
                }
                if (body.isBlank()) throw IllegalStateException(getString(R.string.problem_empty_answer))
                val written = store.update(note.id) {
                    val counted = if (counting && !published && !it.understood) it.counted(first.reminders, first.todos) else it
                    counted.copy(
                        title = first.title, body = body.toString().trim(),
                        category = first.category.ifBlank { it.category }, tags = first.tags,
                        stage = if (counting) it.stage else Stage.DONE, tidied = true, problem = null,
                    )
                }
                if (counting && written != null) {
                    val initial = if (written.understood) null else Understand.immediate(this, store, written, language)
                    if (initial != null || written.expectedItems == 0) {
                        val ready = store.update(note.id) { it.copy(stage = Stage.DONE) }
                        if (ready != null && (initial != null || !ready.understood)) {
                            extract(store, model, ready, initial = initial)
                        }
                    } else {
                        if (!written.understood) extract(store, model, written)
                        store.update(note.id) { it.copy(stage = Stage.DONE, problem = null) }
                    }
                }
                true
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            // Throwable: a model that can't load may fail with an Error from native code
            Log.e(TAG, "Tidying failed", e)
            store.update(note.id) {
                it.copy(stage = Stage.DONE, understood = it.understood || (it.tidied && it.expectedItems > 0),
                    problem = getString(R.string.problem_tidy_failed, e.message ?: e.toString()))
            }
            true
        }
    }

    /** What the notification says now: [R.string.notify_working] or [R.string.notify_ready]. */
    @Volatile
    private var showing = R.string.notify_working

    private fun notify(text: Int) {
        getSystemService(android.app.NotificationManager::class.java)?.notify(App.NOTIFY_WORK, notification(text))
    }

    /**
     * While notes are being written and the app isn't on screen (the assistant, the tile, the
     * screen off), the notification goes on a low channel with a pen, so the status bar shows
     * that something is still being written; otherwise it stays minimal, with no icon there.
     */
    private fun notification(text: Int = R.string.notify_working): Notification {
        showing = text
        val away = text == R.string.notify_working && !MainActivity.shown
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, if (away) App.CHANNEL_WORK_AWAY else App.CHANNEL_WORK)
            .setSmallIcon(R.drawable.ic_notification_writing)
            .setContentTitle(getString(text))
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    override fun onDestroy() {
        running = null
        scope.cancel()
        _work.value = null
        super.onDestroy()
    }

    companion object {
        private var running: ProcessingService? = null

        private const val TAG = "Processing"
        private val _work = MutableStateFlow<Work?>(null)
        val work: StateFlow<Work?> = _work.asStateFlow()

        /** The app came on screen or left it: the notification's channel follows (see notification()). */
        fun screenChanged() {
            running?.let { it.notify(it.showing) }
        }

        /** Whether notes are indexed for search by meaning. */
        private fun indexing(context: Context) = Settings(context).smartSearch && Model.SEARCH.installed(context)

        /** Queues every finished note the model hasn't tidied (e.g. once the model is installed). */
        fun tidyAll(context: Context) {
            val store = context.store
            for (n in store.notes.value) {
                if (n.stage == Stage.DONE && !n.tidied && n.transcript.isNotBlank() && n.kind == Kind.NOTE) {
                    store.update(n.id) { it.copy(stage = Stage.TIDYING, problem = null) }
                }
            }
            start(context)
        }

        /**
         * Queues one note again: transcription from the recording if [transcribe] (and then
         * everything after it), else the tidy text.
         */
        fun redo(context: Context, noteId: Long, transcribe: Boolean) {
            if (transcribe) context.store.clearActions(noteId)
            context.store.update(noteId) {
                it.copy(
                    stage = if (transcribe) Stage.TRANSCRIBING else Stage.TIDYING, problem = null, tidied = false,
                    understood = it.understood && !transcribe,
                )
            }
            start(context)
        }

        /** Keep the existing items until a more detailed answer is ready. */
        fun expand(context: Context, noteId: Long) {
            context.store.update(noteId) {
                if (it.stage != Stage.DONE || it.expectedItems <= 0) it
                else it.copy(stage = Stage.TIDYING, problem = null, understood = false)
            }
            start(context)
        }

        /** Looks again for to-dos, reminders and things done, forgetting what was found before. */
        fun understandAgain(context: Context, noteId: Long) {
            context.store.clearActions(noteId)
            Reminders.clearUnderstood(context, noteId)
            context.store.update(noteId) { it.copy(stage = Stage.TIDYING, problem = null, understood = false) }
            start(context)
        }

        /** Starts processing if any note is waiting (call it when that may have changed). */
        fun start(context: Context) {
            // Notes waiting for a speech engine that isn't chosen can't move: don't start for them
            val canTranscribe by lazy { Engines.find(context, Settings(context).engine) != null }
            val waiting = context.store.notes.value.any {
                it.stage == Stage.TIDYING || (it.stage == Stage.TRANSCRIBING && canTranscribe)
            }
            if (!waiting && !(indexing(context) && context.store.needingVectors(Search::key).isNotEmpty())) return
            runCatching {
                ContextCompat.startForegroundService(context, Intent(context, ProcessingService::class.java))
            }.onFailure { Log.w(TAG, "Couldn't start processing now", it) }
        }
    }
}
