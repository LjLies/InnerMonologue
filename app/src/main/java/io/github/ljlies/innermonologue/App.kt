// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.audio.Recorder
import io.github.ljlies.innermonologue.audio.Wav
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.remind.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    /** Work that lasts as long as the process (keeping alarms in step with the reminders). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var store: NoteStore
        private set

    override fun onCreate() {
        super.onCreate()
        // The speed test's process (BenchService) needs none of this
        if (!isMainProcess()) return
        store = NoteStore(this)
        io.github.ljlies.innermonologue.ai.Timings.init(this)
        io.github.ljlies.innermonologue.ai.LoadedModel.init(this)
        // Caches half-written when the app was killed: they only take room
        Model.entries.forEach { it.deleteIncompleteCache(this) }
        createChannels()
        recoverInterrupted()
        Reminders.follow(this, scope)
    }

    private fun isMainProcess(): Boolean {
        val name = if (Build.VERSION.SDK_INT >= 28) getProcessName()
        else runCatching { java.io.File("/proc/self/cmdline").readText().trimEnd('\u0000') }.getOrDefault(packageName)
        return name == packageName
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
                // The same, while the app isn't on screen, with its icon in the status bar. Default,
                // not low: phones can hide silent notifications' icons (Pixel does, LjL 21 December),
                // but with no sound or vibration, and the notification itself is silent
                NotificationChannel(CHANNEL_WORK_AWAY, getString(R.string.channel_work_away), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    setSound(null, null)
                    enableVibration(false)
                },
                NotificationChannel(CHANNEL_DOWNLOAD, getString(R.string.channel_download), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CHANNEL_REMINDERS, getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CHANNEL_UNDERSTOOD, getString(R.string.channel_understood), NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    companion object {
        const val CHANNEL_RECORDING = "recording"
        const val CHANNEL_WORK = "work"
        const val CHANNEL_WORK_AWAY = "work_away"
        const val CHANNEL_DOWNLOAD = "download"
        const val CHANNEL_REMINDERS = "reminders"
        const val CHANNEL_UNDERSTOOD = "understood"

        fun storeOf(context: Context): NoteStore = (context.applicationContext as App).store

        const val NOTIFY_RECORDING = 1
        const val NOTIFY_WORK = 2
        const val NOTIFY_DOWNLOAD = 3
    }
}

val Context.store: NoteStore get() = (applicationContext as App).store
