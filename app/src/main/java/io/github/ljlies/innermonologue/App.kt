// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.audio.Recorder
import io.github.ljlies.innermonologue.audio.Wav
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Stage

class App : Application() {
    lateinit var store: NoteStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = NoteStore(this)
        // Caches half-written when the app was killed: they only take room
        Model.entries.forEach { it.deleteIncompleteCache(this) }
        createChannels()
        recoverInterrupted()
    }

    /**
     * A note still "recording" when the app starts was cut short (the app was killed): its
     * recording is fixed up and queued for transcription, nothing is lost.
     */
    private fun recoverInterrupted() {
        for (note in store.notes.value.filter { it.stage == Stage.RECORDING }) {
            val file = store.audioFile(note)
            if (file == null || !file.exists() || file.length() <= Wav.HEADER_SIZE) {
                store.delete(note.id)
                continue
            }
            Wav.repair(file, Recorder.SAMPLE_RATE, 1)
            val duration = Wav.read(file)?.durationMs ?: 0
            store.update(note.id) { it.copy(durationMs = duration, stage = Stage.TRANSCRIBING) }
        }
    }

    private fun createChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_RECORDING, getString(R.string.channel_recording), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CHANNEL_WORK, getString(R.string.channel_work), NotificationManager.IMPORTANCE_MIN),
                NotificationChannel(CHANNEL_DOWNLOAD, getString(R.string.channel_download), NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }

    companion object {
        const val CHANNEL_RECORDING = "recording"
        const val CHANNEL_WORK = "work"
        const val CHANNEL_DOWNLOAD = "download"

        const val NOTIFY_RECORDING = 1
        const val NOTIFY_WORK = 2
        const val NOTIFY_DOWNLOAD = 3
    }
}

val Context.store: NoteStore get() = (applicationContext as App).store
