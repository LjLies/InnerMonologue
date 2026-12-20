// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Edit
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
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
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
import io.github.ljlies.innermonologue.MainActivity
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.Model
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Timing
import io.github.ljlies.innermonologue.data.Todo
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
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
    // Not while a step is still writing the note: it would write over the changes
    val idle = note.stage == Stage.DONE || note.problem != null
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    if (editing != null && idle) {
        NoteEditor(note, focusTitle = editing == "title", onSave = { title, body -> saveEdit(context, note, title, body) }) { editing = null }
        return
    }
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val audio = remember(note.audio) { store.audioFile(note)?.takeIf { it.exists() } }
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removedText = stringResource(R.string.item_removed)
    val undoText = stringResource(R.string.undo)
    // A row swiped off a pinned card can be put back from the snackbar
    val actions = remember {
        StoreTodoActions(context, {}) { _, restore ->
            scope.launch {
                snackbars.currentSnackbarData?.dismiss()
                val result = snackbars.showSnackbar(removedText, undoText, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) restore()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            BackTopBar("", onBack) {
                IconButton(onClick = { editing = "text" }, enabled = idle) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_note))
                }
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
                    if (audio != null) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_transcription)) }, enabled = idle,
                        onClick = { menu = false; if (note.tidied) dialog = "redo_transcription" else ProcessingService.redo(context, note.id, transcribe = true) },
                    )
                    if (note.transcript.isNotBlank()) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_tidy)) }, enabled = idle,
                        onClick = { menu = false; if (note.tidied) dialog = "redo_tidy" else ProcessingService.redo(context, note.id, transcribe = false) },
                    )
                    if (note.transcript.isNotBlank() && Settings(context).actions && Model.writer(context).installed(context)) DropdownMenuItem(
                        text = { Text(stringResource(R.string.redo_understand)) }, enabled = idle,
                        onClick = { menu = false; ProcessingService.understandAgain(context, note.id) },
                    )
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // While the model writes the note, its title and text appear in place as they grow
            val live = LiveNote(note, work?.takeIf { it.noteId == note.id })
            Text(
                live.title.ifBlank { stringResource(R.string.untitled) },
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.fillMaxWidth().fadeInWhen(live.liveTitle).clickable(enabled = idle) { editing = "title" },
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
            // A tap on a tag goes back to the notes, searching for it
            if (note.tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                note.tags.forEach { tag ->
                    Text(
                        "#$tag",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.clickable {
                            MainActivity.search.value = "#$tag"
                            onBack()
                        }.padding(vertical = 6.dp),
                    )
                }
            }
            NoteStatus(note, work?.takeIf { it.noteId == note.id }, onSettings)
            val items = remember(todos, reminders) { (todos + reminders).associateBy { it.key } }
            UnderstoodCard(
                note,
                todos = todos.filter { it.noteId == note.id }.sortedBy { it.id },
                reminders = reminders.filter { it.noteId == note.id },
                crossed = remember(todos, reminders, note.id) {
                    todos.filter { it.doneBy == note.id } + reminders.filter { it.doneBy == note.id }
                },
                choices = note.choices.mapNotNull { items[it] }.filter { (it as? Todo)?.done == null && (it as? Reminder)?.open != false },
                actions = actions,
                // While the next step writes the reminders and to-dos the tidy answer counted
                expected = expected(note, work),
            )
            val playback = audio?.let { rememberPlayback(it) }
            val pieces = remember(note.transcript, note.segments, note.durationMs, playback?.durationMs) {
                Timing.layout(note.transcript, note.segments, playback?.durationMs ?: note.durationMs)
            }
            var transcriptOpen by rememberSaveable { mutableStateOf(false) }
            // Playing shows what's being said
            LaunchedEffect(playback?.playing) { if (playback?.playing == true) transcriptOpen = true }
            if (playback != null) Player(playback)
            WritingText(live.writing) {
                if (live.liveBody) {
                    NoteText(live.body, Modifier.padding(vertical = 4.dp).fadeInWhen(true))
                } else if (!note.tidied && playback != null && note.transcript.isNotBlank()) {
                    // The note is still what was said: it follows the recording itself
                    TimedText(note.transcript, pieces, playback, MaterialTheme.typography.bodyLarge, MaterialTheme.colorScheme.onSurface)
                } else if (note.displayBody.isNotBlank()) {
                    NoteText(note.displayBody, Modifier.padding(vertical = 4.dp))
                }
            }
            if (note.tidied && note.transcript.isNotBlank()) Transcript(note.transcript, pieces, playback, transcriptOpen) { transcriptOpen = it }
            Spacer(Modifier.padding(bottom = 24.dp))
        }
    }

    when (dialog) {
        "delete" -> ConfirmDialog(
            stringResource(R.string.delete_confirm), yes = stringResource(R.string.delete),
            onYes = { dialog = null; store.delete(note.id) }, onNo = { dialog = null },
        )
        "redo_tidy", "redo_transcription" -> ConfirmDialog(
            stringResource(R.string.redo_replaces_text), yes = stringResource(if (dialog == "redo_tidy") R.string.redo_tidy else R.string.redo_transcription),
            onYes = { ProcessingService.redo(context, note.id, transcribe = dialog == "redo_transcription"); dialog = null }, onNo = { dialog = null },
        )
        "category" -> CategoryDialog(note.category, NoteStore.categoriesOf(notes)) { new ->
            dialog = null
            if (new != null) store.update(note.id) { it.copy(category = new.trim()) }
        }
    }
}

@Composable
private fun NoteStatus(note: Note, work: Work?, onSettings: () -> Unit) {
    when {
        // What's being written shows in place of the note's title and text: here only what's happening
        work != null -> StatusLine(note, work)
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

/** "What you said": the transcript, folded away; with a recording, tap a word to play from it. */
@Composable
private fun Transcript(text: String, pieces: List<Timing.Piece>, playback: Playback?, open: Boolean, onOpen: (Boolean) -> Unit) {
    Column {
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().clickable { onOpen(!open) }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.what_you_said), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        if (open) {
            if (playback == null) SelectionContainer {
                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                TimedText(text, pieces, playback, MaterialTheme.typography.bodyMedium, MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.tap_to_play), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/**
 * Text that follows the recording: tapping a word plays from there; while playing (or paused
 * part-way), the sentence being said is shaded and its word marked.
 */
@Composable
fun TimedText(text: String, pieces: List<Timing.Piece>, playback: Playback, style: TextStyle, color: Color) =
    TimedText(text, pieces, playback.position.toLong().takeIf { playback.playing || it > 0 }, style, color) { playback.playFrom(it) }

@Composable
fun TimedText(text: String, pieces: List<Timing.Piece>, positionMs: Long?, style: TextStyle, color: Color, onSeek: (Long) -> Unit) {
    val now = positionMs?.let { remember(it, pieces) { Timing.at(text, pieces, it) } }
    val sentence = MaterialTheme.colorScheme.primaryContainer
    val word = MaterialTheme.colorScheme.primary
    val onWord = MaterialTheme.colorScheme.onPrimary
    val annotated = remember(text, now, sentence, word) {
        buildAnnotatedString {
            append(text)
            now?.let { (s, w) ->
                if (!s.isEmpty()) addStyle(SpanStyle(background = sentence), s.first, s.last + 1)
                if (!w.isEmpty()) addStyle(SpanStyle(background = word, color = onWord), w.first, w.last + 1)
            }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        annotated, style = style, color = color, onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().pointerInput(text, pieces) {
            detectTapGestures { at ->
                val offset = layout?.getOffsetForPosition(at) ?: return@detectTapGestures
                Timing.timeAt(pieces, offset)?.let(onSeek)
            }
        },
    )
}

/** A recording being played, shared by the player and the text that follows it. */
class Playback(file: File) {
    val player = MediaPlayer()
    var prepared by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var position by mutableIntStateOf(0)
    var durationMs by mutableStateOf<Long?>(null)
        private set

    init {
        runCatching {
            player.setDataSource(file.path)
            player.setOnCompletionListener { playing = false; position = 0 }
            player.prepare()
            prepared = true
            durationMs = player.duration.toLong()
        }
    }

    fun toggle() {
        if (!prepared) return
        if (playing) player.pause() else player.start()
        playing = !playing
    }

    fun seek(ms: Int) {
        if (prepared) player.seekTo(ms)
        position = ms
    }

    fun playFrom(ms: Long) {
        if (!prepared) return
        seek(ms.toInt().coerceIn(0, player.duration.coerceAtLeast(0)))
        if (!playing) toggle()
    }

    fun release() = player.release()
}

@Composable
fun rememberPlayback(file: File): Playback {
    val playback = remember(file) { Playback(file) }
    DisposableEffect(playback) { onDispose { playback.release() } }
    LaunchedEffect(playback, playback.playing) {
        while (playback.playing) {
            playback.position = runCatching { playback.player.currentPosition }.getOrDefault(playback.position)
            delay(POSITION_MS)
        }
    }
    return playback
}

private const val POSITION_MS = 100L

/** Plays the recording, with a seek bar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Player(playback: Playback) {
    var dragging by remember(playback) { mutableFloatStateOf(-1f) }
    val total = (playback.durationMs ?: 1L).coerceAtLeast(1)
    val slider = remember(playback) { SliderState(0f) }
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(enabled = playback.prepared, onClick = { playback.toggle() }) {
                Icon(
                    if (playback.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(if (playback.playing) R.string.pause else R.string.play),
                )
            }
            Spacer(Modifier.width(8.dp))
            LaunchedEffect(playback.position, dragging, total) { if (dragging < 0) slider.value = playback.position / total.toFloat() }
            Slider(
                state = slider,
                onValueChange = { dragging = it; slider.value = it },
                onValueChangeFinished = {
                    playback.seek((dragging * total).toInt())
                    dragging = -1f
                },
                enabled = playback.prepared,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(playback.position.toLong()), style = MaterialTheme.typography.labelMedium)
        }
    }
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

/**
 * Keeps the title and text written by keyboard. The search index follows (the words at once,
 * the meaning once the search model has read it again); the category, tags, to-dos and
 * reminders stay as they are (docs/design.md, "Editing a note").
 */
private fun saveEdit(context: android.content.Context, note: Note, title: String, body: String) {
    val bodyChanged = body != note.displayBody.trim()
    context.store.update(note.id) {
        it.copy(
            title = title,
            body = if (bodyChanged) body else it.body,
            // Text written by hand isn't written over when the model tidies the notes it hasn't
            tidied = it.tidied || (bodyChanged && body.isNotBlank()),
        )
    }
    ProcessingService.start(context) // search by meaning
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
