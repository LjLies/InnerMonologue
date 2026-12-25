// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Reminder
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.record.RecordingState
import io.github.ljlies.innerspeech.ui.AboutScreen
import io.github.ljlies.innerspeech.ui.InnerSpeechTheme
import io.github.ljlies.innerspeech.ui.InstructionsScreen
import io.github.ljlies.innerspeech.ui.NoteScreen
import io.github.ljlies.innerspeech.ui.NotesScaffold
import io.github.ljlies.innerspeech.ui.RecordScreen
import io.github.ljlies.innerspeech.ui.SettingsScreen
import io.github.ljlies.innerspeech.ui.StoreTodoActions
import io.github.ljlies.innerspeech.ui.todoItems
import io.github.ljlies.innerspeech.work.Work
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Renders the screens to PNGs for a look; only when -Pscreenshots=DIR is given. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val hour = 3_600_000L
    private val now = System.currentTimeMillis()

    private val notes = listOf(
        Note(
            id = 4, created = now - hour / 6, durationMs = 41_000, stage = Stage.TIDYING,
            transcript = "allora ehm stavo pensando alla questione del del giardino, cioè il problema è che le piante di pomodoro l'anno scorso si sono ammalate tutte",
        ),
        Note(
            id = 3, created = now - 3 * hour, durationMs = 52_000, stage = Stage.DONE, tidied = true,
            title = "Lisbon trip in March", category = "Travel", tags = listOf("lisbon", "flights"),
            transcript = "okay so um I'm thinking about the the trip to Lisbon in March, so first thing I need to check is whether the flights from Milan are still cheap, I think last time it was like ninety euros, no wait, it was a hundred and twenty with the bag.",
            body = "- Check flight prices from Milan: last time €120 with the bag.\n- Ask Marco for the name of the hotel near Alfama.\n- Check the ID card (no passport needed for Portugal).\n- Visit the Bertrand bookshop, supposedly the oldest in the world.\n- Day trip to Sintra if the weather is fine.",
        ),
        Note(
            id = 2, created = now - 26 * hour, durationMs = 38_000, stage = Stage.DONE, tidied = true,
            title = "Note sul giardino", category = "Casa",
            transcript = "allora ehm stavo pensando alla questione del giardino",
            body = "Le piante di pomodoro l'anno scorso si sono ammalate: forse peronospora, forse troppa acqua.\n\n- Comprare un fungicida a base di rame.\n- Spostare l'orto verso il muro, dove c'è più sole.\n- Comprare una prolunga da 15 metri per il tubo dell'acqua.\n- Piantare il basilico vicino ai pomodori, come consiglia la signora Rossi.\n- Potare la rosa prima della fine di febbraio.",
        ),
        Note(
            id = 1, created = now - 5 * 24 * hour, durationMs = 12_000, stage = Stage.DONE, tidied = true,
            title = "Call the dentist", category = "Health",
            transcript = "remember to call the dentist to move the appointment to next week",
            body = "Call the dentist to move the appointment to next week.",
        ),
    )

    private fun shoot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        val dir = System.getProperty("screenshots")
        assumeTrue(dir != null)
        compose.mainClock.autoAdvance = false
        compose.setContent { InnerSpeechTheme(dark = dark) { content() } }
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir!!).mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun list(name: String, dark: Boolean = false, query: String = "", shown: List<Note> = notes, setup: Boolean = false) =
        shoot(name, dark) {
            NotesScaffold(
                notes = shown, allNotes = notes, work = Work(4, Work.Step.TIDYING), query = query, onQuery = {},
                category = null, onCategory = {}, showEngineSetup = setup, showModelSetup = setup, modelDownloading = false,
                onVoiceSearch = {}, onRecord = {}, onOpen = {}, onSettings = {},
            )
        }

    @Test fun notes() = list("1_notes")

    @Test fun notesDark() = list("1_notes_dark", dark = true)

    @Test fun search() = list("2_search", query = "fungicida", shown = notes.filter { it.id == 2L })

    @Test fun searchByMeaning() = shoot("2_search_meaning") {
        NotesScaffold(
            notes = emptyList(), related = notes.filter { it.id == 2L }, allNotes = notes, work = null,
            query = "orto e verdure", onQuery = {}, category = null, onCategory = {}, showEngineSetup = false,
            showModelSetup = false, modelDownloading = false, onVoiceSearch = {}, onRecord = {}, onOpen = {}, onSettings = {},
        )
    }

    @Test fun instructions() = shoot("8_instructions") { InstructionsScreen(onBack = {}) }

    /** The buttons' labels stay on one line with a large font (they used to wrap: "Discar/d"). */
    @Test
    @Config(fontScale = 1.3f, qualifiers = "w360dp-h780dp-xhdpi")
    fun recordingLargeFont() = shoot("4_recording_large_font", dark = true) {
        RecordScreen(
            RecordingState(phase = RecordingState.Phase.RECORDING, noteId = 5, startedAt = SystemClock.elapsedRealtime() - 2_000, transcribing = true),
            onDone = {}, onDiscard = {},
        )
    }

    @Test fun firstRun() = shoot("3_first_run") {
        NotesScaffold(
            notes = emptyList(), allNotes = emptyList(), work = null, query = "", onQuery = {}, category = null,
            onCategory = {}, showEngineSetup = true, showModelSetup = true, modelDownloading = false,
            onVoiceSearch = null, onRecord = {}, onOpen = {}, onSettings = {},
        )
    }

    @Test fun recording() = shoot("4_recording") {
        RecordScreen(
            RecordingState(
                phase = RecordingState.Phase.RECORDING, noteId = 5, startedAt = SystemClock.elapsedRealtime() - 23_000,
                levelDb = -24f, transcribing = true,
                text = "Allora, domani mattina devo ricordarmi di chiamare il dentista per spostare l'appuntamento, e poi passare in farmacia a prendere",
            ),
            onDone = {}, onDiscard = {},
        )
    }

    /** Done glows after the words stop: shot at two points of its breathing. */
    @Test fun recordingPaused() {
        val dir = System.getProperty("screenshots")
        assumeTrue(dir != null)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            InnerSpeechTheme {
                RecordScreen(
                    RecordingState(
                        phase = RecordingState.Phase.RECORDING, noteId = 5, startedAt = SystemClock.elapsedRealtime() - 23_000,
                        levelDb = -62f, transcribing = true,
                        text = "Allora, domani mattina devo ricordarmi di chiamare il dentista per spostare l'appuntamento.",
                    ),
                    onDone = {}, onDiscard = {},
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(5))
        for ((name, ms) in listOf("4_recording_paused" to 1300L, "4_recording_paused_b" to 1000L)) {
            compose.mainClock.advanceTimeBy(ms)
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir!!).mkdirs()
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        // Frames of the glow's movement, for an animated look (glow/NN.png)
        File(dir, "glow").mkdirs()
        repeat(20) { i ->
            compose.mainClock.advanceTimeBy(100)
            val frame = compose.onRoot().captureToImage().asAndroidBitmap()
            File(dir, "glow/%02d.png".format(i)).outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun note() {
        val store = RuntimeEnvironment.getApplication().store
        val id = store.add(notes[2])
        shoot("5_note") { NoteScreen(id, onBack = {}, onSettings = {}) }
    }

    @Test fun noteEnglishDark() {
        val store = RuntimeEnvironment.getApplication().store
        val id = store.add(notes[1])
        shoot("5_note_dark", dark = true) { NoteScreen(id, onBack = {}, onSettings = {}) }
    }

    private fun withTodos(): Long {
        val store = RuntimeEnvironment.getApplication().store
        val garden = store.add(notes[2])
        val trip = store.add(notes[1])
        val dentist = store.add(
            Note(
                0, now - hour, durationMs = 6_000, transcript = "ricordami domani alle undici che devo andare dal dentista",
                title = "Dentista domani", body = "Domani alle 11 devo andare dal dentista.", category = "Health",
                stage = Stage.DONE, tidied = true, understood = true,
            ),
        )
        val tomorrow11 = java.time.LocalDate.now().plusDays(1).atTime(11, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        store.addReminder(dentist, "Andare dal dentista", tomorrow11, "tomorrow 11:00")
        store.addTodo(garden, "Comprare un fungicida a base di rame")
        store.addTodo(garden, "Comprare una prolunga da 15 metri")
        store.addTodo(trip, "Ask Marco for the hotel's name")
        val done = store.addTodo(trip, "Check flight prices from Milan")
        val cmd = store.add(Note(0, now, transcript = "I've checked the flights, cross it off", stage = Stage.DONE, understood = true, kind = io.github.ljlies.innerspeech.data.Kind.COMMAND))
        store.setTodoDone(done, true, by = cmd)
        return dentist
    }

    @Test fun todoList() {
        withTodos()
        val store = RuntimeEnvironment.getApplication().store
        val all = store.notes.value
        val todos = store.todos.value
        val reminders = store.reminders.value
        shoot("9_todo") {
            NotesScaffold(
                todoView = { todoItems(all, todos, reminders, StoreTodoActions(RuntimeEnvironment.getApplication(), {})) },
                todoCount = 4, notes = emptyList(), allNotes = notes, work = null, query = "", onQuery = {},
                category = null, onCategory = {}, showEngineSetup = false, showModelSetup = false, modelDownloading = false,
                onVoiceSearch = {}, onRecord = {}, onOpen = {}, onSettings = {},
            )
        }
    }

    @Test
    @Config(fontScale = 1.15f, qualifiers = "w360dp-h780dp-xhdpi")
    fun longReminder() {
        val store = RuntimeEnvironment.getApplication().store
        val id = store.add(notes[3].copy(
            title = "Ricordarsi cose per martedì", understood = true, expectedReminders = 2,
            body = "Martedì prossimo portare alla dottoressa Ferry il cervello stampato e la crema per le mani.",
        ))
        store.addReminder(id, "Portare alla dottoressa Ferry il cervello stampato e la crema per le mani",
            now + 7 * 24 * hour, "Martedì prossimo", Reminder.State.CHECK)
        shoot("9_long_reminder", dark = true) { NoteScreen(id, onBack = {}, onSettings = {}) }
    }

    @Test fun suggestedReminder() {
        val store = RuntimeEnvironment.getApplication().store
        val id = store.add(notes[3].counted(0, 0).copy(understood = true))
        store.addReminder(id, "Call the dentist", now + hour, "in an hour")
        shoot("9_suggested", dark = true) { NoteScreen(id, onBack = {}, onSettings = {}) }
    }

    @Test fun noteWithReminder() {
        val id = withTodos()
        shoot("9_note_reminder") { NoteScreen(id, onBack = {}, onSettings = {}) }
    }

    @Test fun suggestEngines() = shoot("3_first_run_engines") {
        NotesScaffold(
            notes = emptyList(), allNotes = emptyList(), work = null, query = "", onQuery = {}, category = null,
            onCategory = {}, showEngineSetup = true, suggestEngines = true, showModelSetup = false, modelDownloading = false,
            onVoiceSearch = null, onRecord = {}, onOpen = {}, onSettings = {},
        )
    }

    @Test fun processor() {
        val context = RuntimeEnvironment.getApplication()
        io.github.ljlies.innerspeech.ai.Bench.save(
            context,
            io.github.ljlies.innerspeech.ai.Bench.Result(
                io.github.ljlies.innerspeech.ai.Bench.key(context),
                io.github.ljlies.innerspeech.ai.Bench.Run(4100, 6900, 5600, 7900, 200, 11_000),
                io.github.ljlies.innerspeech.ai.Bench.Run(800, 6100, 5500, 7000, 200, 10_000),
                io.github.ljlies.innerspeech.ai.Bench.Run(2700, 3500, 5600, 11_700, 200, 12_000), null,
            ),
        )
        shoot("6_processor") { io.github.ljlies.innerspeech.ui.ProcessorDialog(Settings.PROCESSOR_AUTO, {}, {}) }
    }

    @Test fun timings() {
        val now = System.currentTimeMillis()
        val e = listOf(
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 60_000, io.github.ljlies.innerspeech.ai.Timings.Kind.TRANSCRIBE, 8_400, chars = 310),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 50_000, io.github.ljlies.innerspeech.ai.Timings.Kind.LOAD, 5_200, gpu = true),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 44_000, io.github.ljlies.innerspeech.ai.Timings.Kind.PRIME, 2_600, gpu = true),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 40_000, io.github.ljlies.innerspeech.ai.Timings.Kind.ACTIONS, 1_900, 1_100, 40, reused = false, gpu = true),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 36_000, io.github.ljlies.innerspeech.ai.Timings.Kind.TIDY, 9_800, 2_100, 420, reused = false, gpu = true),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 20_000, io.github.ljlies.innerspeech.ai.Timings.Kind.ACTIONS, 800, 300, 30, reused = true, gpu = true),
            io.github.ljlies.innerspeech.ai.Timings.Entry(now - 10_000, io.github.ljlies.innerspeech.ai.Timings.Kind.TIDY, 7_300, 600, 380, reused = true, gpu = true),
        )
        shoot("7_timings") { io.github.ljlies.innerspeech.ui.TimingsContent(e, {}, {}) }
    }

    @Test fun timingsShare() {
        fun step(ago: Long, about: io.github.ljlies.innerspeech.ai.Timings.About) = io.github.ljlies.innerspeech.ai.Timings.Entry(
            now - ago, io.github.ljlies.innerspeech.ai.Timings.Kind.TIDY, 5_000, sent = "Question: when is the dentist?", answer = "", about = about,
        )
        val e = listOf(
            step(4 * hour, io.github.ljlies.innerspeech.ai.Timings.About(listOf(1L))),
            step(3 * hour, io.github.ljlies.innerspeech.ai.Timings.About(listOf(2L))),
            step(2 * hour, io.github.ljlies.innerspeech.ai.Timings.About(listOf(3L))),
            step(hour, io.github.ljlies.innerspeech.ai.Timings.About(listOf(1L), 5)),
        )
        val choice = io.github.ljlies.innerspeech.ai.TimingsShare.Choice(words = true, leftOut = setOf("Health"))
        shoot("7_timings_share") { io.github.ljlies.innerspeech.ui.TimingsShareContent(e, notes, choice, {}, {}, {}) }
    }

    @Test fun followingTheRecording() {
        val text = notes[1].transcript
        val pieces = io.github.ljlies.innerspeech.data.Timing.estimate(text, 52_000)
        shoot("5_note_following") {
            androidx.compose.material3.Surface {
                androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(20.dp)) {
                    io.github.ljlies.innerspeech.ui.TimedText(
                        text, pieces, 21_000, androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                    ) {}
                }
            }
        }
    }

    @Test fun answer() = shoot("2_answer") {
        NotesScaffold(
            answer = {
                io.github.ljlies.innerspeech.ui.AnswerCard(
                    io.github.ljlies.innerspeech.ai.Asker.State.Answered(
                        "quando devo potare la rosa?", "Devi potare la rosa prima della fine di febbraio.", listOf(2L),
                    ),
                    notes, onAsk = {}, onOpen = {},
                )
            },
            notes = notes.filter { it.id == 2L }, allNotes = notes, work = null, query = "quando devo potare la rosa?", onQuery = {},
            category = null, onCategory = {}, showEngineSetup = false, showModelSetup = false, modelDownloading = false,
            onVoiceSearch = {}, onRecord = {}, onOpen = {}, onSettings = {},
        )
    }

    /** The answer's card for questions that name a time: two readings, one, an open one, and none that answers. */
    private fun answerTimes(name: String, dark: Boolean = false) = shoot(name, dark) {
        val at = java.time.LocalDateTime.of(2026, 12, 23, 15, 20)
        val zone = java.time.ZoneId.systemDefault()
        fun ms(day: Int, hour: Int) = at.withDayOfMonth(day).withHour(hour).atZone(zone).toInstant().toEpochMilli()
        val written = listOf(15, 17, 18, 20, 21, 22).mapIndexed { i, d -> Note(i + 1L, ms(d, 9 + i), title = "Dentist", body = "x", stage = Stage.DONE) }
        val due = listOf(16, 18, 21, 24, 28, 30).mapIndexed { i, d -> Reminder(i + 1L, 1L + i, "x", ms(d, 10)) }
        fun time(q: String) = io.github.ljlies.innerspeech.ai.AskedTime.of(q, written, due, at)
        androidx.compose.material3.Surface {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                val q = "What do I have on Friday?"
                val states = listOf(
                    io.github.ljlies.innerspeech.ai.Asker.State.Answering(q, "", time(q)),
                    io.github.ljlies.innerspeech.ai.Asker.State.Answered(
                        q, "You wrote about the dentist and the garden.", listOf(1L, 2L), time = time("What did I write last week?"),
                    ),
                    io.github.ljlies.innerspeech.ai.Asker.State.Answering(q, "", time("What appointments did I have before now?")),
                    io.github.ljlies.innerspeech.ai.Asker.State.NotFound(q, time("What did I say on 3 November?")!!.outside()),
                    io.github.ljlies.innerspeech.ai.Asker.State.Answered(
                        q, "You could cook the lentil soup.", listOf(1L), time = time("What could I cook this weekend?")!!.outside(),
                    ),
                )
                for (s in if (dark) states.reversed() else states.dropLast(2)) io.github.ljlies.innerspeech.ui.AnswerCard(s, notes, onAsk = {}, onOpen = {}, showProgress = false)
            }
        }
    }

    /** Few notes in the time asked about, shown while the answer is awaited, and too many of them for the model. */
    @Test fun answerWaiting() = shoot("2_answer_waiting") {
        val at = java.time.LocalDateTime.of(2026, 12, 23, 15, 20)
        fun ms(day: Int, hour: Int) = at.withDayOfMonth(day).withHour(hour).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val few = listOf("Tyre change", "Dentist", "Ideas for the garden").mapIndexed { i, t -> Note(i + 1L, ms(15 + 2 * i, 9), title = t, body = "x", stage = Stage.DONE) }
        val many = (0..59).map { Note(it + 1L, ms(14 + it / 6, 8 + it % 6 * 2), title = "Note", body = "x", stage = Stage.DONE) }
        val due = (0..29).map { Reminder(it + 1L, it + 1L, "x", ms(14 + it / 2, 9 + it % 2 * 8)) }
        androidx.compose.material3.Surface {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier.padding(16.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                for ((q, n, r) in listOf(Triple("What did I write last week?", few, emptyList()), Triple("What do I have to do between last week and next week?", many, due))) {
                    val time = io.github.ljlies.innerspeech.ai.AskedTime.of(q, n, r, at)
                    io.github.ljlies.innerspeech.ui.AnswerCard(io.github.ljlies.innerspeech.ai.Asker.State.Answering(q, "", time), n, onAsk = {}, onOpen = {}, showProgress = false)
                }
            }
        }
    }

    @Test fun answerTimes() = answerTimes("2_answer_times")

    @Test fun answerTimesDark() = answerTimes("2_answer_times_dark", dark = true)

    @Test fun settings() = shoot("6_settings") { SettingsScreen(onBack = {}, onAbout = {}) }

    @Test fun assistantSetup() {
        io.github.ljlies.innerspeech.assist.Assistant.setOn(RuntimeEnvironment.getApplication(), true)
        shoot("9_assistant_setup") { io.github.ljlies.innerspeech.ui.AssistantScreen(onBack = {}) }
    }

    @Test fun assistantListening() = shoot("9_assistant_listening") {
        RecordScreen(
            RecordingState(
                phase = RecordingState.Phase.RECORDING, noteId = 6, startedAt = SystemClock.elapsedRealtime() - 3_000,
                levelDb = -24f, transcribing = true, text = "Quando devo andare dal dentista?",
            ),
            onDone = {}, onDiscard = {},
            top = { io.github.ljlies.innerspeech.assist.KindChip(io.github.ljlies.innerspeech.voice.RequestDetector.Kind.QUESTION) {} },
            autoDoneMs = 1500,
        )
    }

    @Test fun about() = shoot("7_about") { AboutScreen(onBack = {}) }

    @Test fun licences() = shoot("7_licences") { io.github.ljlies.innerspeech.ui.LicencesScreen(onBack = {}) }

    /** The store icon: the adaptive icon's visible circle (the middle 72 of its 108 dp), 512 px. */
    @Test fun icon() {
        val dir = System.getProperty("screenshots")
        assumeTrue(dir != null)
        val context = RuntimeEnvironment.getApplication()
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.launcher_background) })
        val scale = size / 72f
        val fg = context.getDrawable(R.drawable.ic_launcher_foreground)!!
        val offset = (-18 * scale).toInt()
        fg.setBounds(offset, offset, offset + (108 * scale).toInt(), offset + (108 * scale).toInt())
        fg.draw(canvas)
        File(dir!!).mkdirs()
        File(dir, "icon.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
