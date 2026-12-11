// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Todo
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.record.RecordingService
import io.github.ljlies.innermonologue.store
import io.github.ljlies.innermonologue.work.ProcessingService
import io.github.ljlies.innermonologue.work.Work
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun NoteScreen(noteId: Long, onBack: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = context.store
    val notes by store.notes.collectAsState()
    val note = notes.firstOrNull { it.id == noteId }
    val work by ProcessingService.work.collectAsState()
    val todos by store.todos.collectAsState()
    val reminders by store.reminders.collectAsState()
    LaunchedEffect(note == null) { if (note == null) onBack() }
    note ?: return
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val audio = remember(note.audio) { store.audioFile(note)?.takeIf { it.exists() } }

    Scaffold(
        topBar = {
            BackTopBar("", onBack) {
                IconButton(onClick = { share(context, note) }) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                }
                IconButton(onClick = { dialog = "delete" }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                }
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val idle = note.stage == Stage.DONE || note.problem != null
                    if (audio != null) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_transcription)) }, enabled = idle,
                        onClick = { menu = false; ProcessingService.redo(context, note.id, transcribe = true) },
                    )
                    if (note.transcript.isNotBlank()) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_tidy)) }, enabled = idle,
                        onClick = { menu = false; ProcessingService.redo(context, note.id, transcribe = false) },
                    )
                    if (note.transcript.isNotBlank() && Settings(context).actions && Model.WRITER.installed(context)) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_understand)) }, enabled = idle,
                        onClick = { menu = false; ProcessingService.understandAgain(context, note.id) },
                    )
                    DropdownMenuItem(text = { Text(stringResource(R.string.edit_text)) }, onClick = { menu = false; dialog = "text" })
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                note.displayTitle.ifBlank { stringResource(R.string.untitled) },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.fillMaxWidth().clickable { dialog = "title" },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    formatWhen(note.created) + "  ·  " + formatDuration(note.durationMs),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Label(note.category.ifBlank { stringResource(R.string.add_category) }) { dialog = "category" }
            }
            if (note.tags.isNotEmpty()) Text(
                note.tags.joinToString("  ") { "#$it" },
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
            )
            NoteStatus(note, work?.takeIf { it.noteId == note.id }, onSettings)
            val items = remember(todos, reminders) { (todos + reminders).associateBy { it.key } }
            UnderstoodCard(
                note,
                todos = todos.filter { it.noteId == note.id },
                reminders = reminders.filter { it.noteId == note.id },
                crossed = remember(todos, reminders, note.id) {
                    todos.filter { it.doneBy == note.id } + reminders.filter { it.doneBy == note.id }
                },
                choices = note.choices.mapNotNull { items[it] }.filter { (it as? Todo)?.done == null && (it as? Reminder)?.open != false },
                actions = remember { StoreTodoActions(context) {} },
            )
            if (audio != null) Player(audio, note.durationMs)
            if (note.displayBody.isNotBlank()) NoteText(note.displayBody, Modifier.padding(vertical = 4.dp))
            if (note.tidied && note.transcript.isNotBlank()) Transcript(note.transcript)
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }

    when (dialog) {
        "delete" -> ConfirmDialog(
            stringResource(R.string.delete_confirm), yes = stringResource(R.string.delete),
            onYes = { dialog = null; store.delete(note.id) }, onNo = { dialog = null },
        )
        "title" -> TextDialog(stringResource(R.string.edit_title), note.displayTitle, singleLine = true) { new ->
            dialog = null
            if (new != null) {
                store.update(note.id) { it.copy(title = new.trim()) }
                ProcessingService.start(context) // search index
            }
        }
        "text" -> TextDialog(stringResource(R.string.edit_text), note.displayBody, singleLine = false) { new ->
            dialog = null
            if (new != null) {
                store.update(note.id) { it.copy(body = new.trim()) }
                ProcessingService.start(context) // search index
            }
        }
        "category" -> CategoryDialog(note.category, NoteStore.categoriesOf(notes)) { new ->
            dialog = null
            if (new != null) store.update(note.id) { it.copy(category = new.trim()) }
        }
    }
}

@Composable
private fun NoteStatus(note: Note, work: Work?, onSettings: () -> Unit) {
    when {
        work != null -> SoftCard(container = MaterialTheme.colorScheme.primaryContainer) {
            StatusLine(note, work)
            if (work.text.isNotBlank()) Text(
                work.text, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 12,
            )
        }
        note.problem == RecordingService.NO_ENGINE -> SoftCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
            Text(stringResource(R.string.status_no_engine_long), color = MaterialTheme.colorScheme.onTertiaryContainer)
            TextButton(onClick = onSettings) { Text(stringResource(R.string.setup_open_settings)) }
        }
        note.problem != null -> SoftCard(container = MaterialTheme.colorScheme.errorContainer) {
            Text(note.problem, color = MaterialTheme.colorScheme.onErrorContainer)
        }
        note.stage != Stage.DONE -> StatusLine(note, null)
        note.transcript.isBlank() -> Text(
            stringResource(R.string.status_nothing_heard_long), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Transcript(text: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column {
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.what_you_said), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        if (open) SelectionContainer {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Plays the recording, with a seek bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Player(file: File, durationMs: Long) {
    val player = remember(file) { MediaPlayer() }
    var prepared by remember(file) { mutableStateOf(false) }
    var playing by remember(file) { mutableStateOf(false) }
    var position by remember(file) { mutableIntStateOf(0) }
    var dragging by remember(file) { mutableFloatStateOf(-1f) }
    DisposableEffect(file) {
        runCatching {
            player.setDataSource(file.path)
            player.setOnCompletionListener { playing = false; position = 0 }
            player.prepare()
            prepared = true
        }
        onDispose { player.release() }
    }
    LaunchedEffect(playing) {
        while (playing) {
            position = runCatching { player.currentPosition }.getOrDefault(position)
            delay(200)
        }
    }
    val total = if (prepared) player.duration.toLong().coerceAtLeast(1) else durationMs.coerceAtLeast(1)
    val slider = remember(file) { SliderState(0f) }
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                enabled = prepared,
                onClick = {
                    if (playing) player.pause() else player.start()
                    playing = !playing
                },
            ) {
                Icon(
                    if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                )
            }
            Spacer(Modifier.width(8.dp))
            LaunchedEffect(position, dragging, total) { if (dragging < 0) slider.value = position / total.toFloat() }
            Slider(
                state = slider,
                onValueChange = { dragging = it; slider.value = it },
                onValueChangeFinished = {
                    val to = (dragging * total).toInt()
                    if (prepared) player.seekTo(to)
                    position = to
                    dragging = -1f
                },
                enabled = prepared,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(position.toLong()), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TextDialog(title: String, initial: String, singleLine: Boolean, onDone: (String?) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(title) },
        text = {
            OutlinedTextField(
                text, { text = it }, singleLine = singleLine, minLines = if (singleLine) 1 else 6,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(text) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun CategoryDialog(current: String, categories: List<String>, onDone: (String?) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(stringResource(R.string.category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(categories) { c ->
                        Text(
                            c, style = MaterialTheme.typography.bodyLarge,
                            color = if (c == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth().clickable { onDone(c) }.padding(vertical = 10.dp),
                        )
                    }
                }
                OutlinedTextField(
                    text, { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.new_category)) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.ok)) }
        },
        dismissButton = {
            TextButton(onClick = { onDone(if (current.isNotBlank()) "" else null) }) {
                Text(stringResource(if (current.isNotBlank()) R.string.remove_category else R.string.cancel))
            }
        },
    )
}

private fun share(context: android.content.Context, note: Note) {
    val text = buildString {
        if (note.displayTitle.isNotBlank()) append(note.displayTitle).append("\n\n")
        append(note.displayBody)
    }
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        .putExtra(Intent.EXTRA_SUBJECT, note.displayTitle)
    context.startActivity(Intent.createChooser(send, null))
}
