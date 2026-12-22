// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.ljlies.innerspeech.MainActivity
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.record.RecordingService
import io.github.ljlies.innerspeech.record.RecordingState

enum class Screen { NOTES, NOTE, SETTINGS, ABOUT, INSTRUCTIONS, TIMINGS, TIMINGS_SHARE, ASSISTANT, LICENCES }

@Composable
fun AppRoot(micRefused: Boolean, onRecord: () -> Unit, onDismissMicRefused: () -> Unit) {
    val context = LocalContext.current
    val rec by RecordingService.state.collectAsState()
    var screen by rememberSaveable { mutableStateOf(Screen.NOTES) }
    var noteId by rememberSaveable { mutableLongStateOf(0L) }
    // Keeps the notes list's state (category, search, scroll) while another screen is open
    val saved = rememberSaveableStateHolder()
    // A note just recorded opens by itself, so its title and text appear as they're ready
    LaunchedEffect(rec.finishedNoteId) {
        rec.finishedNoteId?.let {
            noteId = it
            screen = Screen.NOTE
            RecordingService.clearFinished()
        }
    }
    val open by MainActivity.openNote.collectAsState()
    LaunchedEffect(open) {
        open?.let {
            noteId = it
            screen = Screen.NOTE
            MainActivity.openNote.value = null
        }
    }
    BackHandler(enabled = screen != Screen.NOTES && rec.phase == RecordingState.Phase.IDLE) {
        screen = when (screen) {
            Screen.LICENCES -> Screen.ABOUT
            Screen.TIMINGS_SHARE -> Screen.TIMINGS
            Screen.ABOUT, Screen.INSTRUCTIONS, Screen.TIMINGS, Screen.ASSISTANT -> Screen.SETTINGS
            else -> Screen.NOTES
        }
    }

    if (rec.phase != RecordingState.Phase.IDLE) {
        // Back while recording finishes the note rather than leaving it running unseen
        BackHandler { RecordingService.stop(context) }
        RecordScreen(rec, onDone = { RecordingService.stop(context) }, onDiscard = { RecordingService.discard(context) })
    } else {
        AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { s ->
            when (s) {
                Screen.NOTES -> saved.SaveableStateProvider(Screen.NOTES.name) {
                    NotesScreen(
                        onRecord = onRecord,
                        onOpen = { noteId = it; screen = Screen.NOTE },
                        onSettings = { screen = Screen.SETTINGS },
                    )
                }
                Screen.NOTE -> NoteScreen(noteId, onBack = { screen = Screen.NOTES }, onSettings = { screen = Screen.SETTINGS })
                Screen.SETTINGS -> SettingsScreen(
                    onBack = { screen = Screen.NOTES },
                    onAbout = { screen = Screen.ABOUT },
                    onInstructions = { screen = Screen.INSTRUCTIONS },
                    onTimings = { screen = Screen.TIMINGS },
                    onAssistant = { screen = Screen.ASSISTANT },
                )
                Screen.INSTRUCTIONS -> InstructionsScreen(onBack = { screen = Screen.SETTINGS })
                Screen.ABOUT -> AboutScreen(onBack = { screen = Screen.SETTINGS }, onLicences = { screen = Screen.LICENCES })
                Screen.LICENCES -> LicencesScreen(onBack = { screen = Screen.ABOUT })
                Screen.TIMINGS -> TimingsScreen(onBack = { screen = Screen.SETTINGS }, onShare = { screen = Screen.TIMINGS_SHARE })
                Screen.TIMINGS_SHARE -> TimingsShareScreen(onBack = { screen = Screen.TIMINGS })
                Screen.ASSISTANT -> AssistantScreen(onBack = { screen = Screen.SETTINGS })
            }
        }
    }

    if (micRefused) AlertDialog(
        onDismissRequest = onDismissMicRefused,
        text = { Text(stringResource(R.string.error_no_mic_permission)) },
        confirmButton = { TextButton(onClick = onDismissMicRefused) { Text(stringResource(R.string.ok)) } },
    )
    rec.error?.let { error ->
        AlertDialog(
            onDismissRequest = { RecordingService.clearError() },
            text = { Text(error) },
            confirmButton = { TextButton(onClick = { RecordingService.clearError() }) { Text(stringResource(R.string.ok)) } },
        )
    }
}
