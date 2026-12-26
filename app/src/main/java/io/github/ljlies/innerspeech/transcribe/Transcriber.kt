// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.transcribe

import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.ljlies.innerspeech.audio.Recorder
import io.github.ljlies.innerspeech.data.Segment
import java.io.File
import java.util.concurrent.LinkedBlockingQueue

/** What a speech engine heard. */
data class TranscriptResult(val text: String, val segments: List<Segment> = emptyList())

/** Events of a live transcription, on the main thread. */
interface LiveListener {
    /** Everything heard so far (replaces the previous text). */
    fun onText(text: String)

    /**
     * The session ended. [complete] is false when the engine stopped before the end of the
     * audio (then the recording is transcribed again from its file).
     */
    fun onEnd(result: TranscriptResult, complete: Boolean)

    /** The session failed; the recording will be transcribed from its file. */
    fun onFailed(message: String)
}

/** Live transcription of the audio being recorded. */
interface LiveSession {
    /** Queues 16-bit mono PCM (copied). Never blocks. */
    fun write(buf: ByteArray, len: Int)

    /** The most audio that has waited for the engine to take it, in ms. */
    val mostQueuedMs: Long

    /** No more audio: the engine finishes, then [LiveListener.onEnd]. */
    fun finish()

    /** Drop it: no more events. */
    fun cancel()
}

/** A speech engine the app can use: an Android speech service, or an Open Transcribe app. */
interface Transcriber {
    /** Starts transcribing audio as it's recorded. Returns at once; audio is queued until the engine is ready. */
    fun startLive(language: String?, sampleRate: Int, listener: LiveListener): LiveSession

    /** Transcribes a recording (one of our WAV files). [onText] gets the text so far, when the engine gives it. */
    suspend fun transcribeFile(file: File, language: String?, onText: (String) -> Unit = {}): TranscriptResult

    /** The languages the engine says it knows (tags like "it" or "it-IT"); null if it doesn't say. */
    suspend fun languages(): List<String>? = null
}

class TranscriptionException(message: String) : Exception(message)

/**
 * A live session whose audio goes through a queue to a writer thread, so the recording never
 * waits for the engine. Subclasses connect in [open] and pass audio on in [send], both on the
 * writer thread, where blocking is fine.
 */
abstract class QueuedSession(name: String, protected val listener: LiveListener) : LiveSession {
    private val queue = LinkedBlockingQueue<ByteArray>()
    private val main = Handler(Looper.getMainLooper())

    @Volatile
    protected var cancelled = false
        private set

    /** Set when the engine has ended the session (no event must follow). */
    @Volatile
    private var ended = false

    /** Set once all the audio was handed to the engine and the stream was closed. */
    @Volatile
    protected var allSent = false
        private set

    /** Set on the recorder's thread, which hands over [Recorder.CHUNK_MS] at a time. */
    @Volatile
    final override var mostQueuedMs = 0L
        private set

    private val thread = Thread({ run() }, name)

    protected fun startThread() = thread.start()

    override fun write(buf: ByteArray, len: Int) {
        if (cancelled || ended || len <= 0) return
        queue.put(buf.copyOf(len))
        mostQueuedMs = maxOf(mostQueuedMs, queue.size * Recorder.CHUNK_MS)
    }

    override fun finish() {
        queue.put(END)
    }

    override fun cancel() {
        cancelled = true
        queue.clear()
        queue.put(END)
        runCatching { onCancel() }
    }

    /** Connects to the engine. Throws if it can't. */
    protected abstract fun open()

    /** Passes audio to the engine. Throws if the engine stopped taking it. */
    protected abstract fun send(pcm: ByteArray)

    /** All the audio was sent: tell the engine. */
    protected abstract fun close()

    protected open fun onCancel() = Unit

    protected fun emitText(text: String) = main.post { if (!cancelled && !ended) listener.onText(text) }

    protected fun emitEnd(result: TranscriptResult, complete: Boolean) = main.post {
        if (!cancelled && !ended) {
            ended = true
            listener.onEnd(result, complete)
        }
    }

    protected fun emitFailed(message: String) = main.post {
        if (!cancelled && !ended) {
            ended = true
            listener.onFailed(message)
        }
    }

    private fun run() {
        try {
            open()
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't start the engine", e)
            emitFailed(e.message ?: e.toString())
            drain()
            return
        }
        while (true) {
            val pcm = queue.take()
            if (pcm === END) break
            if (cancelled || ended) continue
            try {
                send(pcm)
            } catch (e: Exception) {
                // The engine stopped reading: its end event (or our timeout) settles the session
                Log.w(TAG, "The engine stopped taking audio", e)
                drain()
                runCatching { close() }
                return
            }
        }
        if (!cancelled) {
            allSent = true
            try {
                close()
            } catch (e: Exception) {
                Log.w(TAG, "Couldn't close the stream", e)
            }
        }
    }

    /** Discards the audio still to come, up to [finish] or [cancel]. */
    private fun drain() {
        do {
            val pcm = queue.take()
        } while (pcm !== END)
    }

    private companion object {
        const val TAG = "LiveSession"
        val END = ByteArray(0)
    }
}
