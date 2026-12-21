// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import io.github.ljlies.innermonologue.data.Segment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import org.opentranscribe.api.ErrorType
import org.opentranscribe.api.ITranscriptionCallback
import org.opentranscribe.api.ITranscriptionService
import org.opentranscribe.api.ITranscriptionSession
import org.opentranscribe.api.ITranscriptionStream
import org.opentranscribe.api.StreamRequest
import org.opentranscribe.api.TranscriptionError
import org.opentranscribe.api.TranscriptionRequest
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * An app implementing the Open Transcribe contract (Scrib, Anti-Vocale…; docs/research.md §1):
 * a live stream where the app offers one, and the encoded file otherwise.
 */
class OpenTranscribeTranscriber(context: Context, private val component: ComponentName) : Transcriber {
    private val context = context.applicationContext

    /** A bound connection to the service. Blocks: not on the main thread. */
    private inner class Connection : ServiceConnection {
        private val latch = CountDownLatch(1)

        @Volatile
        var service: ITranscriptionService? = null

        fun connect(): ITranscriptionService {
            val intent = Intent(ACTION).setComponent(component)
            if (!context.bindService(intent, this, Context.BIND_AUTO_CREATE)) {
                runCatching { context.unbindService(this) }
                throw TranscriptionException("Couldn't connect to ${component.packageName}")
            }
            if (!latch.await(CONNECT_TIMEOUT_S, TimeUnit.SECONDS)) {
                close()
                throw TranscriptionException("${component.packageName} didn't answer")
            }
            return service ?: throw TranscriptionException("${component.packageName} refused the connection")
        }

        fun close() = runCatching { context.unbindService(this) }

        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = ITranscriptionService.Stub.asInterface(binder)
            latch.countDown()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }

        override fun onNullBinding(name: ComponentName?) {
            latch.countDown()
        }
    }

    override fun startLive(language: String?, sampleRate: Int, listener: LiveListener): LiveSession =
        Live(language, sampleRate, listener).also { it.begin() }

    private inner class Live(private val language: String?, private val rate: Int, listener: LiveListener) :
        QueuedSession("OpenTranscribeSession", listener) {
        private val connection = Connection()
        private var stream: ITranscriptionStream? = null
        private val segments = mutableListOf<Segment>()

        fun begin() = startThread()

        override fun open() {
            val service = connection.connect()
            if (!service.capabilities.streaming) {
                connection.close()
                throw TranscriptionException("${component.packageName} only transcribes files")
            }
            val callback = object : ITranscriptionCallback.Stub() {
                override fun onTranscriptionProgress(text: String?) {
                    emitText(text.orEmpty())
                }

                override fun onTranscriptionSegment(startMs: Long, endMs: Long, text: String?) {
                    synchronized(segments) { segments += Segment(startMs, endMs, text.orEmpty().trim()) }
                }

                override fun onTranscriptionResult(text: String?) {
                    emitEnd(TranscriptResult(text.orEmpty().trim(), synchronized(segments) { segments.toList() }), allSent)
                    connection.close()
                }

                override fun onTranscriptionError(error: TranscriptionError?) {
                    emitFailed(describe(error))
                    connection.close()
                }
            }
            stream = service.openStream(
                StreamRequest().apply {
                    languageHint = language.orEmpty()
                    sampleRate = rate
                    channels = 1
                },
                callback,
            ) ?: throw TranscriptionException("${component.packageName} refused the stream")
        }

        override fun send(pcm: ByteArray) {
            // Applies backpressure: blocks while the engine catches up (we're on our own thread)
            stream?.write(pcm, pcm.size)
        }

        override fun close() {
            stream?.endOfStream()
        }

        override fun onCancel() {
            runCatching { stream?.cancel() }
            connection.close()
        }
    }

    override suspend fun transcribeFile(file: File, language: String?, onText: (String) -> Unit): TranscriptResult =
        withContext(Dispatchers.IO) {
            val connection = Connection()
            val service = connection.connect()
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val done = CountDownLatch(1)
            var lastEvent = SystemClock.elapsedRealtime()
            var result: TranscriptResult? = null
            var failure: String? = null
            val segments = mutableListOf<Segment>()
            val callback = object : ITranscriptionCallback.Stub() {
                override fun onTranscriptionProgress(text: String?) {
                    lastEvent = SystemClock.elapsedRealtime()
                    onText(text.orEmpty())
                }

                override fun onTranscriptionSegment(startMs: Long, endMs: Long, text: String?) {
                    lastEvent = SystemClock.elapsedRealtime()
                    synchronized(segments) { segments += Segment(startMs, endMs, text.orEmpty().trim()) }
                }

                override fun onTranscriptionResult(text: String?) {
                    result = TranscriptResult(text.orEmpty().trim(), synchronized(segments) { segments.toList() })
                    done.countDown()
                }

                override fun onTranscriptionError(error: TranscriptionError?) {
                    failure = describe(error)
                    done.countDown()
                }
            }
            var session: ITranscriptionSession? = null
            try {
                session = service.transcribe(
                    pfd,
                    TranscriptionRequest().apply {
                        fileName = file.name
                        mimeType = "audio/wav"
                        languageHint = language.orEmpty()
                    },
                    callback,
                ) ?: throw TranscriptionException("${component.packageName} refused the recording")
                // An idle timeout, not a total one: a long recording legitimately takes minutes
                while (!done.await(0, TimeUnit.MILLISECONDS)) {
                    if (SystemClock.elapsedRealtime() - lastEvent > IDLE_TIMEOUT_MS) {
                        throw TranscriptionException("${component.packageName} stopped answering")
                    }
                    delay(250)
                }
                failure?.let { throw TranscriptionException(it) }
                result ?: TranscriptResult("")
            } catch (e: Exception) {
                if (done.count > 0) runCatching { session?.cancel() }
                throw e
            } finally {
                runCatching { pfd.close() }
                connection.close()
            }
        }

    override suspend fun languages(): List<String>? = runInterruptible(Dispatchers.IO) {
        val connection = Connection()
        try {
            connection.connect().capabilities?.supportedLanguages?.toList()
        } finally {
            connection.close()
        }
    }

    companion object {
        const val ACTION = "org.opentranscribe.api.ITranscriptionService"
        private const val CONNECT_TIMEOUT_S = 15L
        private const val IDLE_TIMEOUT_MS = 3 * 60_000L

        private fun describe(error: TranscriptionError?): String {
            val what = when (error?.type) {
                ErrorType.MODEL_NOT_AVAILABLE -> "The transcription app has no speech model ready"
                ErrorType.DECODE_FAILED -> "The transcription app couldn't read the recording"
                ErrorType.UNSUPPORTED_LANGUAGE -> "The transcription app doesn't support this language"
                ErrorType.CANCELLED -> "Transcription cancelled"
                else -> "The transcription app failed"
            }
            return error?.message?.takeIf { it.isNotBlank() }?.let { "$what: $it" } ?: what
        }
    }
}
