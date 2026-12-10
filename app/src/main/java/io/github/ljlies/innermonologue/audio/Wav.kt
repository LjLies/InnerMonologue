// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.audio

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Recordings are 16-bit PCM WAV files: no encoder that could lose the recording if the app is
 * killed mid-note. The header's sizes are written when the file is closed, and [repair] fixes
 * them for a file whose recording was cut short.
 */
object Wav {
    const val HEADER_SIZE = 44

    fun header(sampleRate: Int, channels: Int, dataBytes: Long): ByteArray {
        val byteRate = sampleRate * channels * 2
        return ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt((36 + dataBytes).coerceAtMost(UInt.MAX_VALUE.toLong()).toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * 2).toShort())
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes.coerceAtMost(UInt.MAX_VALUE.toLong()).toInt())
        }.array()
    }

    /** The PCM format and where the samples are, read from a WAV file's header. */
    data class Info(val sampleRate: Int, val channels: Int, val bitsPerSample: Int, val dataOffset: Long, val dataBytes: Long) {
        val durationMs: Long
            get() = if (sampleRate <= 0 || channels <= 0 || bitsPerSample <= 0) 0
            else dataBytes * 1000 / (sampleRate.toLong() * channels * (bitsPerSample / 8))
    }

    /** Reads the header of a PCM WAV file (any chunk layout); null if it isn't one. */
    fun read(file: File): Info? = runCatching {
        RandomAccessFile(file, "r").use { f ->
            val head = ByteArray(12)
            f.readFully(head)
            if (String(head, 0, 4, Charsets.US_ASCII) != "RIFF" || String(head, 8, 4, Charsets.US_ASCII) != "WAVE") return null
            var rate = 0
            var channels = 0
            var bits = 0
            val chunk = ByteArray(8)
            while (f.filePointer + 8 <= f.length()) {
                f.readFully(chunk)
                val id = String(chunk, 0, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(chunk, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
                when (id) {
                    "fmt " -> {
                        val fmt = ByteArray(16)
                        f.readFully(fmt)
                        val b = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
                        val format = b.getShort(0).toInt()
                        if (format != 1 && format != -2) return null // PCM, or WAVE_FORMAT_EXTENSIBLE
                        channels = b.getShort(2).toInt()
                        rate = b.getInt(4)
                        bits = b.getShort(14).toInt()
                        f.seek(f.filePointer + size - 16 + (size and 1))
                    }
                    "data" -> {
                        val start = f.filePointer
                        // A file cut short has a size of 0 or one past its end: use what's there
                        val available = f.length() - start
                        val bytes = if (size == 0L || size > available) available else size
                        return if (rate > 0) Info(rate, channels, bits, start, bytes) else null
                    }
                    else -> f.seek(f.filePointer + size + (size and 1))
                }
            }
            null
        }
    }.getOrNull()

    /** Rewrites the sizes in the header of one of our recordings, after a crash. */
    fun repair(file: File, sampleRate: Int, channels: Int) {
        if (file.length() < HEADER_SIZE) return
        RandomAccessFile(file, "rw").use { f ->
            f.seek(0)
            f.write(header(sampleRate, channels, f.length() - HEADER_SIZE))
        }
    }
}

/** Writes a 16-bit PCM WAV file as the samples come. Not thread-safe. */
class WavWriter(val file: File, private val sampleRate: Int, private val channels: Int) : AutoCloseable {
    private val out = RandomAccessFile(file, "rw")
    var dataBytes = 0L
        private set

    init {
        out.setLength(0)
        out.write(Wav.header(sampleRate, channels, 0))
    }

    fun write(buf: ByteArray, len: Int) {
        out.write(buf, 0, len)
        dataBytes += len
    }

    /** Puts the sizes in the header, so far: a crash after this loses nothing before it. */
    fun sync() {
        val pos = out.filePointer
        out.seek(0)
        out.write(Wav.header(sampleRate, channels, dataBytes))
        out.seek(pos)
    }

    override fun close() {
        sync()
        out.close()
    }
}
