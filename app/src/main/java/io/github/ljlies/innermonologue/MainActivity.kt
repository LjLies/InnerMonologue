// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.record.RecordingService
import io.github.ljlies.innermonologue.record.RecordingState
import io.github.ljlies.innermonologue.ui.AppRoot
import io.github.ljlies.innermonologue.ui.InnerMonologueTheme
import io.github.ljlies.innermonologue.work.ProcessingService
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : AppCompatActivity() {
    /** Shown when the microphone permission was refused. */
    private val micRefused = mutableStateOf(false)

    private val askPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Manifest.permission.RECORD_AUDIO] == true) {
            micRefused.value = false
            RecordingService.start(this)
        } else if (granted.containsKey(Manifest.permission.RECORD_AUDIO)) {
            micRefused.value = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Model.refreshAll(this)
        setContent {
            InnerMonologueTheme {
                AppRoot(micRefused = micRefused.value, onRecord = ::record, onDismissMicRefused = { micRefused.value = false })
            }
        }
        if (savedInstanceState == null) handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        shown = true
        ProcessingService.screenChanged()
        // Anything left waiting (an engine chosen since, a recording saved after a crash…)
        ProcessingService.start(this)
    }

    override fun onStop() {
        super.onStop()
        shown = false
        ProcessingService.screenChanged()
    }

    /** The launcher (with "record on open"), the shortcut and the tile start a note at once. */
    private fun handle(intent: Intent?) {
        val fromLauncher = intent?.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
        if (intent?.action == ACTION_RECORD || (fromLauncher && Settings(this).recordOnOpen)) record()
        if (intent?.action == ACTION_ASK) ask.value = true
        if (intent?.action == ACTION_OPEN_NOTE) intent.getLongExtra(EXTRA_NOTE, -1).takeIf { it >= 0 }?.let { openNote.value = it }
        setIntent(Intent(this, MainActivity::class.java))
    }

    private fun record() {
        if (RecordingService.state.value.phase != RecordingState.Phase.IDLE) return
        val wanted = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
                !notificationsAsked()
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Manifest.permission.RECORD_AUDIO in wanted) {
            askPermissions.launch(wanted.toTypedArray())
        } else {
            if (wanted.isNotEmpty()) askPermissions.launch(wanted.toTypedArray())
            RecordingService.start(this)
        }
    }

    /** The notification permission is asked once; it's optional. */
    private fun notificationsAsked(): Boolean {
        val prefs = getSharedPreferences("state", MODE_PRIVATE)
        val asked = prefs.getBoolean("notifications_asked", false)
        if (!asked) prefs.edit { putBoolean("notifications_asked", true) }
        return asked
    }

    companion object {
        const val ACTION_RECORD = "io.github.ljlies.innermonologue.RECORD"
        const val ACTION_OPEN_NOTE = "io.github.ljlies.innermonologue.OPEN_NOTE"
        const val ACTION_ASK = "io.github.ljlies.innermonologue.ASK"

        /** The "Ask your notes" shortcut was used: the notes screen asks by voice. */
        val ask = MutableStateFlow(false)
        const val EXTRA_NOTE = "note"

        /**
         * The app is on screen, where a note's card shows what was found in it as it comes: no
         * notification needed for to-dos and suggestions (Reminders.found).
         */
        @Volatile
        var shown = false
            internal set

        /** A note to show (from a notification), for the screens to pick up. */
        val openNote = MutableStateFlow<Long?>(null)

        /** Words to search the notes for (a tag tapped in a note), for the notes screen to pick up. */
        val search = MutableStateFlow<String?>(null)
    }
}
