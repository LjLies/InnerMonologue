// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.ljlies.innerspeech.MainActivity
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.AskPrompt
import io.github.ljlies.innerspeech.ai.Asker
import io.github.ljlies.innerspeech.ai.Model
import io.github.ljlies.innerspeech.data.Kind
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.NoteStore
import io.github.ljlies.innerspeech.data.Reminder
import io.github.ljlies.innerspeech.data.Search
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.data.Todo
import io.github.ljlies.innerspeech.record.RecordingService
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.transcribe.Engines
import io.github.ljlies.innerspeech.transcribe.Suggestions
import io.github.ljlies.innerspeech.voice.Speaker
import io.github.ljlies.innerspeech.work.ProcessingService
import io.github.ljlies.innerspeech.work.Work
import kotlinx.coroutines.delay

@Composable
fun NotesScreen(onRecord: () -> Unit, onOpen: (Long) -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val store = context.store
    val notes by store.notes.collectAsState()
    val work by ProcessingService.work.collectAsState()
    val writer by Model.writer(context).state.collectAsState()
    val searcher by Model.SEARCH.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var todoView by rememberSaveable { mutableStateOf(false) }
    val todos by store.activeTodos.collectAsState()
    val reminders by store.activeReminders.collectAsState()
    val settings = remember { Settings(context) }
    var resumed by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumed++ // a speech app may have been installed meanwhile
        onPauseOrDispose { }
    }
    val noEngine = remember(notes, resumed) { Engines.find(context, settings.engine) == null }
    val anyEngine = remember(resumed) { Suggestions.APPS.any { Suggestions.installed(context, it.pkg) } }
    val found by produceState<Search.Results?>(null, query, notes) {
        if (query.isBlank()) {
            value = null
            return@produceState
        }
        delay(SEARCH_DELAY_MS) // while typing
        value = Search.run(context, query)
    }
    val (shown, related) = remember(notes, found, category) {
        // Voice commands ("cross off the books") aren't notes: they show on what they crossed off
        val byId = notes.filter { it.kind == Kind.NOTE }.associateBy { it.id }
        fun pick(ids: List<Long>) = ids.mapNotNull { byId[it] }.filter { category == null || it.category == category }
        found?.let { pick(it.exact) to pick(it.related + it.partial) } ?: (byId.values.filter { category == null || it.category == category } to emptyList())
    }
    // A question asked by voice, or sent with the keyboard's search key, is answered at once
    var autoAsk by remember { mutableStateOf(false) }
    // Spoken, so the answer may be read aloud ("Read answers aloud": only when asked by voice)
    var askedByVoice by remember { mutableStateOf(false) }
    val canAsk = writer is Model.State.Installed
    val askState by Asker.state.collectAsState()
    LaunchedEffect(found) {
        val results = found
        if (autoAsk && results != null && canAsk && AskPrompt.isQuestion(query)) {
            autoAsk = false
            Asker.ask(context, query, results, byVoice = askedByVoice)
        }
    }
    val voiceSearch = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
                query = it
                todoView = false
                autoAsk = true
                askedByVoice = true
            }
        }
    }
    val searchIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .apply { settings.noteLanguage.ifBlank { null }?.let { putExtra(RecognizerIntent.EXTRA_LANGUAGE, it) } }
    }
    val canVoiceSearch = remember { searchIntent.resolveActivity(context.packageManager) != null }
    val searchPrompt = stringResource(R.string.search_voice_prompt)
    val askPrompt = stringResource(R.string.ask_voice_prompt)
    // Kept while a note is open, so the list comes back where it was
    val listState = rememberLazyListState()
    // A tag tapped in a note: search all the notes for it, back at the top so the search shows
    val searchRequested by MainActivity.search.collectAsState()
    LaunchedEffect(searchRequested) {
        searchRequested?.let {
            MainActivity.search.value = null
            query = it
            category = null
            todoView = false
            askedByVoice = false
            listState.scrollToItem(0)
        }
    }
    // The "Ask your notes" shortcut
    val askRequested by MainActivity.ask.collectAsState()
    LaunchedEffect(askRequested) {
        if (askRequested) {
            MainActivity.ask.value = false
            if (canVoiceSearch) voiceSearch.launch(Intent(searchIntent).putExtra(RecognizerIntent.EXTRA_PROMPT, askPrompt))
        }
    }

    val todoActions = remember { StoreTodoActions(context, onOpen) }
    NotesScaffold(
        todoView = if (todoView) {
            { todoItems(notes, todos, reminders, todoActions) }
        } else null,
        todoCount = remember(todos, reminders) { todos.count { it.done == null } + reminders.count { it.open } },
        onTodoView = { todoView = it },
        todosOf = { id -> todos.filter { it.noteId == id } to reminders.filter { it.noteId == id } },
        answer = if (canAsk && query.isNotBlank() && AskPrompt.isQuestion(query)) {
            {
                AnswerCard(askState?.takeIf { it.question == query }, notes, onAsk = { Asker.ask(context, query, found) }, onOpen = onOpen, showProgress = false)
            }
        } else null,
        answering = askState?.takeIf { it.question == query }.let {
            it is Asker.State.Preparing || it is Asker.State.Answering || (it is Asker.State.Answered && it.searching)
        },
        onSearchKey = { if (canAsk && AskPrompt.isQuestion(query)) { if (found != null) Asker.ask(context, query, found) else autoAsk = true } },
        notes = shown,
        related = related,
        allNotes = notes,
        work = work,
        query = query,
        onQuery = {
            query = it
            askedByVoice = false
            Speaker.stop()
            if (it.isNotEmpty()) todoView = false
        },
        category = category,
        onCategory = { category = it },
        showEngineSetup = noEngine,
        engineInstalled = { pkg -> anyEngine && Suggestions.installed(context, pkg) },
        suggestEngines = !anyEngine,
        showModelSetup = settings.tidy && writer !is Model.State.Installed,
        modelDownloading = writer.busy,
        showSearchSetup = settings.smartSearch && writer is Model.State.Installed && searcher !is Model.State.Installed && !searcher.busy,
        onVoiceSearch = if (canVoiceSearch) {
            { voiceSearch.launch(Intent(searchIntent).putExtra(RecognizerIntent.EXTRA_PROMPT, searchPrompt)) }
        } else null,
        onRecord = onRecord,
        onOpen = onOpen,
        onSettings = onSettings,
        listState = listState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScaffold(
    /** The answer to a question, above the notes found. */
    answer: (@Composable () -> Unit)? = null,
    /** Gemma is reading the notes to answer: a spinner in the search box. */
    answering: Boolean = false,
    onSearchKey: () -> Unit = {},
    /** The to-do list, when it's shown instead of the notes. */
    todoView: (LazyListScope.() -> Unit)? = null,
    todoCount: Int = 0,
    onTodoView: (Boolean) -> Unit = {},
    todosOf: (Long) -> Pair<List<Todo>, List<Reminder>> = { emptyList<Todo>() to emptyList() },
    notes: List<Note>,
    related: List<Note> = emptyList(),
    allNotes: List<Note>,
    work: Work?,
    query: String,
    onQuery: (String) -> Unit,
    category: String?,
    onCategory: (String?) -> Unit,
    showEngineSetup: Boolean,
    engineInstalled: (String) -> Boolean = { false },
    /** No known speech app is installed: list them on the setup card. */
    suggestEngines: Boolean = false,
    showModelSetup: Boolean,
    modelDownloading: Boolean,
    showSearchSetup: Boolean = false,
    onVoiceSearch: (() -> Unit)?,
    onRecord: () -> Unit,
    onOpen: (Long) -> Unit,
    onSettings: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
) {
    val categories = remember(allNotes) { NoteStore.categoriesOf(allNotes) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onRecord,
                icon = { Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(28.dp)) },
                text = { Text(stringResource(R.string.speak), style = MaterialTheme.typography.titleMedium) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
            // The to-do view's cards are made of one item per row, so there the list puts no space
            // between items, and the search and the chips keep theirs as padding
            verticalArrangement = Arrangement.spacedBy(if (todoView != null) 0.dp else 12.dp),
        ) {
            val gap = Modifier.padding(bottom = if (todoView != null) 12.dp else 0.dp)
            if (allNotes.isNotEmpty()) item {
                Box(gap) { SearchField(query, onQuery, onVoiceSearch, onSearchKey, answering = answering) }
            }
            if (categories.isNotEmpty() || todoCount > 0 || todoView != null) item {
                LazyRow(gap, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = todoView != null, onClick = { onTodoView(todoView == null) },
                            label = { Text(if (todoCount > 0) stringResource(R.string.todo_chip_count, todoCount) else stringResource(R.string.todo_chip)) },
                            leadingIcon = { Icon(Icons.Filled.Checklist, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = todoView == null && category == null,
                            onClick = { onTodoView(false); onCategory(null) }, label = { Text(stringResource(R.string.all_notes)) },
                        )
                    }
                    items(categories) { c ->
                        FilterChip(
                            selected = todoView == null && category == c,
                            onClick = { onTodoView(false); onCategory(if (category == c && todoView == null) null else c) },
                            label = { Text(c) },
                        )
                    }
                }
            }
            if (todoView != null) {
                todoView()
                return@LazyColumn
            }
            if (showEngineSetup) item {
                SoftCard(container = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(stringResource(R.string.setup_engine_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    Text(stringResource(R.string.setup_engine), color = MaterialTheme.colorScheme.onTertiaryContainer)
                    if (suggestEngines) {
                        Text(stringResource(R.string.engine_suggest), color = MaterialTheme.colorScheme.onTertiaryContainer)
                        EngineSuggestions(engineInstalled, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    FilledTonalButton(onClick = onSettings) { Text(stringResource(R.string.setup_open_settings)) }
                }
            }
            if (showModelSetup) item {
                SoftCard(container = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(R.string.setup_model_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        stringResource(if (modelDownloading) R.string.setup_model_downloading else R.string.setup_model),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    if (!modelDownloading) FilledTonalButton(onClick = onSettings) { Text(stringResource(R.string.setup_open_settings)) }
                }
            }
            if (showSearchSetup) item {
                SoftCard(container = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(stringResource(R.string.setup_search_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(stringResource(R.string.setup_search), color = MaterialTheme.colorScheme.onSecondaryContainer)
                    FilledTonalButton(onClick = onSettings) { Text(stringResource(R.string.setup_open_settings)) }
                }
            }
            if (allNotes.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(top = 48.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stringResource(R.string.empty_text), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                }
            }
            if (answer != null) item { answer() }
            if (allNotes.isNotEmpty() && notes.isEmpty() && related.isEmpty()) item {
                Text(
                    stringResource(R.string.search_nothing), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp),
                )
            }
            items(notes, key = { it.id }) { note ->
                NoteCard(note, work?.takeIf { it.noteId == note.id }, todosOf(note.id)) { onOpen(note.id) }
            }
            if (related.isNotEmpty()) {
                item { SectionTitle(stringResource(R.string.search_related)) }
                items(related, key = { "related-${it.id}" }) { note ->
                    NoteCard(note, work?.takeIf { it.noteId == note.id }, todosOf(note.id)) { onOpen(note.id) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String, onQuery: (String) -> Unit, onVoiceSearch: (() -> Unit)?, onSearchKey: () -> Unit, answering: Boolean = false,
) {
    TextField(
        value = query,
        // A question is one line of text even when it wraps: a pasted line break becomes a space
        onValueChange = { onQuery(it.replace('\n', ' ')) },
        modifier = Modifier.fillMaxWidth(),
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // While Gemma reads the notes, a spinner where the clear button is (LjL, 20 December)
                if (answering) {
                    val reading = stringResource(R.string.ask_thinking)
                    Box(Modifier.size(48.dp).semantics { contentDescription = reading }, contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                }
                if (onVoiceSearch != null) IconButton(onClick = onVoiceSearch) {
                    Icon(Icons.Filled.Mic, contentDescription = stringResource(R.string.search_voice))
                }
            }
        },
        // A long question wraps instead of scrolling sideways: in a one-line field the cursor
        // handle can't be dragged past the clear and mic buttons, so the hidden part was out of reach.
        // The keyboard still shows its search key, since the field asks for that action.
        maxLines = 4,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearchKey() }),
        shape = MaterialTheme.shapes.extraLarge,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

@Composable
fun NoteCard(note: Note, work: Work?, todos: Pair<List<Todo>, List<Reminder>> = emptyList<Todo>() to emptyList(), onClick: () -> Unit) {
    // While the model writes the note, its title and text appear here as they grow
    val live = LiveNote(note, work)
    SoftCard(onClick = onClick, modifier = Modifier.animateContentSize()) {
        Text(
            live.title.ifBlank { stringResource(R.string.untitled) },
            style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fadeInWhen(live.liveTitle),
        )
        val snippet = remember(live.body) { snippet(live.body) }
        WritingText(live.writing) {
            if (snippet.isNotBlank()) Text(
                snippet, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.fadeInWhen(live.liveBody),
            )
        }
        StatusLine(note, work)
        val counted = expected(note, work)
        if (counted != null) SkeletonSummary(counted.first, counted.second) else TodoSummary(todos.first, todos.second)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatWhen(note.created) + "  ·  " + formatDuration(note.durationMs),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (note.category.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Label(note.category)
            }
        }
    }
}

/** What's happening to the note, if anything. */
@Composable
fun StatusLine(note: Note, work: Work?) {
    val text = when {
        work?.step == Work.Step.TRANSCRIBING -> stringResource(R.string.status_transcribing)
        work != null -> null // In-place writing and action placeholders
        note.problem == RecordingService.NO_ENGINE -> stringResource(R.string.status_no_engine)
        note.problem != null -> note.problem
        note.stage == Stage.TRANSCRIBING -> stringResource(R.string.status_waiting_transcription)
        note.stage == Stage.RECORDING -> stringResource(R.string.status_recording)
        note.stage == Stage.DONE && note.transcript.isBlank() -> stringResource(R.string.status_nothing_heard)
        else -> null
    } ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (work != null) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        val isProblem = work == null && note.problem != null
        Text(
            text, style = MaterialTheme.typography.labelLarge,
            color = if (isProblem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The text of a note as a plain run, for a preview. */
private fun snippet(body: String): String =
    body.lines().map { it.trim().removePrefix("- ").removePrefix("#").trim() }.filter { it.isNotEmpty() }
        .joinToString(" · ").replace("**", "")

private const val SEARCH_DELAY_MS = 300L

/** A download in progress or being checked. */
val Model.State.busy: Boolean get() = this is Model.State.Downloading || this is Model.State.Verifying

/** The answer to a question asked of the notes, with the notes it came from. */
@Composable
fun AnswerCard(
    state: Asker.State?, notes: List<Note>, onAsk: () -> Unit, onOpen: (Long) -> Unit,
    /** Whether the card shows that Gemma is reading; not where the search box has its spinner. */
    showProgress: Boolean = true,
) {
    SoftCard(container = MaterialTheme.colorScheme.primaryContainer) {
        val on = MaterialTheme.colorScheme.onPrimaryContainer
        // "There are no reminders or notes from that time" needs no "other notes were read" above it
        state?.time?.let { AskedTimeline(it, on, sayOutside = !(it.empty && state is Asker.State.NotFound)) }
        when (state) {
            null -> {
                Text(stringResource(R.string.ask_offer), style = MaterialTheme.typography.bodyMedium, color = on)
                FilledTonalButton(onClick = onAsk) { Text(stringResource(R.string.ask_button)) }
            }
            is Asker.State.Preparing, is Asker.State.Answering -> {
                if (showProgress) Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ask_thinking), style = MaterialTheme.typography.labelLarge, color = on)
                }
                val text = (state as? Asker.State.Answering)?.text.orEmpty()
                if (text.isNotBlank()) {
                    Text(text, style = MaterialTheme.typography.bodyLarge, color = on)
                } else if (!showProgress) {
                    CompositionLocalProvider(LocalContentColor provides on) { PendingLines(2, stringResource(R.string.ask_thinking)) }
                }
            }
            is Asker.State.Answered -> {
                val context = LocalContext.current
                val speaking by Speaker.speaking.collectAsState()
                Row(verticalAlignment = Alignment.Top) {
                    Text(state.text, style = MaterialTheme.typography.bodyLarge, color = on, modifier = Modifier.weight(1f))
                    IconButton(onClick = { if (speaking) Speaker.stop() else Speaker.speak(context, state.text) }) {
                        Icon(
                            if (speaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(if (speaking) R.string.speak_stop else R.string.speak_answer),
                            tint = on,
                        )
                    }
                }
            }
            is Asker.State.NotFound -> Text(stringResource(state.message), style = MaterialTheme.typography.bodyMedium, color = on)
            is Asker.State.Failed -> Text(stringResource(R.string.ask_failed, state.message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        val shown = when (state) {
            is Asker.State.Preparing, is Asker.State.Answering -> AnswerNotes(state.time?.candidates.orEmpty(), chosen = false)
            is Asker.State.Answered -> AnswerNotes(state.notes, chosen = true)
            else -> AnswerNotes(emptyList(), chosen = true)
        }
        // With a time, the place is kept from the start, for the notes to fade in and out of
        if (state?.time != null || shown.ids.isNotEmpty()) AnswerNoteLabels(shown, notes, onOpen)
        if (state is Asker.State.Answered) {
            // It cited every note it was given: it's reading more of them
            if (state.searching) CompositionLocalProvider(LocalContentColor provides on) {
                PendingLines(1, stringResource(R.string.ask_more), Modifier.width(180.dp))
            }
            Text(stringResource(R.string.ask_caution), style = MaterialTheme.typography.labelSmall, color = on)
        }
    }
}

/** The notes under an answer. [chosen]: Gemma cited them; if not, they are all those from the time asked about. */
private data class AnswerNotes(val ids: List<Long>, val chosen: Boolean)

/**
 * The [shown] notes, cross-fading when they change. While Gemma chooses they are dimmed and can't
 * be tapped, and the chosen ones can only a moment after they're in place (LjL): a tap meant for
 * a note that was just replaced would open another.
 */
@Composable
private fun AnswerNoteLabels(shown: AnswerNotes, notes: List<Note>, onOpen: (Long) -> Unit) {
    val byId = remember(notes) { notes.associateBy { it.id } }
    AnimatedContent(
        shown, transitionSpec = { fadeIn(tween(NOTES_FADE_MS)) togetherWith fadeOut(tween(NOTES_FADE_MS)) }, label = "answer notes",
    ) { s ->
        // Nothing was there before the first ones
        var settled by remember { mutableStateOf(transition.currentState == EnterExitState.Visible) }
        LaunchedEffect(Unit) {
            delay(NOTES_FADE_MS + TAP_DELAY_MS)
            settled = true
        }
        // The ones fading out are no longer those shown
        val open = s.chosen && settled && s == shown
        Column(Modifier.fillMaxWidth().alpha(if (s.chosen) 1f else 0.5f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (id in s.ids) byId[id]?.let { n ->
                Label(n.displayTitle + "  ·  " + formatWhen(n.created), onClick = if (open) ({ onOpen(n.id) }) else null)
            }
        }
    }
}

private const val NOTES_FADE_MS = 400
private const val TAP_DELAY_MS = 300L
