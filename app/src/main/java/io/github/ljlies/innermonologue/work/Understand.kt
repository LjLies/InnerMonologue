// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.work

import android.content.Context
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.ActionPrompt
import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.ai.NoteModel
import io.github.ljlies.innermonologue.ai.NotePrompt
import io.github.ljlies.innermonologue.ai.Timings
import io.github.ljlies.innermonologue.ai.WhenPrompt
import io.github.ljlies.innermonologue.data.Doable
import io.github.ljlies.innermonologue.data.Kind
import io.github.ljlies.innermonologue.data.Language
import io.github.ljlies.innermonologue.data.Night
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Todo
import io.github.ljlies.innermonologue.data.When
import io.github.ljlies.innermonologue.remind.Reminders
import intime.InTime
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Finds what a voice note asks for (to-dos, reminders, things done) and does it. */
object Understand {
    /** Asks the model; returns whether the note was only a command (nothing to tidy). */
    /**
     * The language to name for [note]: its own words' language; if they don't say, the speech
     * setting's; then the language of most of the other notes; then the phone's. Never none.
     */
    fun languageOf(context: Context, store: NoteStore, note: Note): String {
        val setting = Settings(context).noteLanguage
        return Language.of(note.transcript, setting)
            ?: Language.usual(store.notes.value.filter { it.id != note.id }.sortedByDescending { it.created }.map { it.transcript }, setting)
            ?: context.resources.configuration.locales[0].getDisplayLanguage(java.util.Locale.ENGLISH)
    }

    suspend fun run(context: Context, store: NoteStore, model: NoteModel, note: Note, onText: (String) -> Unit): Boolean {
        // No open to-dos go with the note: a note doesn't cross them off (docs/plan.md G1)
        val items = emptyList<Doable>()
        val method = runCatching { ActionPrompt.TimeMethod.valueOf(Settings(context).timeMethod) }.getOrDefault(ActionPrompt.TimeMethod.F)
        val output = model.generate(ActionPrompt.system(method), ActionPrompt.user(note.transcript, languageOf(context, store, note)), Timings.Kind.ACTIONS, onText)
        val actions = ActionPrompt.check(ActionPrompt.parse(output, items.size), note.transcript, items.map { it.text })
        // The parts of each reminder's time: in the answer itself (E), or from a second, narrow
        // request that sees the first one's time (B, D) or only the note (C)
        val times = actions.filterIsInstance<Action.Remind>().associateWith { a ->
            if (method == ActionPrompt.TimeMethod.E || method == ActionPrompt.TimeMethod.F) return@associateWith When.fields(a.whenText)?.let { When.withSameTime(it, note.transcript) }
            val whenText = if (method == ActionPrompt.TimeMethod.C) null else When.withSameTime(a.whenText, note.transcript)
            When.fields(model.generate(WhenPrompt.SYSTEM, WhenPrompt.user(note.transcript, whenText, a.what), Timings.Kind.WHEN) {})
        }
        // A note's one reminder: its time as InTime reads it in what was said, when it can (the
        // model's reading is kept for other languages, and for notes with several reminders)
        // When InTime reads the note's language but finds no time, the model's reading is used, but
        // always waits for the person to check it (LjL, 2026-12-13)
        val language = languageOf(context, store, note)
        val one = actions.filterIsInstance<Action.Remind>().singleOrNull()
        val found = one?.let { inTime(note.transcript, language, saidAt(note), Settings(context).night) }
        val missed = one != null && found == null && readsLanguage(language)
        return apply(
            context, store, note, actions, items, times,
            found = if (one != null && found != null) mapOf(one to found) else emptyMap(),
            unsure = if (missed) setOf(one!!) else emptySet(),
        )
    }

    /** What a note's counts call for (docs/plan.md G8). */
    enum class Plan { NOTHING, ONE_REMINDER, ONE_TODO, ASK }

    /**
     * From the tidy request's counts of [reminders] and [todos], and the number of [times] to come
     * InTime finds in the note: nothing, one reminder, one to-do, or [Plan.ASK], the to-do
     * request that lists each item. Two times to come with one reminder counted means the count
     * was probably short ("alle 5 chiama Anna e alle 7 le medicine" was counted as 1).
     */
    fun plan(reminders: Int, todos: Int, times: Int): Plan = when {
        reminders + todos == 0 -> Plan.NOTHING
        reminders == 1 && todos == 0 && times <= 1 -> Plan.ONE_REMINDER
        reminders == 0 && todos == 1 -> Plan.ONE_TODO
        else -> Plan.ASK
    }

    /**
     * After a tidy request that also counted reminders and to-dos ([counted]): does what the counts
     * call for, with the note's [title] as the text of a single reminder or to-do. Asks the to-do
     * request when there are several, or when the counts are missing.
     */
    suspend fun afterTidy(context: Context, store: NoteStore, model: NoteModel, note: Note, title: String, counted: NotePrompt.Parsed) {
        val reminders = counted.reminders
        val todos = counted.todos
        val language = languageOf(context, store, note)
        val said = saidAt(note)
        val times = futureTimes(note.transcript, language, said)
        val what = if (reminders == null || todos == null) Plan.ASK else plan(reminders, todos, times)
        val text = title.ifBlank { note.transcript.take(80) }
        when (what) {
            Plan.NOTHING -> store.update(note.id) { it.copy(understood = true) }
            Plan.ASK -> run(context, store, model, note) {}
            Plan.ONE_TODO -> apply(context, store, note, listOf(Action.Todo(text)), emptyList())
            Plan.ONE_REMINDER -> {
                val remind = Action.Remind("", text)
                val found = inTime(note.transcript, language, said, Settings(context).night)
                // no time InTime could read: the reminder waits to be checked, as with the model's guesses
                apply(
                    context, store, note, listOf(remind), emptyList(),
                    found = if (found != null) mapOf(remind to found) else emptyMap(),
                    unsure = if (found == null) setOf(remind) else emptySet(),
                )
            }
        }
    }

    /** How many times to come InTime finds in [transcript]: not said about the past, not only how long. */
    fun futureTimes(transcript: String, language: String?, said: LocalDateTime): Int {
        val code = if (language == null) null else IN_TIME[language] ?: return 0
        return InTime.analyse(transcript, code, said).times.count { t ->
            !t.past && !t.parts.copy(duration = null).isEmpty &&
                InTime.resolve(t.parts, said).start?.let { !it.isBefore(said.minusHours(1)) } == true
        }
    }

    /** A reminder's time as InTime read it: the moment, the words it came from, and its parts. */
    data class Found(val at: LocalDateTime, val words: String, val parts: String, val how: Night.Said = Night.Said.OTHER)

    /** The languages InTime reads, by the names [Language] gives them. */
    private val IN_TIME = mapOf("English" to "en", "Italian" to "it", "German" to "de", "French" to "fr", "Spanish" to "es", "Chinese" to "zh")

    /**
     * The time in [transcript] as InTime reads it, said at [said]; null in a language it doesn't
     * read, or if it finds no time. [language] null: not known, so InTime tries each of its own.
     */
    /** Whether InTime reads [language] (null: not known, so it tries all of its own). */
    fun readsLanguage(language: String?): Boolean = language == null || language in IN_TIME

    fun inTime(transcript: String, language: String?, said: LocalDateTime, night: Night.Window = Night.Window.DEFAULT): Found? {
        val started = System.currentTimeMillis()
        val code = if (language == null) null else IN_TIME[language] ?: return null
        val reading = InTime.analyse(transcript, code, said)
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
     * command.
     */
    fun apply(
        context: Context, store: NoteStore, note: Note, actions: List<Action>, items: List<Doable>,
        times: Map<Action.Remind, When.Fields?> = emptyMap(),
        found: Map<Action.Remind, Found> = emptyMap(),
        unsure: Set<Action.Remind> = emptySet(),
    ): Boolean {
        val zone = ZoneId.systemDefault()
        val said = LocalDateTime.ofInstant(Instant.ofEpochMilli(note.created), zone)
        val night = Settings(context).night
        val told = mutableListOf<String>()
        var choices = emptyList<String>()
        var reminded = false
        val checks = mutableListOf<Long>()
        var crossed = false
        val transcript = note.transcript
        for (a in actions) when (a) {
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
                val at = placed?.at ?: said.toLocalDate().plusDays(1).atTime(night.end).plusMinutes(30)
                val millis = at.atZone(zone).toInstant().toEpochMilli()
                val check = (f == null && (!a.sure || a in unsure)) || parsed == null || placed?.check == true
                val id = store.addReminder(note.id, a.what.capitalized(), millis, whenText, if (check) Reminder.State.CHECK else Reminder.State.PENDING)
                if (check) checks += id
                told += context.getString(
                    if (check) R.string.understood_reminder_check_line else R.string.understood_reminder_line,
                    Reminders.format(context, millis), a.what.capitalized(),
                )
                reminded = true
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
        if (told.isNotEmpty()) {
            val title = when {
                reminded -> R.string.understood_reminder
                crossed -> R.string.understood_crossed
                else -> R.string.understood_which_title
            }
            Reminders.understood(context, note.id, context.getString(title), told.joinToString("\n"), checks)
        }
        return command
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
