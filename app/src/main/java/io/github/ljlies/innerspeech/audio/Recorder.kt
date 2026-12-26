// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Reads the microphone on its own thread, 16 kHz mono 16-bit, and hands each buffer (100 ms) to
 * [onAudio] on that thread. [onAudio] must not block: anything slow takes a copy and queues it.
 */
class Recorder(
    private val onAudio: (buf: ByteArray, len: Int, levelDb: Float) -> Unit,
    private val onError: (Throwable) -> Unit,
) {
    @Volatile
    private var running = false
    private var thread: Thread? = null

    /** Starts reading; throws if the microphone can't be opened (no permission, in use…). */
    @SuppressLint("MissingPermission") // checked by the caller before starting the service
    fun start() {
        val minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val record = AudioRecord(
            // Unprocessed for speech recognition where the phone offers it
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuf, CHUNK_BYTES * 4),
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw IllegalStateException("The microphone couldn't be opened")
        }
        record.startRecording()
        running = true
        thread = Thread({
            val buf = ByteArray(CHUNK_BYTES)
            try {
                while (running) {
                    val n = record.read(buf, 0, buf.size)
                    if (n < 0) throw IllegalStateException("Microphone read error $n")
                    if (n > 0) onAudio(buf, n, levelDb(buf, n))
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Recording stopped", t)
                if (running) onError(t)
            } finally {
                runCatching { record.stop() }
                record.release()
            }
        }, "Recorder").apply { priority = Thread.MAX_PRIORITY; start() }
    }

    /** Stops reading and waits for the last buffer to be handed over. */
    fun stop() {
        running = false
        thread?.join(2000)
        thread = null
    }

    companion object {
        private const val TAG = "Recorder"
        const val SAMPLE_RATE = 16_000
        const val CHUNK_MS = 100L
        const val CHUNK_BYTES = SAMPLE_RATE / 10 * 2

        /** RMS level of 16-bit little-endian samples, in dBFS (-90 for silence). */
        fun levelDb(buf: ByteArray, len: Int): Float {
            var sum = 0.0
            val samples = len / 2
            if (samples == 0) return -90f
            for (i in 0 until samples) {
                val s = ((buf[2 * i].toInt() and 0xFF) or (buf[2 * i + 1].toInt() shl 8)).toShort() / 32768.0
                sum += s * s
            }
            val rms = sqrt(sum / samples)
            return if (rms <= 0.0) -90f else (20 * log10(rms)).toFloat().coerceAtLeast(-90f)
        }
    }
}
