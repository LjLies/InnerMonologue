// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.record

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.ljlies.innerspeech.App
import io.github.ljlies.innerspeech.MainActivity
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.audio.Recorder
import io.github.ljlies.innerspeech.audio.WavWriter
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.transcribe.Engines
import io.github.ljlies.innerspeech.transcribe.LiveListener
import io.github.ljlies.innerspeech.transcribe.LiveSession
import io.github.ljlies.innerspeech.transcribe.TranscriptResult
import io.github.ljlies.innerspeech.work.ProcessingService
import io.github.ljlies.innerspeech.work.Warmup
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** What the recorder is doing, for the screen. */
data class RecordingState(
    val phase: Phase = Phase.IDLE,
    val noteId: Long = 0,
    /** [SystemClock.elapsedRealtime] when recording started. */
    val startedAt: Long = 0,
    val durationMs: Long = 0,
    val levelDb: Float = -90f,
    /** What the speech engine heard so far. */
    val text: String = "",
    /** False when no speech engine is set up: only the audio is recorded. */
    val transcribing: Boolean = false,
    /** The note just finished, to show it; cleared by the screen. */
    val finishedNoteId: Long? = null,
    /** Why recording couldn't start or stopped, if it did. */
    val error: String? = null,
    /** The recording just finished as a request to the assistant, not a note; cleared by it. */
    val request: HeldRequest? = null,
    /** The recording is being finished as a request ([RecordingService.request]). */
    val asRequest: Boolean = false,
) {
    enum class Phase { IDLE, RECORDING, FINISHING }
}

/**
 * What was said to the assistant as a request: its text, and the recording, kept aside (not a
 * note) until the assistant closes, in case it's saved as a note after all ([keep]).
 */
data class HeldRequest(val text: String, val created: Long, val durationMs: Long, val file: File) {
    /** Makes it an ordinary note, transcribed again from its recording; returns its id. */
    fun keep(context: Context): Long {
        val store = context.store
        val audio = File(store.audioDir, "note-$created.wav")
        if (!file.renameTo(audio)) file.copyTo(audio, overwrite = true).also { file.delete() }
        val id = store.add(
            Note(id = 0, created = created, durationMs = durationMs, audio = audio.name, transcript = text, stage = Stage.TRANSCRIBING),
        )
        ProcessingService.start(context)
        return id
    }

    fun drop() {
        file.delete()
    }
}

/**
 * Records a note: the microphone goes to the note's WAV file and, at the same time, to the
 * chosen speech engine. When the user is done, the engine finishes the text; then the note goes
 * on to [ProcessingService] (transcription from the file if the live one fell short, tidying).
 */
class RecordingService : Service(), LiveListener {
    private val main = Handler(Looper.getMainLooper())
    private var recorder: Recorder? = null
    private var wav: WavWriter? = null
    private var live: LiveSession? = null

    /** How the live transcription went, and its session, kept for the Timings once it has ended. */
    private var listening: Listening? = null
    private var listened: LiveSession? = null
    private var noteId = 0L
    private var lastLevelAt = 0L
    private var lastSyncAt = 0L
    private val timeout = Runnable { live?.cancel(); live = null; save(null, complete = false, problem = null) }
    private val warmUp = Runnable { Warmup.start(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent.getBooleanExtra(EXTRA_ASSISTANT, false))
            ACTION_STOP -> stop()
            ACTION_REQUEST -> {
                if (_state.value.phase == RecordingState.Phase.RECORDING) _state.value = _state.value.copy(asRequest = true)
                stop()
            }
            ACTION_DISCARD -> discard()
        }
        return START_NOT_STICKY
    }

    private fun start(assistant: Boolean) {
        if (_state.value.phase != RecordingState.Phase.IDLE) {
            promote()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = RecordingState(error = getString(R.string.error_no_mic_permission))
            stopSelf()
            return
        }
        promote()
        val settings = Settings(this)
        val created = System.currentTimeMillis()
        val file = File(store.audioDir, "note-$created.wav")
        val writer = try {
            WavWriter(file, Recorder.SAMPLE_RATE, 1)
        } catch (e: Exception) {
            fail(getString(R.string.error_cannot_save))
            return
        }
        wav = writer
        noteId = store.add(Note(id = 0, created = created, audio = file.name, stage = Stage.RECORDING))
        val engine = Engines.find(this, settings.engine)
        live = engine?.let {
            runCatching {
                Engines.open(this, it).startLive(settings.noteLanguage.ifBlank { null }, Recorder.SAMPLE_RATE, this)
            }.onFailure { e -> Log.w(TAG, "No live transcription", e) }.getOrNull()
        }
        val session = live
        val rec = Recorder(
            onAudio = { buf, len, level -> onAudio(writer, session, buf, len, level) },
            onError = { main.post { if (_state.value.phase == RecordingState.Phase.RECORDING) stop(getString(R.string.error_mic_stopped)) } },
        )
        try {
            rec.start()
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't record", e)
            session?.cancel()
            live = null
            writer.close()
            store.delete(noteId)
            fail(getString(R.string.error_mic_busy))
            return
        }
        recorder = rec
        _state.value = RecordingState(
            phase = RecordingState.Phase.RECORDING, noteId = noteId,
            startedAt = SystemClock.elapsedRealtime(), transcribing = session != null,
        )
        listened = session
        listening = session?.let { Listening(_state.value.startedAt) }
        Warmup.reset()
        // The assistant first finds out whether it's a note (AssistScreen): a question would have
        // to wait for instructions it doesn't need
        if (!assistant) main.postDelayed(warmUp, Warmup.START_AFTER_MS)
    }

    /** On the recorder's thread. */
    private fun onAudio(writer: WavWriter, session: LiveSession?, buf: ByteArray, len: Int, level: Float) {
        writer.write(buf, len)
        session?.write(buf, len)
        val now = SystemClock.elapsedRealtime()
        if (now - lastSyncAt > 2000) {
            lastSyncAt = now
            runCatching { writer.sync() }
        }
        if (now - lastLevelAt > 80) {
            lastLevelAt = now
            main.post { _state.value = _state.value.copy(levelDb = level) }
        }
    }

    /** Done: stop the microphone, let the engine finish, save the note. */
    private fun stop(problem: String? = null) {
        if (_state.value.phase != RecordingState.Phase.RECORDING) return
        main.removeCallbacks(warmUp)
        recorder?.stop()
        recorder = null
        listening?.stopped(SystemClock.elapsedRealtime())
        val writer = wav ?: return
        wav = null
        runCatching { writer.close() }
        val durationMs = writer.dataBytes * 1000 / (Recorder.SAMPLE_RATE * 2)
        if (durationMs < MIN_DURATION_MS) {
            live?.cancel()
            live = null
            Warmup.stop()
            store.delete(noteId)
            finishService(null)
            return
        }
        store.update(noteId) { it.copy(durationMs = durationMs, transcript = _state.value.text) }
        _state.value = _state.value.copy(phase = RecordingState.Phase.FINISHING, durationMs = durationMs, error = problem)
        val session = live
        if (session == null) {
            save(null, complete = false, problem = if (Engines.find(this, Settings(this).engine) == null) NO_ENGINE else null)
        } else {
            session.finish()
            // Engines keep up while recording; give the slower ones time for the last stretch. A
            // request is waited for less: the live text so far is most of it.
            main.postDelayed(timeout, if (_state.value.asRequest) REQUEST_TIMEOUT_MS else maxOf(FINISH_TIMEOUT_MS, durationMs / 2))
        }
    }

    private fun discard() {
        main.removeCallbacks(timeout)
        main.removeCallbacks(warmUp)
        Warmup.stop()
        recorder?.stop()
        recorder = null
        live?.cancel()
        live = null
        wav?.let { runCatching { it.close() } }
        wav = null
        if (noteId != 0L) store.delete(noteId)
        finishService(null)
    }

    override fun onText(text: String) {
        listening?.text(SystemClock.elapsedRealtime())
        _state.value = _state.value.copy(text = text)
    }

    override fun onEnd(result: TranscriptResult, complete: Boolean) {
        if (_state.value.phase == RecordingState.Phase.RECORDING) {
            // The engine gave up while recording continues: the file will be transcribed
            // afterwards. Cancelling releases the session's thread, which waits for the end of
            // the audio, and makes it drop what the recorder still hands it.
            live?.cancel()
            live = null
            _state.value = _state.value.copy(text = result.text.ifBlank { _state.value.text }, transcribing = false)
            return
        }
        live = null
        save(result, complete, null)
    }

    override fun onFailed(message: String) {
        if (_state.value.phase == RecordingState.Phase.RECORDING) {
            live?.cancel()
            live = null
            _state.value = _state.value.copy(transcribing = false)
            return
        }
        live = null
        save(null, complete = false, problem = message)
    }

    /**
     * Saves what the engine heard. If it heard the whole recording, the note goes on to be
     * tidied; if not, the recording is transcribed again from its file.
     */
    private fun save(result: TranscriptResult?, complete: Boolean, problem: String?) {
        main.removeCallbacks(timeout)
        if (_state.value.phase != RecordingState.Phase.FINISHING) return
        val heard = result?.text?.ifBlank { null } ?: _state.value.text
        if (_state.value.asRequest) {
            // Not a note: the recording is put aside for the assistant, the note row removed
            val note = store.get(noteId)
            val audio = note?.audio?.let { File(store.audioDir, it) }
            val held = File(cacheDir, "request-${note?.created ?: 0}.wav")
            if (audio != null && !audio.renameTo(held)) runCatching { audio.copyTo(held, overwrite = true); audio.delete() }
            store.delete(noteId)
            val request = HeldRequest(heard, note?.created ?: System.currentTimeMillis(), _state.value.durationMs, held)
            finishService(null, request)
            return
        }
        val whole = result != null && complete
        listening?.let { l ->
            val ms = l.finishMs(SystemClock.elapsedRealtime())
            Timings.record(
                Timings.Kind.DICTATE, System.currentTimeMillis() - ms,
                answer = l.report(_state.value.durationMs, listened?.mostQueuedMs ?: 0, whole) + "\n" + Warmup.report,
                about = Timings.About(listOf(noteId)),
            )
        }
        store.update(noteId) {
            it.copy(
                transcript = heard,
                segments = if (whole) result.segments else emptyList(),
                stage = if (whole) Stage.TIDYING else Stage.TRANSCRIBING,
                problem = problem,
            )
        }
        ProcessingService.start(this)
        finishService(noteId)
    }

    private fun finishService(finishedNote: Long?, request: HeldRequest? = null) {
        _state.value = RecordingState(finishedNoteId = finishedNote, error = _state.value.error, request = request)
        noteId = 0
        Warmup.listened()
        listening = null
        listened = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fail(message: String) {
        _state.value = RecordingState(error = message)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun promote() {
        ServiceCompat.startForeground(this, App.NOTIFY_RECORDING, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(action: String, code: Int) = PendingIntent.getService(
            this, code, Intent(this, RecordingService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, App.CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notify_recording))
            .setContentText(getString(R.string.notify_recording_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setWhen(System.currentTimeMillis())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.done), action(ACTION_STOP, 1))
            .addAction(0, getString(R.string.discard), action(ACTION_DISCARD, 2))
            .build()
    }

    override fun onDestroy() {
        main.removeCallbacks(timeout)
        main.removeCallbacks(warmUp)
        recorder?.stop()
        wav?.let { runCatching { it.close() } }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "RecordingService"
        private const val ACTION_START = "start"
        private const val ACTION_STOP = "stop"
        private const val ACTION_DISCARD = "discard"
        private const val ACTION_REQUEST = "request"
        private const val EXTRA_ASSISTANT = "assistant"
        private const val REQUEST_TIMEOUT_MS = 5_000L
        private const val MIN_DURATION_MS = 400L
        private const val FINISH_TIMEOUT_MS = 30_000L

        /** Marks a note waiting for a speech engine to be chosen (shown localised on the note). */
        const val NO_ENGINE = "no-engine"

        private val _state = MutableStateFlow(RecordingState())
        val state: StateFlow<RecordingState> = _state.asStateFlow()

        /**
         * Starts a note, or for the [assistant] what may be one; false if the microphone
         * permission is missing (ask for it first).
         */
        fun start(context: Context, assistant: Boolean = false): Boolean {
            // Checked here: a foreground service must not stop before it has gone foreground
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                return false
            }
            send(context, ACTION_START, foreground = true, assistant = assistant)
            return true
        }
        fun stop(context: Context) = send(context, ACTION_STOP)

        /** Done, as a request to the assistant: the recording ends as [RecordingState.request]. */
        fun request(context: Context) = send(context, ACTION_REQUEST)
        fun discard(context: Context) = send(context, ACTION_DISCARD)

        fun clearRequest() {
            _state.value = _state.value.copy(request = null)
        }

        fun clearFinished() {
            _state.value = _state.value.copy(finishedNoteId = null)
        }

        fun clearError() {
            _state.value = _state.value.copy(error = null)
        }

        private fun send(context: Context, action: String, foreground: Boolean = false, assistant: Boolean = false) {
            val intent = Intent(context, RecordingService::class.java).setAction(action).putExtra(EXTRA_ASSISTANT, assistant)
            if (foreground) ContextCompat.startForegroundService(context, intent)
            else if (_state.value.phase != RecordingState.Phase.IDLE) context.startService(intent)
        }
    }
}
