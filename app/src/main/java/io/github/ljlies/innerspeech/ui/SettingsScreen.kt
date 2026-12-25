// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.ljlies.innerspeech.BuildConfig
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Bench
import io.github.ljlies.innerspeech.ai.ModelDownloadService
import io.github.ljlies.innerspeech.ai.Model
import io.github.ljlies.innerspeech.data.Backup
import io.github.ljlies.innerspeech.data.Stage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.ljlies.innerspeech.store
import io.github.ljlies.innerspeech.transcribe.EngineInfo
import io.github.ljlies.innerspeech.transcribe.EngineTest
import io.github.ljlies.innerspeech.transcribe.Engines
import io.github.ljlies.innerspeech.transcribe.NoteLanguages
import io.github.ljlies.innerspeech.transcribe.Suggestions
import io.github.ljlies.innerspeech.assist.Assistant
import io.github.ljlies.innerspeech.work.ProcessingService
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onInstructions: () -> Unit = {},
    onTimings: () -> Unit = {},
    onAssistant: () -> Unit = {},
) {
    val context = LocalContext.current
    val s = remember { Settings(context) }
    val scope = rememberCoroutineScope()
    var engines by remember { mutableStateOf(Engines.list(context)) }
    var engineId by remember { mutableStateOf(s.engine) }
    var language by remember { mutableStateOf(s.noteLanguage) }
    var recordOnOpen by remember { mutableStateOf(s.recordOnOpen) }
    var tidy by remember { mutableStateOf(s.tidy) }
    var actions by remember { mutableStateOf(s.actions) }
    var nightStart by remember { mutableStateOf(s.nightStart) }
    var nightEnd by remember { mutableStateOf(s.nightEnd) }
    var processor by remember { mutableStateOf(s.processor) }
    val benchState by Bench.runner(context).state.collectAsState()
    var smartSearch by remember { mutableStateOf(s.smartSearch) }
    var speakAnswers by remember { mutableStateOf(s.speakAnswers) }
    var asked by remember { mutableStateOf<Model?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var testResult by remember { mutableStateOf<EngineTest.Outcome?>(null) }
    var testing by remember { mutableStateOf(false) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupResult by remember { mutableStateOf<BackupOutcome?>(null) }
    val exportTo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        backupBusy = true
        scope.launch {
            backupResult = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri)!!.use { Backup.export(context.store, it) } }
                    .fold({ BackupOutcome.Exported(it) }, { BackupOutcome.Failed(it) })
            }
            backupBusy = false
        }
    }
    val importFrom = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        backupBusy = true
        scope.launch {
            backupResult = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.use { Backup.import(context.store, it) } }
                    .fold({ BackupOutcome.Imported(it) }, { BackupOutcome.Failed(it) })
            }
            // Recordings to transcribe, notes to index
            ProcessingService.start(context)
            backupBusy = false
        }
    }
    var writerName by remember { mutableStateOf(s.writer) }
    val smallState by Model.WRITER.state.collectAsState()
    val largeState by Model.WRITER_LARGE.state.collectAsState()
    val active = remember(writerName, smallState, largeState) { Model.writer(context) }
    val writer = if (active == Model.WRITER) smallState else largeState
    val searcher by Model.SEARCH.state.collectAsState()
    val notes by context.store.notes.collectAsState()
    val untidied = notes.count { it.stage == Stage.DONE && !it.tidied && it.transcript.isNotBlank() }
    LifecycleResumeEffect(Unit) {
        engines = Engines.list(context)
        Model.refreshAll(context)
        onPauseOrDispose { }
    }
    val engine = engines.firstOrNull { it.id == engineId }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings), onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            SectionTitle(stringResource(R.string.settings_speech))
            Row2(
                stringResource(R.string.settings_engine),
                engine?.let { engineLabel(it) } ?: stringResource(if (engines.isEmpty()) R.string.settings_engine_none_installed else R.string.settings_engine_none),
            ) { dialog = "engine" }
            if (engine != null) Row2(stringResource(R.string.settings_engine_test), stringResource(R.string.settings_engine_test_desc)) {
                testing = true
                scope.launch {
                    testResult = EngineTest.run(context, engine, language)
                    testing = false
                }
            }
            Row2(stringResource(R.string.settings_note_language), noteLanguageName(language)) { dialog = "language" }
            Text(
                stringResource(R.string.engine_suggest), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
            )
            val installedApps = remember(engines) { Suggestions.APPS.filter { Suggestions.installed(context, it.pkg) }.map { it.pkg }.toSet() }
            EngineSuggestions({ it in installedApps }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

            SectionTitle(stringResource(R.string.settings_assistant))
            Text(
                stringResource(R.string.settings_assistant_desc), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            ModelRow(
                Model.WRITER, smallState, onDownload = { asked = Model.WRITER; dialog = "download" },
                onCancel = { ModelDownloadService.cancel(context) }, onDelete = { asked = Model.WRITER; dialog = "delete_model" },
            )
            ModelRow(
                Model.WRITER_LARGE, largeState, onDownload = { asked = Model.WRITER_LARGE; dialog = "download" },
                onCancel = { ModelDownloadService.cancel(context) }, onDelete = { asked = Model.WRITER_LARGE; dialog = "delete_model" },
                note = stringResource(R.string.model_large_note),
            )
            if (smallState is Model.State.Installed && largeState is Model.State.Installed) Row2(
                stringResource(R.string.settings_writer), active.title,
            ) { dialog = "writer" }
            // Where the model runs: next to the models, where it's looked for (LjL, 2026-12-13)
            if (writer is Model.State.Installed) Row2(
                stringResource(R.string.settings_processor),
                processorSummary(processor, (benchState as? Bench.State.Done)?.result ?: remember(benchState) { Bench.saved(context) }),
            ) { dialog = "processor" }
            SwitchRow(stringResource(R.string.settings_tidy), stringResource(R.string.settings_tidy_desc), tidy) {
                tidy = it
                s.tidy = it
            }
            SwitchRow(stringResource(R.string.settings_actions), stringResource(R.string.settings_actions_desc), actions) {
                actions = it
                s.actions = it
            }
            // When night is: reminders that would ring then move to the day or wait to be checked (G3)
            Row2(stringResource(R.string.settings_night), stringResource(R.string.settings_night_desc, clockText(context, nightStart), clockText(context, nightEnd))) {
                dialog = "night_start"
            }
            Row2(
                stringResource(R.string.settings_instructions),
                stringResource(if (s.writingStyle == null) R.string.settings_instructions_default else R.string.settings_instructions_custom),
                onClick = onInstructions,
            )
            if (writer is Model.State.Installed && tidy && untidied > 0) Row2(
                stringResource(R.string.settings_tidy_all), pluralStringResource(R.plurals.settings_tidy_all_desc, untidied, untidied),
            ) { ProcessingService.tidyAll(context) }

            SectionTitle(stringResource(R.string.settings_phone_assistant))
            val assistantOn = remember(engines) { Assistant.isOn(context) }
            val assistantChosen = remember(engines) { Assistant.isDefault(context) }
            Row2(
                stringResource(R.string.assistant_switch),
                stringResource(
                    when {
                        !assistantOn -> R.string.settings_phone_assistant_off
                        assistantChosen -> R.string.settings_phone_assistant_on
                        else -> R.string.settings_phone_assistant_not_chosen
                    },
                ),
                onClick = onAssistant,
            )

            SectionTitle(stringResource(R.string.settings_search))
            Text(
                stringResource(R.string.settings_search_desc), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            ModelRow(
                Model.SEARCH, searcher, onDownload = { asked = Model.SEARCH; dialog = "download" },
                onCancel = { ModelDownloadService.cancel(context) }, onDelete = { asked = Model.SEARCH; dialog = "delete_model" },
            )
            SwitchRow(stringResource(R.string.settings_smart_search), stringResource(R.string.settings_smart_search_desc), smartSearch) {
                smartSearch = it
                s.smartSearch = it
                if (it) ProcessingService.start(context) // index what isn't yet
            }
            Row2(stringResource(R.string.settings_speak_answers), speakLabel(speakAnswers)) { dialog = "speak_answers" }

            SectionTitle(stringResource(R.string.settings_backup))
            Row2(stringResource(R.string.settings_export), stringResource(R.string.settings_export_desc)) {
                exportTo.launch("InnerSpeech-" + java.time.LocalDate.now() + ".zip")
            }
            Row2(stringResource(R.string.settings_import), stringResource(R.string.settings_import_desc)) {
                importFrom.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed"))
            }

            SectionTitle(stringResource(R.string.settings_general))
            SwitchRow(stringResource(R.string.settings_record_on_open), stringResource(R.string.settings_record_on_open_desc), recordOnOpen) {
                recordOnOpen = it
                s.recordOnOpen = it
            }
            Row2(stringResource(R.string.settings_language), languageLabel()) { dialog = "app_language" }
            Row2(stringResource(R.string.timings_title), stringResource(R.string.settings_timings_desc), onClick = onTimings)
            Row2(stringResource(R.string.about_title), stringResource(R.string.settings_about_desc), onClick = onAbout)
            Spacer(Modifier.size(24.dp))
        }
    }

    when (dialog) {
        "night_start" -> TimeDialog(stringResource(R.string.settings_night_start), nightStart) {
            if (it != null) { nightStart = it; s.nightStart = it }
            dialog = if (it != null) "night_end" else null
        }
        "night_end" -> TimeDialog(stringResource(R.string.settings_night_end), nightEnd) {
            if (it != null) { nightEnd = it; s.nightEnd = it }
            dialog = null
        }
        "engine" -> EngineDialog(engines, engineId) { picked ->
            dialog = null
            if (picked != null) {
                engineId = picked.id
                s.engine = picked.id
                // Notes waiting for an engine can now be transcribed
                ProcessingService.start(context)
            }
        }
        "processor" -> ProcessorDialog(processor, onChoice = { processor = it; s.processor = it }, onDismiss = { dialog = null })
        "language" -> {
            // What the chosen engine says it knows; every language when it doesn't say
            val offered by produceState<List<String>?>(null, engineId) { value = NoteLanguages.offered(context, engine) }
            val locales = LocalConfiguration.current.locales
            offered?.let { tags ->
                val (ordered, chosen) = NoteLanguages.arrange(tags, language, List(locales.size()) { locales[it] }, locales[0])
                ChoiceDialog(stringResource(R.string.settings_note_language), listOf("") + ordered, chosen, { noteLanguageName(it, ordered) }) {
                    language = it
                    s.noteLanguage = it
                    dialog = null
                }
            }
        }
        "speak_answers" -> ChoiceDialog(stringResource(R.string.settings_speak_answers), Settings.SPEAK_CHOICES, speakAnswers, { speakLabel(it) }) {
            speakAnswers = it
            s.speakAnswers = it
            dialog = null
        }
        "app_language" -> {
            ChoiceDialog(stringResource(R.string.settings_language), listOf("") + BuildConfig.APP_LANGUAGES, appLanguage(), { appLanguageName(it) }) {
                dialog = null
                AppCompatDelegate.setApplicationLocales(
                    if (it.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(it),
                )
            }
        }
        "writer" -> ChoiceDialog(stringResource(R.string.settings_writer), Model.WRITERS.map { it.name }, writerName, { n -> Model.WRITERS.first { it.name == n }.title }) {
            writerName = it
            s.writer = it
            dialog = null
        }
        "download" -> asked?.let { m ->
            ConfirmDialog(
                stringResource(
                    when {
                        m !in Model.WRITERS -> R.string.download_confirm_search
                        m.cacheRoom(context) == 0L -> R.string.download_confirm_no_cache
                        else -> R.string.download_confirm
                    },
                    m.title, ModelDownloadService.size(m.size), ModelDownloadService.size(m.cacheBytes),
                ),
                yes = stringResource(R.string.download),
                onYes = { dialog = null; ModelDownloadService.start(context, m) }, onNo = { dialog = null },
            )
        }
        "delete_model" -> asked?.let { m ->
            ConfirmDialog(
                stringResource(if (m in Model.WRITERS) R.string.delete_model_confirm else R.string.delete_search_model_confirm),
                yes = stringResource(R.string.delete),
                onYes = { dialog = null; m.delete(context) }, onNo = { dialog = null },
            )
        }
    }
    if (backupBusy) AlertDialog(
        onDismissRequest = {},
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
                Text(stringResource(R.string.backup_working))
            }
        },
        confirmButton = {},
    )
    backupResult?.let { result ->
        AlertDialog(
            onDismissRequest = { backupResult = null },
            text = { Text(backupText(result)) },
            confirmButton = { TextButton(onClick = { backupResult = null }) { Text(stringResource(R.string.ok)) } },
        )
    }
    if (testing) AlertDialog(
        onDismissRequest = {},
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(24.dp))
                Spacer(Modifier.width(16.dp))
                Text(stringResource(R.string.test_running))
            }
        },
        confirmButton = {},
    )
    testResult?.let { result ->
        AlertDialog(
            onDismissRequest = { testResult = null },
            title = { Text(stringResource(if (result is EngineTest.Outcome.Passed) R.string.test_passed_title else R.string.test_failed_title)) },
            text = { Text(testText(result)) },
            confirmButton = { TextButton(onClick = { testResult = null }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

private sealed interface BackupOutcome {
    data class Exported(val notes: Int) : BackupOutcome
    data class Imported(val result: Backup.Result) : BackupOutcome
    data class Failed(val error: Throwable) : BackupOutcome
}

@Composable
private fun backupText(o: BackupOutcome): String = when (o) {
    is BackupOutcome.Exported -> pluralStringResource(R.plurals.backup_exported, o.notes, o.notes)
    is BackupOutcome.Imported -> pluralStringResource(R.plurals.backup_imported, o.result.added, o.result.added) +
        if (o.result.skipped > 0) "\n" + pluralStringResource(R.plurals.backup_skipped, o.result.skipped, o.result.skipped) else ""
    is BackupOutcome.Failed -> when (o.error) {
        is IllegalArgumentException, is org.json.JSONException, is java.util.zip.ZipException -> stringResource(R.string.backup_not_ours)
        else -> stringResource(R.string.backup_failed, o.error.message ?: o.error.toString())
    }
}

@Composable
private fun testText(result: EngineTest.Outcome): String = when (result) {
    is EngineTest.Outcome.Passed -> stringResource(R.string.test_passed, result.heard)
    is EngineTest.Outcome.UsedMicrophone -> stringResource(R.string.test_used_mic)
    is EngineTest.Outcome.Mismatch -> stringResource(R.string.test_mismatch, result.expected, result.heard.ifBlank { "—" })
    is EngineTest.Outcome.Failed -> stringResource(R.string.test_error, result.message)
    EngineTest.Outcome.NoSpeechSynthesis -> stringResource(R.string.test_no_tts)
}

@Composable
private fun ModelRow(which: Model, model: Model.State, onDownload: () -> Unit, onCancel: () -> Unit, onDelete: () -> Unit, note: String? = null) {
    SoftCard(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
        Text(which.title, style = MaterialTheme.typography.titleMedium)
        if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        when (model) {
            Model.State.Missing -> {
                Text(stringResource(R.string.model_missing, ModelDownloadService.size(which.size)), style = MaterialTheme.typography.bodyMedium)
                FilledTonalButton(onClick = onDownload) { Text(stringResource(R.string.download)) }
            }
            is Model.State.Downloading -> {
                Text(
                    stringResource(R.string.model_downloading, ModelDownloadService.size(model.bytes), ModelDownloadService.size(model.total)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                LinearProgressIndicator(
                    progress = { if (model.total > 0) model.bytes.toFloat() / model.total else 0f },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            }
            Model.State.Verifying -> {
                Text(stringResource(R.string.model_verifying), style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            is Model.State.Failed -> {
                Text(stringResource(R.string.model_failed, model.message), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                FilledTonalButton(onClick = onDownload) { Text(stringResource(R.string.retry)) }
            }
            Model.State.Installed -> {
                val context = LocalContext.current
                val cache = remember { which.cacheSize(context) }
                Text(
                    if (cache > 0) stringResource(R.string.model_installed_cache, ModelDownloadService.size(which.size), ModelDownloadService.size(cache))
                    else stringResource(R.string.model_installed, ModelDownloadService.size(which.size)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (cache == 0L && !remember { which.cacheFits(context) }) Text(
                    stringResource(R.string.model_no_cache_room, ModelDownloadService.size(which.cacheBytes + Model.RESERVE_BYTES)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                )
                OutlinedButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun EngineDialog(engines: List<EngineInfo>, selected: String?, onPick: (EngineInfo?) -> Unit) {
    AlertDialog(
        onDismissRequest = { onPick(null) },
        title = { Text(stringResource(R.string.settings_engine)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (engines.isEmpty()) Text(stringResource(R.string.engine_suggest))
                if (engines.isEmpty()) EngineSuggestions({ false })
                for (e in engines) Row(
                    Modifier.fillMaxWidth().selectable(selected = e.id == selected, onClick = { onPick(e) }).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = e.id == selected, onClick = { onPick(e) })
                    Column {
                        Text(engineLabel(e), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            stringResource(if (e.kind == EngineInfo.Kind.OPEN_TRANSCRIBE) R.string.engine_kind_open else R.string.engine_kind_android),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(null) }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun engineLabel(e: EngineInfo): String =
    if (e.kind == EngineInfo.Kind.RECOGNIZER && e.component == null) stringResource(R.string.engine_default) else e.label

@Composable
private fun speakLabel(choice: String): String = stringResource(
    when (choice) {
        Settings.SPEAK_ALWAYS -> R.string.settings_speak_always
        Settings.SPEAK_NEVER -> R.string.settings_speak_never
        else -> R.string.settings_speak_voice
    },
)

@Composable
private fun noteLanguageName(tag: String, among: List<String> = emptyList()): String =
    if (tag.isEmpty()) stringResource(R.string.note_language_auto) else NoteLanguages.label(tag, among)

@Composable
private fun appLanguageName(tag: String): String =
    if (tag.isEmpty()) stringResource(R.string.language_system) else NoteLanguages.label(tag, BuildConfig.APP_LANGUAGES.toList())

/** The app language picked, one of [BuildConfig.APP_LANGUAGES], or "" to follow the phone. */
private fun appLanguage(): String {
    val picked = AppCompatDelegate.getApplicationLocales()[0] ?: return ""
    return BuildConfig.APP_LANGUAGES.firstOrNull { it == picked.toLanguageTag() }
        ?: BuildConfig.APP_LANGUAGES.firstOrNull { Locale.forLanguageTag(it).language == picked.language }
        ?: ""
}

@Composable
private fun languageLabel(): String = appLanguageName(appLanguage())

/** A time of day, given as minutes from midnight, as the phone writes times ("23:00", "11:00 PM"). */
private fun clockText(context: android.content.Context, minutes: Int): String =
    android.text.format.DateFormat.getTimeFormat(context).format(
        java.util.Date.from(java.time.LocalDate.now().atTime(minutes / 60, minutes % 60).atZone(java.time.ZoneId.systemDefault()).toInstant()),
    )

/** Asks for a time of day; [onDone] gets it as minutes from midnight, or null if cancelled. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, minutes: Int, onDone: (Int?) -> Unit) {
    val context = LocalContext.current
    val time = androidx.compose.material3.rememberTimePickerState(minutes / 60, minutes % 60, android.text.format.DateFormat.is24HourFormat(context))
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(title) },
        text = { androidx.compose.material3.TimePicker(time) },
        confirmButton = { TextButton(onClick = { onDone(time.hour * 60 + time.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(R.string.cancel)) } },
    )
}
