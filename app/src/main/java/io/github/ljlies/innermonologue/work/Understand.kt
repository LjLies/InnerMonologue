// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.work

import android.content.Context
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.ActionPrompt
import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.ai.NoteModel
import io.github.ljlies.innermonologue.ai.Timings
import io.github.ljlies.innermonologue.ai.WhenPrompt
import io.github.ljlies.innermonologue.data.Doable
import io.github.ljlies.innermonologue.data.Kind
import io.github.ljlies.innermonologue.data.Language
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Todo
import io.github.ljlies.innermonologue.data.When
import io.github.ljlies.innermonologue.remind.Reminders
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Finds what a voice note asks for (to-dos, reminders, things done) and does it. */
object Understand {
    /** Asks the model; returns whether the note was only a command (nothing to tidy). */
    suspend fun run(context: Context, store: NoteStore, model: NoteModel, note: Note, onText: (String) -> Unit): Boolean {
        // No open to-dos go with the note: a note doesn't cross them off (docs/plan.md G1)
        val items = emptyList<Doable>()
        val method = runCatching { ActionPrompt.TimeMethod.valueOf(Settings(context).timeMethod) }.getOrDefault(ActionPrompt.TimeMethod.F)
        val output = model.generate(ActionPrompt.system(method), ActionPrompt.user(note.transcript, Language.of(note.transcript, Settings(context).noteLanguage)), Timings.Kind.ACTIONS, onText)
        val actions = ActionPrompt.check(ActionPrompt.parse(output, items.size), note.transcript, items.map { it.text })
        // The parts of each reminder's time: in the answer itself (E), or from a second, narrow
        // request that sees the first one's time (B, D) or only the note (C)
        val times = actions.filterIsInstance<Action.Remind>().associateWith { a ->
            if (method == ActionPrompt.TimeMethod.E || method == ActionPrompt.TimeMethod.F) return@associateWith When.fields(a.whenText)?.let { When.withSameTime(it, note.transcript) }
            val whenText = if (method == ActionPrompt.TimeMethod.C) null else When.withSameTime(a.whenText, note.transcript)
            When.fields(model.generate(WhenPrompt.SYSTEM, WhenPrompt.user(note.transcript, whenText, a.what), Timings.Kind.WHEN) {})
        }
        return apply(context, store, note, actions, items, times)
    }

    /**
     * Does what [actions] say for [note]; [items] are the open to-dos and reminders as numbered
     * for the model; [times] are the parts of each reminder's time, as the model read them.
     * Times are worked out from when the note was recorded. Returns whether the note was only a
     * command.
     */
    fun apply(
        context: Context, store: NoteStore, note: Note, actions: List<Action>, items: List<Doable>,
        times: Map<Action.Remind, When.Fields?> = emptyMap(),
    ): Boolean {
        val zone = ZoneId.systemDefault()
        val said = LocalDateTime.ofInstant(Instant.ofEpochMilli(note.created), zone)
        val told = mutableListOf<String>()
        var choices = emptyList<String>()
        var reminded = false
        var crossed = false
        val transcript = note.transcript
        for (a in actions) when (a) {
            is Action.Todo -> store.addTodo(note.id, a.text.capitalized(), note.created)
            is Action.Remind -> {
                // Not understood: the day after at 9, shown with the words it came from. Not sure
                // (the model's "?" or a time it couldn't read): it waits for the person to check
                val whenText = When.withSameTime(a.whenText, transcript)
                val parsed = times[a]?.let { When.at(it, said) }
                val at = parsed ?: said.toLocalDate().plusDays(1).atTime(When.DEFAULT_TIME)
                val millis = at.atZone(zone).toInstant().toEpochMilli()
                val check = !a.sure || parsed == null
                store.addReminder(note.id, a.what.capitalized(), millis, whenText, if (check) Reminder.State.CHECK else Reminder.State.PENDING)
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
            Reminders.understood(context, note.id, context.getString(title), told.joinToString("\n"))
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
