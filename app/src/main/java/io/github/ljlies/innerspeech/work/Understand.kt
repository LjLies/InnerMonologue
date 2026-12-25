// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.work

import android.content.Context
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.ActionPrompt
import io.github.ljlies.innerspeech.ai.ActionPrompt.Action
import io.github.ljlies.innerspeech.ai.NoteModel
import io.github.ljlies.innerspeech.ai.NotePrompt
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.ai.WhenPrompt
import io.github.ljlies.innerspeech.data.Doable
import io.github.ljlies.innerspeech.data.Kind
import io.github.ljlies.innerspeech.data.Language
import io.github.ljlies.innerspeech.data.Night
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.NoteStore
import io.github.ljlies.innerspeech.data.Reminder
import io.github.ljlies.innerspeech.data.Todo
import io.github.ljlies.innerspeech.data.When
import io.github.ljlies.innerspeech.remind.Reminders
import intime.InTime
import intime.Lang
import intime.Parts
import intime.Reading
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Finds what a voice note asks for (to-dos, reminders, things done) and does it. */
object Understand {
    /** F, the method the phone settled on: the test setting to pick another is gone (LjL, 20 December). */
    private val METHOD = ActionPrompt.TimeMethod.F

    /** The instructions of the request for to-dos and reminders. */
    val INSTRUCTIONS = ActionPrompt.system(METHOD)

    /** How many times to come InTime finds: exclude past mentions and durations on their own. */
    private fun futureTimes(reading: Reading, said: LocalDateTime): Int =
        reading.times.count { t ->
            !t.past && !t.parts.copy(duration = null).isEmpty &&
                InTime.resolve(t.parts, said).start?.let { !it.isBefore(said.minusHours(1)) } == true
        }

    /** Restore G8's immediate item. The optional second pass may only rename this row. */
    fun immediate(context: Context, store: NoteStore, note: Note, language: String?): Doable? {
        if (note.expectedItems != 1 || note.expectedTodos < 0 || note.expectedReminders < 0) return null
        val text = note.title.ifBlank { note.transcript.take(80) }
        val said = saidAt(note)
        if (note.expectedTodos == 1) {
            apply(context, store, note, listOf(Action.Todo(text)), emptyList())
            return store.todos.value.singleOrNull { it.noteId == note.id }
        }
        val reading = readTimes(note.transcript, language, said) ?: return null
        if (reading.advanceReminders.isEmpty() && futureTimes(reading, said) > 1) return null
        val reminder = Action.Remind("", text)
        val time = inTime(reading, note.transcript, said, Settings(context).night)
            ?: inTidied(store, note, language, said, Settings(context).night)
        apply(context, store, note, listOf(reminder), emptyList(),
            found = if (time == null) emptyMap() else mapOf(reminder to time))
        return store.reminders.value.singleOrNull { it.noteId == note.id }
    }

    /**
     * Turns the to-do shown at once into a reminder at InTime's time, waiting to be checked: TIDY
     * counted a to-do, ACTIONS answered a reminder, and neither is sure (LjL, 20 December). Not
     * once the to-do was edited or ticked off.
     */
    internal fun toReminder(context: Context, store: NoteStore, todo: Todo, what: String, found: Found) {
        val current = store.todos.value.firstOrNull { it.id == todo.id } ?: return
        if (current.text != todo.text || current.done != null) return
        store.deleteTodo(todo.id)
        // A day alone ("for tomorrow") goes after the night, as any other reminder (G3)
        val at = Night.place(found.at, found.how, Settings(context).night).at
        val millis = (found.instant ?: at.atZone(ZoneId.systemDefault()).toInstant()).toEpochMilli()
        val text = what.ifBlank { todo.text }.capitalized()
        store.addReminder(todo.noteId, text, millis, found.words, Reminder.State.CHECK)
        // The note's notification now tells the reminder, with its time to confirm
        Reminders.found(context, todo.noteId, store = store)
    }

    /**
     * [actions] without a to-do that says what a reminder beside it says ("TODO: milk" and
     * "REMIND: {"day": "tomorrow"} | milk"): told of a time, ACTIONS sometimes answers both.
     */
    internal fun withoutTwins(actions: List<Action>): List<Action> {
        val reminded = actions.filterIsInstance<Action.Remind>().map { it.what.trim().lowercase() }.filter { it.isNotEmpty() }
        return actions.filterNot { a ->
            a is Action.Todo && a.text.trim().lowercase().let { t -> reminded.any { it == t || t.contains(it) || it.contains(t) } }
        }
    }

    /** [todo], shown at once and still untouched, as the first of [texts]; the others are added. */
    internal fun split(store: NoteStore, todo: Todo, texts: List<String>) {
        val current = store.todos.value.firstOrNull { it.id == todo.id } ?: return
        if (current.text != todo.text || current.done != null) return
        store.refineText(todo, texts.first().capitalized())
        for (t in texts.drop(1)) store.addTodo(todo.noteId, t.capitalized())
    }

    /** Rewords [item] with the one action of its kind among [actions] (a to-do beside it is ignored). */
    fun refine(store: NoteStore, item: Doable, actions: List<Action>) {
        val text = when (item) {
            is Todo -> actions.filterIsInstance<Action.Todo>().singleOrNull()?.text
            is Reminder -> actions.filterIsInstance<Action.Remind>().singleOrNull()?.what
        } ?: return
        if (text.isNotBlank()) store.refineText(item, text.capitalized())
    }

    /** Asks the model; returns whether the note was only a command (nothing to tidy). */
    /**
     * The language to name for [note]: its own words' language, as the identifier tells it,
     * weighed by how much the person uses each language; if it isn't sure, the speech setting's; then the
     * language of most of the other notes; then the phone's. Never none.
     */
    fun languageOf(context: Context, store: NoteStore, note: Note): String {
        val setting = Settings(context).noteLanguage
        val phone = phoneLanguages(context)
        Language.load(context)
        val others = store.notes.value.filter { it.id != note.id }.sortedByDescending { it.created }.map { it.transcript }
        val usage = Language.usage(others, setting, phone)
        return Language.of(note.transcript, usage)
            ?: Language.name(setting)
            ?: Language.usual(others, usage)
            ?: phone[0].getDisplayLanguage(java.util.Locale.ENGLISH)
    }

    private fun phoneLanguages(context: Context) = context.resources.configuration.locales.let { l -> List(l.size()) { l[it] } }

    /**
     * The language to tell InTime a question is in ("en"), told as a note's is; null if it isn't
     * clear or InTime doesn't read it, and InTime then tries each of its own. Left to itself it read
     * "Which notes do I have for 3 November?" as Italian (LjL, 24 December).
     */
    fun questionLanguage(context: Context, store: NoteStore, question: String): String? {
        Language.load(context)
        val others = store.notes.value.sortedByDescending { it.created }.map { it.transcript }
        return IN_TIME[Language.of(question, Language.usage(others, Settings(context).noteLanguage, phoneLanguages(context)))]
    }

    suspend fun run(context: Context, store: NoteStore, model: NoteModel, note: Note, expand: Boolean, initial: Doable? = null): Boolean {
        // No open to-dos go with the note: a note doesn't cross them off (docs/plan.md G1)
        val items = emptyList<Doable>()
        val method = METHOD
        val language = languageOf(context, store, note)
        // Tidying's counts steer the request: nothing counted asks for suggestions (the card is
        // unpinned, so nothing rings until it is pinned); looking again names what was counted
        val counted = note.expectedReminders >= 0 && note.expectedTodos >= 0
        val said = saidAt(note)
        // A to-do shown at once that mentions one time to come ("I need to buy shoes tomorrow"):
        // ACTIONS is told, and decides whether it is a reminder (LjL, 20 December)
        val timed = if (initial !is Todo) null else readTimes(note.transcript, language, said)
            ?.takeIf { it.advanceReminders.isEmpty() && futureTimes(it, said) == 1 }
            ?.let { inTime(it, note.transcript, said, Settings(context).night) }
        // Several to-dos counted and no reminder, in a note with times to come ("Alle 14 devo
        // andare dal dentista e alle 15 dal parrucchiere", LjL's ci499 log): told the same; a
        // reminder it answers waits to be checked
        // Looking again at a short note without counts (after Expand) gets it too: "I need milk for
        // tomorrow" was only reworded there (LjL's ci-log, 21 December)
        val timedTodos = initial == null && !expand &&
            (if (counted) note.expectedReminders == 0 && note.expectedTodos > 1 else NotePrompt.chunks(note.transcript).size == 1) &&
            readTimes(note.transcript, language, said)?.let { futureTimes(it, said) > 0 } == true
        val hint = when {
            timed != null || timedTodos -> ActionPrompt.Hint.Timed
            initial != null || !counted -> null
            expand -> ActionPrompt.Hint.Expected(note.expectedReminders, note.expectedTodos)
            note.expectedItems == 0 -> ActionPrompt.Hint.Suggest
            else -> null
        }
        val prompt = ActionPrompt.user(note.transcript, language, hint)
        val output = model.generate(INSTRUCTIONS, prompt, Timings.Kind.ACTIONS)
        // A reminder the note doesn't ask for in words stays when it is a suggestion, or when
        // tidying counted one ("I must go to the dentist tomorrow at 15", LjL, 20 December)
        val remindersWanted = hint == ActionPrompt.Hint.Suggest || hint == ActionPrompt.Hint.Timed || initial is Reminder ||
            (counted && note.expectedReminders > 0)
        // A reminder written with its time alone ("REMIND: {"day": "tomorrow", "clock": "5"}") is
        // named after the note
        val actions = ActionPrompt.check(ActionPrompt.parse(output, items.size), note.transcript, items.map { it.text }, remindersWanted)
            .map { if (it is Action.Remind && it.what.isBlank()) it.copy(what = note.title.ifBlank { note.transcript.take(80) }) else it }
            .let(::withoutTwins)
        val reminders = actions.filterIsInstance<Action.Remind>()
        if (initial is Todo && timed != null) {
            val remind = reminders.firstOrNull()
            if (remind == null) refine(store, initial, actions) else toReminder(context, store, initial, remind.what, timed)
            return false
        }
        val reading = if (initial is Reminder || reminders.isNotEmpty()) readTimes(note.transcript, language, said) else null
        val advance = reading?.advanceReminders?.isNotEmpty() == true
        if (initial != null) {
            // Keep the appointment title. The model's standalone action may only say "an hour before".
            val todos = actions.filterIsInstance<Action.Todo>()
            // Counted as one, answered as several ("I need to go to the doctor e devo andare dal
            // dentista", LjL's ci542 log): the one shown at once becomes the first, the rest are added
            if (initial is Todo && todos.size > 1) split(store, initial, todos.map { it.text })
            else if (initial !is Reminder || !advance) refine(store, initial, actions)
            return false
        }
        // The parts of each reminder's time: in the answer itself (E), or from a second, narrow
        // request that sees the first one's time (B, D) or only the note (C)
        val times = reminders.associateWith { a ->
            if (method == ActionPrompt.TimeMethod.E || method == ActionPrompt.TimeMethod.F) return@associateWith When.fields(a.whenText)?.let { When.withSameTime(it, note.transcript) }
            val whenText = if (method == ActionPrompt.TimeMethod.C) null else When.withSameTime(a.whenText, note.transcript)
            When.fields(model.generate(WhenPrompt.SYSTEM, WhenPrompt.user(note.transcript, whenText, a.what), Timings.Kind.WHEN) {})
        }
        // A note's one reminder: its time as InTime reads it in what was said, when it can (the
        // model's reading is kept for other languages, and for notes with several reminders)
        // When InTime reads the note's language but finds no time, the model's reading is used, but
        // always waits for the person to check it (LjL, 2026-12-13)
        val one = reminders.singleOrNull()
        val found = if (one != null && reading != null) {
            inTime(reading, note.transcript, said, Settings(context).night)
                ?: inTidied(store, note, language, said, Settings(context).night)
        } else null
        val unsure = when {
            timedTodos -> reminders.toSet()
            // With several extracted reminders the relationship between each action and time is unknown.
            advance && one == null -> reminders.toSet()
            one != null && found == null && readsLanguage(language) -> setOf(one)
            else -> emptySet()
        }
        return apply(
            context, store, note, actions, items, times,
            found = if (one != null && found != null) mapOf(one to found) else emptyMap(),
            unsure = unsure,
            expand = expand,
        )
    }

    /** A reminder's time as InTime read it: the moment, the words it came from, and its parts. */
    data class Found(
        val at: LocalDateTime, val words: String, val parts: String, val how: Night.Said = Night.Said.OTHER,
        val check: Boolean = false, val advance: Boolean = false, val instant: Instant? = null,
    )

    /** The languages InTime reads, by the names [Language] gives them ("Italian" to "it"), from InTime itself. */
    private val IN_TIME = Lang.values().associate { java.util.Locale.forLanguageTag(it.code).getDisplayLanguage(java.util.Locale.ENGLISH) to it.code }

    /**
     * The time in [transcript] as InTime reads it, said at [said]; null in a language it doesn't
     * read, or if it finds no time. [language] null: not known, so InTime tries each of its own.
     */
    /** Whether InTime reads [language] (null: not known, so it tries all of its own). */
    fun readsLanguage(language: String?): Boolean = language == null || language in IN_TIME

    private fun readTimes(transcript: String, language: String?, said: LocalDateTime): Reading? {
        val code = if (language == null) null else IN_TIME[language] ?: return null
        return InTime.analyse(transcript, code, said)
    }

    /**
     * The time in the tidied text, when InTime found none in what was said: the speech app's
     * slips ("to morrow") are often fixed there. Only second, since tidying can also change a
     * time ("at 15 hours" became "3 hours") (LjL, 20 December).
     */
    private fun inTidied(store: NoteStore, note: Note, language: String?, said: LocalDateTime, night: Night.Window): Found? {
        val tidied = store.get(note.id)?.takeIf { it.tidied }?.body?.takeIf { it.isNotBlank() && it != note.transcript } ?: return null
        val reading = readTimes(tidied, language, said) ?: return null
        if (reading.advanceReminders.isNotEmpty()) return null
        return inTime(reading, tidied, said, night)
    }

    fun inTime(transcript: String, language: String?, said: LocalDateTime, night: Night.Window = Night.Window.DEFAULT): Found? =
        readTimes(transcript, language, said)?.let { inTime(it, transcript, said, night) }

    private fun inTime(reading: Reading, transcript: String, said: LocalDateTime, night: Night.Window): Found? {
        val started = System.currentTimeMillis()
        if (reading.advanceReminders.isNotEmpty()) {
            val result = advanceTime(reading, transcript, said, night)
            Timings.record(Timings.Kind.TIME, started, sent = transcript, answer = "${result.at} ${result.parts}")
            return result
        }
        // InTime lists every time in the note; a reminder wants the best one that is to come: not
        // said about the past ("ieri alle 5") and not only how long ("per mezz'ora")
        val pick = reading.times
            .filter { !it.past && !it.parts.copy(duration = null).isEmpty }
            .mapNotNull { t -> InTime.resolve(asSlept(t.parts, said, night), said).start?.let { t to it } }
            .maxByOrNull { it.first.score }
        val all = reading.times.joinToString("\n") { t -> "${t.parts.toJson()}  \"${t.matchedText(transcript)?.trim()}\"" }
        Timings.record(Timings.Kind.TIME, started, sent = transcript, answer = if (pick == null) "{}\n$all".trim() else "${pick.second}\n$all")
        val (time, at) = pick ?: return null
        // a time over more than an hour before the note was said is something that happened
        // ("stamattina alle 7 è suonata la sveglia", said in the evening), not when to remind:
        // treated as not found, so the reminder waits to be checked
        if (at.isBefore(said.minusHours(1))) return null
        val words = time.matchedText(transcript)?.trim().orEmpty()
        val p = time.parts
        val how = Night.saidOf(p.inSpan != null, p.day ?: p.anchor?.day, p.clock, p.partOfDay, p.sameTime)
        return Found(at, words.ifEmpty { p.toJson() }, p.toJson(), how)
    }

    private fun advanceTime(reading: Reading, transcript: String, said: LocalDateTime, night: Night.Window): Found {
        val fallback = said.toLocalDate().plusDays(1).atTime(When.DEFAULT_TIME)
        val requests = reading.advanceReminders
        val request = requests.singleOrNull()
        val anchor = request?.anchor
        val snippets = requests.mapNotNull { r -> r.matchedText(transcript)?.let { r.start to it } } +
            listOfNotNull(anchor?.let { a -> a.matchedText(transcript)?.let { a.start to it } })
        val words = snippets.sortedBy { it.first }.joinToString(" · ") { it.second }
        if (request == null || anchor == null) return Found(fallback, words, "{}", check = true, advance = true)

        val parts = asSlept(anchor.parts.copy(duration = null, until = null), said, night)
        val relative = Parts(inSpan = request.offset, anchor = parts).toJson()
        val event = InTime.resolve(parts, said).start
            ?: return Found(fallback, words, relative, check = true, advance = true)
        val explicitClock = parts.clock != null || parts.sameTime || parts.inSpan?.hasTime == true ||
            parts.partOfDay == "noon" || parts.partOfDay == "midnight"
        if (request.offset.hasTime && !explicitClock) {
            val proposed = event.toLocalDate().atTime(When.DEFAULT_TIME)
            return Found(if (proposed.isAfter(said)) proposed else fallback, words, relative, check = true, advance = true)
        }

        val base = when {
            !explicitClock && parts.partOfDay == null -> event.toLocalDate().atTime(When.DEFAULT_TIME)
            Night.saidOf(false, parts.day, parts.clock, parts.partOfDay, parts.sameTime) == Night.Said.BARE_HOUR ->
                Night.place(event, Night.Said.BARE_HOUR, night).at
            else -> event
        }
        // Keep calendar days local, then subtract elapsed hours/minutes on the actual timeline.
        val zone = ZoneId.systemDefault()
        val offset = request.offset
        val alarm = base.atZone(zone).plusWeeks(offset.weeks.toLong()).plusDays(offset.days.toLong())
            .plusHours(offset.hours.toLong()).plusMinutes(offset.minutes.toLong())
        if (!alarm.toInstant().isAfter(said.atZone(zone).toInstant())) {
            return Found(fallback, words, relative, check = true, advance = true)
        }
        return Found(alarm.toLocalDateTime(), words, relative, Night.Said.EXPLICIT, advance = true, instant = alarm.toInstant())
    }

    /**
     * "Tomorrow" said in the night, before it ends: the day that starts after sleeping, which is
     * already today's date (docs/plan.md G3; LjL's log, 12 December).
     */
    private fun asSlept(p: intime.Parts, said: LocalDateTime, night: Night.Window): intime.Parts =
        if (p.day == "tomorrow" && night.notSleptYet(said)) p.copy(day = "today") else p

    private fun asSlept(f: When.Fields, said: LocalDateTime, night: Night.Window): When.Fields =
        if (f.daysLater == 1 && f.weeksLater == 0 && night.notSleptYet(said)) f.copy(daysLater = 0) else f

    private fun saidAt(note: Note): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(note.created), ZoneId.systemDefault())

    /**
     * Does what [actions] say for [note]; [items] are the open to-dos and reminders as numbered
     * for the model; [times] are the parts of each reminder's time, as the model read them.
     * Times are worked out from when the note was recorded. Returns whether the note was only a
     * command. Then tells what it found ([Reminders.found]).
     */
    fun apply(
        context: Context, store: NoteStore, note: Note, actions: List<Action>, items: List<Doable>,
        times: Map<Action.Remind, When.Fields?> = emptyMap(),
        found: Map<Action.Remind, Found> = emptyMap(),
        unsure: Set<Action.Remind> = emptySet(),
        expand: Boolean = false,
    ): Boolean {
        var tell: Told? = null
        val command = applyItems(context, store, note, actions, items, times, found, unsure, expand) { tell = it }
        // After the transaction: the store's lists are read again only once it has ended
        tell?.let { Reminders.found(context, note.id, it.lines, it.title, store = store) }
        return command
    }

    /** What [apply] tells besides the items themselves: things crossed off, a question. */
    private class Told(val lines: List<String>, val title: Int?)

    private fun applyItems(
        context: Context, store: NoteStore, note: Note, actions: List<Action>, items: List<Doable>,
        times: Map<Action.Remind, When.Fields?>,
        found: Map<Action.Remind, Found>,
        unsure: Set<Action.Remind>,
        expand: Boolean,
        tell: (Told) -> Unit,
    ): Boolean = store.actionTransaction {
        // Re-read the pin under the same lock as dismissal. A late answer cannot restore a swipe.
        val current = store.get(note.id) ?: return@actionTransaction false
        if (current.understood) return@actionTransaction false
        val additions = if (expand) {
            val previous = (store.todos.value + store.reminders.value).filter { it.noteId == note.id }.toMutableList()
            // A better answer has more items, or more reminders (two to-dos with their times in the
            // text that come back as two reminders)
            if (actions.size <= previous.size && actions.count { it is Action.Remind } <= previous.count { it is Reminder }) {
                store.update(note.id) { it.copy(understood = true) }
                return@actionTransaction false
            }
            // Keep unchanged rows (including completion and manually adjusted times). Consume
            // matches one by one because the same reminder can occur at two different times.
            val new = actions.filter { action ->
                val match = previous.firstOrNull { old ->
                    when (action) {
                        is Action.Todo -> old is Todo && old.text.equals(action.text, ignoreCase = true)
                        is Action.Remind -> old is Reminder && old.text.equals(action.what, ignoreCase = true)
                        is Action.Done -> false
                    }
                }
                if (match != null) previous.remove(match)
                match == null
            }
            for (old in previous) when (old) {
                is Todo -> store.deleteTodo(old.id)
                is Reminder -> store.deleteReminder(old.id)
            }
            if (previous.any { it is Reminder }) Reminders.clearUnderstood(context, note.id)
            new
        } else actions
        val zone = ZoneId.systemDefault()
        val said = LocalDateTime.ofInstant(Instant.ofEpochMilli(note.created), zone)
        val night = Settings(context).night
        val told = mutableListOf<String>()
        var choices = emptyList<String>()
        var crossed = false
        val transcript = note.transcript
        for (a in additions) when (a) {
            is Action.Todo -> store.addTodo(note.id, a.text.capitalized(), note.created)
            is Action.Remind -> {
                // Not understood: the day after at 9, shown with the words it came from. Not sure
                // (the model's "?" or a time it couldn't read): it waits for the person to check
                // InTime's reading, with the words it came from; else the model's
                val f = found[a]
                val whenText = f?.words ?: When.withSameTime(a.whenText, transcript)
                val fields = times[a]?.let { asSlept(it, said, night) }
                val parsed = f?.at ?: fields?.let { When.at(it, said) }
                // At night: a bare hour moves to the day, anything meant waits to be checked (G3)
                val placed = parsed?.let { Night.place(it, f?.how ?: fields?.let(Night::saidOf) ?: Night.Said.OTHER, night) }
                val at = placed?.at ?: said.toLocalDate().plusDays(1).atTime(night.end).plusMinutes(Night.AFTER_NIGHT_MINUTES)
                val millis = (f?.instant ?: at.atZone(zone).toInstant()).toEpochMilli()
                val check = f?.check == true || (f == null && (!a.sure || a in unsure)) || parsed == null || placed?.check == true
                val text = if (f?.advance == true && note.title.isNotBlank()) note.title else a.what
                store.addReminder(note.id, text.capitalized(), millis, whenText, if (check) Reminder.State.CHECK else Reminder.State.PENDING)
            }
            is Action.Done -> {
                val picked = a.items.map { items[it - 1] }
                if (a.sure) {
                    for (item in picked) {
                        when (item) {
                            is Todo -> store.setTodoDone(item.id, true, by = note.id)
                            is Reminder -> store.setReminderState(item.id, Reminder.State.DONE, by = note.id)
                        }
                        told += context.getString(R.string.understood_crossed_line, item.text)
                        crossed = true
                    }
                } else {
                    choices = (choices + picked.map { it.key }).distinct()
                }
            }
        }
        val command = actions.isNotEmpty() && actions.all { it is Action.Done }
        store.update(note.id) { it.copy(understood = true, kind = if (command) Kind.COMMAND else Kind.NOTE, choices = choices) }
        if (choices.isNotEmpty()) told += context.getString(R.string.understood_which)
        if (additions.isNotEmpty()) {
            tell(Told(told, if (crossed) R.string.understood_crossed else if (choices.isNotEmpty()) R.string.understood_which_title else null))
        }
        command
    }

    /** Crosses off the open items the user picked for a note that didn't make clear which. */
    fun choose(store: NoteStore, note: Note, keys: Set<String>) {
        for (key in keys) {
            val id = key.drop(1).toLongOrNull() ?: continue
            if (key.startsWith("t")) store.setTodoDone(id, true, by = note.id)
            else store.setReminderState(id, Reminder.State.DONE, by = note.id)
        }
        store.update(note.id) { it.copy(choices = emptyList()) }
    }

    private fun String.capitalized() = replaceFirstChar { it.titlecase() }
}
