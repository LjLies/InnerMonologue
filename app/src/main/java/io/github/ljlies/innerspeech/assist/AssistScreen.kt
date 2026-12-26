// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.assist

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.ai.Asker
import io.github.ljlies.innerspeech.ai.LoadedModel
import io.github.ljlies.innerspeech.ai.Model
import io.github.ljlies.innerspeech.data.Kind as NoteKind
import io.github.ljlies.innerspeech.data.Search
import io.github.ljlies.innerspeech.record.HeldRequest
import io.github.ljlies.innerspeech.record.RecordingService
import io.github.ljlies.innerspeech.record.RecordingState
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.ui.AnswerCard
import io.github.ljlies.innerspeech.ui.RecordScreen
import io.github.ljlies.innerspeech.ui.SoftCard
import io.github.ljlies.innerspeech.ui.formatWhen
import io.github.ljlies.innerspeech.voice.RequestDetector
import io.github.ljlies.innerspeech.voice.RequestDetector.Kind
import io.github.ljlies.innerspeech.voice.Speaker
import io.github.ljlies.innerspeech.work.Warmup

/** A request ends by itself once the words have stopped this long. */
private const val REQUEST_END_MS = 1500L

/** How many notes found a search shows. */
private const val MAX_FOUND = 10

/** How many titles of the notes found are read aloud. */
private const val SPOKEN_TITLES = 3

/**
 * Listens, and tells a note from a request as the words come ([RequestDetector]); then saves
 * the note, or answers the request.
 */
@Composable
fun AssistScreen(
    micRefused: Boolean,
    unlock: (then: () -> Unit, failed: () -> Unit) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSaved: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val rec by RecordingService.state.collectAsState()
    var detected by remember { mutableStateOf(Kind.UNSURE) }
    // The user's own choice, by tapping the label: it wins over what was detected
    var chosen by remember { mutableStateOf<Kind?>(null) }
    val kind = chosen ?: detected
    // What it was when the listening ended: how the answer is given
    var ended by remember { mutableStateOf(Kind.UNSURE) }
    var listened by remember { mutableStateOf(false) }

    LaunchedEffect(rec.text) {
        if (rec.phase == RecordingState.Phase.RECORDING) {
            detected = RequestDetector.next(detected, rec.text, SystemClock.elapsedRealtime() - rec.startedAt)
        }
    }
    // The model starts loading as soon as it looks like a question, so the answer comes sooner. Once
    // it looks like a note, it also reads what a note needs, which a question would only wait for
    LaunchedEffect(kind) {
        if (kind.isRequest) Warmup.stop()
        if (kind == Kind.QUESTION) LoadedModel.warm(context)
        if (kind == Kind.NOTE && rec.phase == RecordingState.Phase.RECORDING) Warmup.start(context)
    }
    LaunchedEffect(rec.phase) { if (rec.phase != RecordingState.Phase.IDLE) listened = true }
    // A note saved, or the recording thrown away (or too short): nothing left to show
    LaunchedEffect(rec.phase, rec.finishedNoteId, rec.request) {
        if (rec.phase != RecordingState.Phase.IDLE || rec.request != null) return@LaunchedEffect
        if (rec.finishedNoteId != null) {
            RecordingService.clearFinished()
            onSaved()
        } else if (listened) {
            onClose()
        }
    }

    // Reads what it is now, when called: a function made in an earlier composition (Compose
    // keeps lambdas and function references across recompositions) would see an old "kind"
    // and end a question as a note
    val done: () -> Unit = {
        val now = chosen ?: detected
        ended = now
        if (now.isRequest) RecordingService.request(context) else RecordingService.stop(context)
    }

    val request = rec.request
    when {
        rec.phase != RecordingState.Phase.IDLE -> {
            BackHandler { if (rec.phase == RecordingState.Phase.RECORDING) done() }
            RecordScreen(
                rec,
                onDone = done,
                onDiscard = { RecordingService.discard(context) },
                top = {
                    KindChip(kind) {
                        chosen = if (kind.isRequest) {
                            Kind.NOTE
                        } else {
                            RequestDetector.read(rec.text).takeIf { it.isRequest } ?: Kind.QUESTION
                        }
                    }
                },
                autoDoneMs = if (kind.isRequest) REQUEST_END_MS else null,
            )
        }
        request != null -> {
            BackHandler(onBack = onClose)
            RequestView(request, if (ended.isRequest) ended else Kind.QUESTION, unlock, onOpenNote, onSaved, onClose)
        }
        micRefused -> Message(stringResource(R.string.error_no_mic_permission), onClose)
        else -> Surface(Modifier.fillMaxSize()) {}
    }
}

/** What the words look like so far; a tap switches between a note and a request. */
@Composable
internal fun KindChip(kind: Kind, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FilterChip(
            selected = kind.isRequest,
            onClick = onClick,
            label = {
                Text(
                    stringResource(
                        when (kind) {
                            Kind.QUESTION -> R.string.assist_kind_question
                            Kind.SEARCH -> R.string.assist_kind_search
                            else -> R.string.assist_kind_note
                        },
                    ),
                )
            },
        )
        Text(
            stringResource(R.string.assist_kind_hint), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
    }
}

/** A request heard: once unlocked, the notes found, and the answer to a question, read aloud. */
@Composable
private fun RequestView(
    request: HeldRequest,
    kind: Kind,
    unlock: (then: () -> Unit, failed: () -> Unit) -> Unit,
    onOpenNote: (Long) -> Unit,
    onSaved: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val notes by context.store.notes.collectAsState()
    // Read from the file, not the screens' state, which may not be filled in yet
    val asQuestion = remember(kind) { kind == Kind.QUESTION && Model.writer(context).installed(context) }
    var unlocked by remember { mutableStateOf<Boolean?>(null) }
    var results by remember { mutableStateOf<Search.Results?>(null) }
    var searched by remember { mutableStateOf(false) }
    val askState by Asker.state.collectAsState()
    LaunchedEffect(request) { unlock({ unlocked = true }, { unlocked = false }) }
    val found = remember(results, notes) {
        val byId = notes.filter { it.kind == NoteKind.NOTE }.associateBy { it.id }
        results?.all.orEmpty().mapNotNull { byId[it] }.take(MAX_FOUND)
    }
    val foundSpoken = if (found.isEmpty()) {
        stringResource(R.string.assist_found_none)
    } else {
        pluralStringResource(R.plurals.assist_found_spoken, found.size, found.size, found.take(SPOKEN_TITLES).joinToString(", ") { it.displayTitle })
    }
    LaunchedEffect(unlocked) {
        if (unlocked != true || request.text.isBlank()) return@LaunchedEffect
        val query = if (kind == Kind.SEARCH) RequestDetector.query(request.text) else request.text
        val r = Search.run(context, query)
        results = r
        searched = true
        if (asQuestion) {
            Asker.ask(context, request.text, r, byVoice = true)
        }
    }
    // A search says what it found, once the list is there
    LaunchedEffect(searched, found.isEmpty()) {
        if (searched && !asQuestion && Speaker.wanted(context, byVoice = true)) Speaker.speak(context, foundSpoken)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp)
                // A tap anywhere stops the reading
                .pointerInput(Unit) { detectTapGestures { Speaker.stop() } },
        ) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(16.dp))
                Text(
                    request.text.ifBlank { stringResource(R.string.assist_nothing_heard) },
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
                )
                when {
                    request.text.isBlank() -> Unit
                    unlocked == false -> {
                        Text(stringResource(R.string.assist_unlock), style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = { unlock({ unlocked = true }, { unlocked = false }) }) { Text(stringResource(R.string.assist_unlock_button)) }
                    }
                    !searched -> CircularProgressIndicator()
                    asQuestion -> AnswerCard(askState?.takeIf { it.question == request.text }, notes, onAsk = {}, onOpen = onOpenNote)
                    else -> {
                        Text(
                            if (found.isEmpty()) stringResource(R.string.assist_found_none) else pluralStringResource(R.plurals.assist_found, found.size, found.size),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        for (n in found) SoftCard(onClick = { onOpenNote(n.id) }) {
                            Text(n.displayTitle, style = MaterialTheme.typography.titleMedium)
                            Text(formatWhen(n.created), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = {
                        Speaker.stop()
                        request.keep(context)
                        RecordingService.clearRequest()
                        onSaved()
                    },
                    modifier = Modifier.weight(1f).height(56.dp), contentPadding = PaddingValues(horizontal = 12.dp),
                ) { Text(stringResource(R.string.assist_save_note), maxLines = 1) }
                Button(onClick = onClose, modifier = Modifier.weight(1f).height(56.dp)) { Text(stringResource(R.string.assist_close)) }
            }
        }
    }
}

@Composable
private fun Message(text: String, onClose: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onClose) { Text(stringResource(R.string.assist_close)) }
        }
    }
}
