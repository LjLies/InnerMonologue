// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.audio.Recorder
import io.github.ljlies.innermonologue.audio.Wav
import io.github.ljlies.innermonologue.audio.WavWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WavTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun writesAReadableFile() {
        val f = tmp.newFile("a.wav")
        WavWriter(f, 16000, 1).use { w -> repeat(10) { w.write(ByteArray(3200), 3200) } } // one second
        val info = Wav.read(f)!!
        assertEquals(16000, info.sampleRate)
        assertEquals(1, info.channels)
        assertEquals(16, info.bitsPerSample)
        assertEquals(44L, info.dataOffset)
        assertEquals(32000L, info.dataBytes)
        assertEquals(1000L, info.durationMs)
    }

    @Test
    fun aRecordingCutShortIsReadAndRepaired() {
        val f = tmp.newFile("b.wav")
        val w = WavWriter(f, 16000, 1)
        w.write(ByteArray(3200), 3200)
        w.sync()
        w.write(ByteArray(6400), 6400) // never synced: as after a crash
        // The header says 3200 bytes, the file has 9600: only what was synced counts…
        assertEquals(3200L, Wav.read(f)!!.dataBytes)
        // …until the app, restarting, repairs the header
        Wav.repair(f, 16000, 1)
        assertEquals(9600L, Wav.read(f)!!.dataBytes)
        w.close()
    }

    @Test
    fun zeroSizeHeaderUsesTheFileLength() {
        val f = tmp.newFile("c.wav")
        f.writeBytes(Wav.header(16000, 1, 0) + ByteArray(1600))
        assertEquals(1600L, Wav.read(f)!!.dataBytes)
    }

    @Test
    fun skipsOtherChunks() {
        // A WAV with a LIST chunk before "data", as text-to-speech engines write
        val f = tmp.newFile("d.wav")
        val h = Wav.header(22050, 1, 100)
        val list = "LIST".toByteArray() + byteArrayOf(4, 0, 0, 0) + "INFO".toByteArray()
        f.writeBytes(h.copyOfRange(0, 36) + list + h.copyOfRange(36, 44) + ByteArray(100))
        val info = Wav.read(f)!!
        assertEquals(22050, info.sampleRate)
        assertEquals(56L, info.dataOffset)
        assertEquals(100L, info.dataBytes)
    }

    @Test
    fun notAWav() {
        val f = tmp.newFile("e.wav")
        f.writeText("hello, not audio at all")
        assertNull(Wav.read(f))
    }

    @Test
    fun level() {
        assertEquals(-90f, Recorder.levelDb(ByteArray(320), 320), 0.01f)
        val loud = ByteArray(320) { if (it % 2 == 1) 0x7F else 0xFF.toByte() } // +32767
        assertTrue(Recorder.levelDb(loud, 320) > -0.1f)
    }
}
