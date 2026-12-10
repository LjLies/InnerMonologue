// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.system.Os
import android.system.OsConstants
import androidx.annotation.RequiresApi
import io.github.ljlies.innermonologue.audio.Wav
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.OutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * An Android speech recognition service, fed our audio through `EXTRA_AUDIO_SOURCE` (Android
 * 13+): a pipe while recording, the file afterwards. A segmented session keeps it listening to
 * the end of the audio. Services that ignore the extra listen to the microphone instead; the
 * engine test in Settings finds them (docs/research.md, §1).
 *
 * [component] null: the phone's default speech service.
 */
@RequiresApi(33)
class RecognizerTranscriber(context: Context, private val component: ComponentName?) : Transcriber {
    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    private fun intent(source: ParcelFileDescriptor, language: String?, rate: Int, channels: Int, encoding: Int) =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, source)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, channels)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, encoding)
            putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, rate)
            // Keep listening to the end of the audio, sending each utterance as it's done
            putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
            if (!language.isNullOrBlank()) putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        }

    private fun recognizer(): SpeechRecognizer =
        if (component != null) SpeechRecognizer.createSpeechRecognizer(context, component)
        else SpeechRecognizer.createSpeechRecognizer(context)

    override fun startLive(language: String?, sampleRate: Int, listener: LiveListener): LiveSession =
        Live(language, sampleRate, listener).also { it.begin() }

    private inner class Live(private val language: String?, private val rate: Int, listener: LiveListener) :
        QueuedSession("RecognizerSession", listener) {
        private val pipe = ParcelFileDescriptor.createPipe()
        private val out: OutputStream = ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])
        private var run: Run? = null

        fun begin() {
            main.post {
                if (cancelled) return@post
                run = Run(
                    intent(pipe[0], language, rate, 1, AudioFormat.ENCODING_PCM_16BIT),
                    onText = ::emitText,
                    onEnd = { result, sessionEnded ->
                        // The service ending before we closed the stream means it stopped early
                        emitEnd(result, sessionEnded && allSent)
                        closeReadEnd()
                    },
                    onError = { msg -> emitFailed(msg); closeReadEnd() },
                ).also { it.start() }
            }
            startThread()
        }

        private fun closeReadEnd() = runCatching { pipe[0].close() }

        override fun open() = Unit

        override fun send(pcm: ByteArray) = out.write(pcm)

        override fun close() = out.close()

        override fun onCancel() {
            main.post { run?.destroy() }
            runCatching { out.close() }
            closeReadEnd()
        }
    }

    override suspend fun transcribeFile(file: File, language: String?, onText: (String) -> Unit): TranscriptResult {
        val info = Wav.read(file) ?: throw TranscriptionException("Not a WAV recording: ${file.name}")
        val encoding = when (info.bitsPerSample) {
            8 -> AudioFormat.ENCODING_PCM_8BIT
            16 -> AudioFormat.ENCODING_PCM_16BIT
            24 -> AudioFormat.ENCODING_PCM_24BIT_PACKED
            32 -> AudioFormat.ENCODING_PCM_32BIT
            else -> throw TranscriptionException("Unsupported WAV format: ${info.bitsPerSample} bits")
        }
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        // The service reads from the descriptor's position, which it shares with ours: skip the header
        Os.lseek(pfd.fileDescriptor, info.dataOffset, OsConstants.SEEK_SET)
        return try {
            suspendCancellableCoroutine { cont: CancellableContinuation<TranscriptResult> ->
                main.post {
                    val run = Run(
                        intent(pfd, language, info.sampleRate, info.channels, encoding),
                        onText = { if (cont.isActive) onText(it) },
                        onEnd = { result, _ -> if (cont.isActive) cont.resume(result) },
                        onError = { msg -> if (cont.isActive) cont.resumeWithException(TranscriptionException(msg)) },
                    )
                    cont.invokeOnCancellation { main.post { run.destroy() } }
                    run.start()
                }
            }
        } finally {
            runCatching { pfd.close() }
        }
    }

    /**
     * One recognition request, on the main thread. [onEnd]'s flag is true when the service ended
     * the segmented session itself (it read to the end of the audio), false when it gave a single
     * result or stopped on an error after having heard something.
     */
    private inner class Run(
        private val intent: Intent,
        private val onText: (String) -> Unit,
        private val onEnd: (TranscriptResult, Boolean) -> Unit,
        private val onError: (String) -> Unit,
    ) : RecognitionListener {
        private val recognizer = recognizer()
        private val segments = mutableListOf<String>()
        private var partial = ""
        private var done = false

        fun start() {
            recognizer.setRecognitionListener(this)
            recognizer.startListening(intent)
        }

        fun destroy() {
            done = true
            runCatching { recognizer.destroy() }
        }

        private fun text() = (segments + partial).filter { it.isNotBlank() }.joinToString(" ").trim()

        private fun first(results: Bundle?): String? =
            results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()

        private fun end(sessionEnded: Boolean) {
            if (done) return
            partial = ""
            val text = text()
            destroy()
            onEnd(TranscriptResult(text), sessionEnded)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (done) return
            first(partialResults)?.let { partial = it; onText(text()) }
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            if (done) return
            first(segmentResults)?.takeIf { it.isNotBlank() }?.let { segments += it }
            partial = ""
            onText(text())
        }

        override fun onEndOfSegmentedSession() = end(sessionEnded = true)

        override fun onResults(results: Bundle?) {
            if (done) return
            first(results)?.takeIf { it.isNotBlank() }?.let { segments += it }
            end(sessionEnded = false)
        }

        override fun onError(error: Int) {
            if (done) return
            // At the end of the audio some services report "no match" for the silence after the
            // last words: what was heard stands
            val quietEnd = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            if (quietEnd && (segments.isNotEmpty() || partial.isNotBlank())) {
                if (partial.isNotBlank()) segments += partial
                end(sessionEnded = false)
            } else if (quietEnd) {
                destroy()
                onEnd(TranscriptResult(""), false)
            } else {
                destroy()
                onError(errorText(error))
            }
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        fun errorText(error: Int): String = when (error) {
            SpeechRecognizer.ERROR_AUDIO -> "The speech service couldn't read the audio"
            SpeechRecognizer.ERROR_CLIENT -> "Speech service client error"
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "The speech service lacks a permission"
            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "The speech service doesn't support this language"
            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "The speech service hasn't got this language installed"
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "The speech service needs the network"
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech service is busy"
            SpeechRecognizer.ERROR_SERVER, SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "The speech service failed"
            SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "The speech service refused: too many requests"
            else -> "Speech service error $error"
        }
    }
}
