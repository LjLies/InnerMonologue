// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Doable
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Todo
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.work.ProcessingService
import io.github.ljlies.innermonologue.remind.Reminders
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** What the buttons on to-dos and reminders do. */
interface TodoActions {
    fun setDone(item: Doable, done: Boolean)
    fun pin(noteId: Long, pinned: Boolean)
    fun dismiss(noteId: Long)
    fun expand(noteId: Long)
    fun changeTime(reminder: Reminder, at: Long)
    fun open(noteId: Long)

    /** Removes one item from a pinned card (it can be put back from the snackbar). */
    fun remove(item: Doable) {}

    /** Undoes what the voice note [noteId] understood. */
    fun undo(noteId: Long)

    /** Crosses off the items picked from a note's choices (none: the note asks no more). */
    fun choose(note: Note, keys: Set<String>)
}

/**
 * What the language model understood from a note, right under its title, so that a mistake is
 * seen and put right at once: its reminders grouped under their times, then its to-dos, what it
 * crossed off, and the question when it couldn't tell which. Every item is a row with its box on
 * the left; a time is a heading over the items that ring then. The card's pin sits top right.
 */
@Composable
fun androidx.compose.foundation.layout.ColumnScope.UnderstoodCard(
    note: Note, todos: List<Todo>, reminders: List<Reminder>, crossed: List<Doable>, choices: List<Doable>, actions: TodoActions,
    expected: Pair<Int, Int>? = null,
) {
    val hasItems = todos.isNotEmpty() || reminders.isNotEmpty() || crossed.isNotEmpty() || choices.isNotEmpty()
    // Fewer items than the tidy answer counted: offer to look again, splitting lists
    val missing = note.understood && note.stage == Stage.DONE && note.expectedItems > todos.size + reminders.size
    var nudged by remember { mutableIntStateOf(0) }
    TodoCardHost(
        note, expected, hasItems || missing,
        onDismiss = { actions.dismiss(note.id) },
        onPinnedSwipe = { nudged++ },
        pin = { PinButton(note.pinned, nudged) { actions.pin(note.id, it) } },
        footer = {
            if (missing && expected == null) IconButton(onClick = { actions.expand(note.id) }) {
                Icon(
                    Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = stringResource(if (note.expectedItems == 1) R.string.retry else R.string.expand_items),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        val onCard = MaterialTheme.colorScheme.onSecondaryContainer
        // One heading per time; reminders at the same moment share it
        for ((_, group) in reminders.groupBy { it.at }.toSortedMap()) {
            ReminderGroup(group, actions, removable = note.pinned)
        }
        for (t in todos) Removable(t, note.pinned, actions) { TodoRow(t, actions, showNote = null) }
        if (crossed.isNotEmpty()) {
            Text(stringResource(R.string.understood_crossed), style = MaterialTheme.typography.titleSmall, color = onCard)
            for (item in crossed) Text("✓  " + item.text, style = MaterialTheme.typography.bodyLarge, color = onCard)
            TextButton(onClick = { actions.undo(note.id) }) { Text(stringResource(R.string.undo)) }
        }
        if (choices.isNotEmpty()) Choices(note, choices, actions)
    }
}

/**
 * The card's pin: filled while the card is pinned (its items are active), an outline while
 * they're only suggested. [nudged] grows each time someone tries to swipe a pinned card away:
 * the pin gives a short shake, which says why the card stayed.
 */
@Composable
private fun PinButton(pinned: Boolean, nudged: Int, onChange: (Boolean) -> Unit) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(nudged) {
        if (nudged == 0) return@LaunchedEffect
        for (a in listOf(-18f, 16f, -12f, 8f, -4f, 0f)) angle.animateTo(a, tween(55))
    }
    IconToggleButton(checked = pinned, onCheckedChange = onChange) {
        Icon(
            if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            contentDescription = stringResource(if (pinned) R.string.unpin_items else R.string.pin_items),
            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.graphicsLayer { rotationZ = angle.value },
        )
    }
}

/** On a pinned card, a row swipes away on its own (the card itself stays). */
@Composable
private fun Removable(item: Doable, enabled: Boolean, actions: TodoActions, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    key(item.key) {
        val state = rememberSwipeToDismissBoxState()
        SwipeToDismissBox(
            state = state, backgroundContent = {},
            onDismiss = { actions.remove(item) },
            modifier = Modifier.semantics { dismiss { actions.remove(item); true } },
        ) { content() }
    }
}

/** A time as a heading (tap it to change it), and the reminders that ring then under it. */
@Composable
private fun ReminderGroup(group: List<Reminder>, actions: TodoActions, removable: Boolean) {
    val context = LocalContext.current
    val first = group.first()
    val check = group.any { it.state == Reminder.State.CHECK }
    val urgent = check || group.any { it.state == Reminder.State.RINGING }
    val color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    var changing by rememberSaveable(first.id) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { changing = true }
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Alarm, contentDescription = null, tint = color,
                modifier = Modifier.padding(horizontal = 13.dp).size(22.dp),
            )
            Text(
                timeLine(context, first, check), style = MaterialTheme.typography.titleSmall, color = color,
                modifier = Modifier.weight(1f),
            )
        }
        val said = first.said
        if (said.isNotBlank() && !looksLikeJson(said)) Text(
            stringResource(R.string.reminder_said, said), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 48.dp),
        )
    }
    for (r in group) Removable(r, removable, actions) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemBox(r, actions)
        }
    }
    // Confirming the time in the picker is what "check the time" asks; it moves every item under it
    if (changing) ReminderTimeDialog(first.at) { at ->
        changing = false
        if (at != null) for (r in group) actions.changeTime(r, at)
    }
}

/** The box and the text of a reminder under its time. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ItemBox(r: Reminder, actions: TodoActions) {
    val done = !r.open
    Checkbox(checked = done, onCheckedChange = { actions.setDone(r, it) })
    Text(
        r.text, style = MaterialTheme.typography.bodyLarge,
        textDecoration = if (done) TextDecoration.LineThrough else null,
        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f).clickable { actions.setDone(r, !done) }.padding(vertical = 8.dp),
    )
}

/** "Tomorrow at 18:00 · In 26 hours", as Android words it, or the same asking to be checked. */
private fun timeLine(context: android.content.Context, r: Reminder, check: Boolean): String {
    val now = System.currentTimeMillis()
    val until = if (r.open && r.at > now) " · " + android.text.format.DateUtils.getRelativeTimeSpanString(
        r.at, now, android.text.format.DateUtils.MINUTE_IN_MILLIS,
    ) else ""
    val time = Reminders.format(context, r.at) + until
    return if (check) context.getString(R.string.reminder_check, time) else time
}

@Composable
private fun Choices(note: Note, choices: List<Doable>, actions: TodoActions) {
    var picked by rememberSaveable(note.id) { mutableStateOf(setOf<String>()) }
    Text(stringResource(R.string.understood_which), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    for (item in choices) {
        val on = item.key in picked
        Row(
            Modifier.fillMaxWidth().clickable { picked = if (on) picked - item.key else picked + item.key },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = on, onCheckedChange = { picked = if (on) picked - item.key else picked + item.key })
            Text(item.text, style = MaterialTheme.typography.bodyLarge)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onClick = { actions.choose(note, picked) }, enabled = picked.isNotEmpty()) { Text(stringResource(R.string.cross_off)) }
        TextButton(onClick = { actions.choose(note, emptySet()) }) { Text(stringResource(R.string.none_of_these)) }
    }
}

/** A to-do with its box; [showNote], when given, is the title of the note it came from. */
@Composable
fun TodoRow(todo: Todo, actions: TodoActions, showNote: String?) {
    val done = todo.done != null
    Row(
        Modifier.fillMaxWidth().clickable { if (showNote != null) actions.open(todo.noteId) else actions.setDone(todo, !done) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = done, onCheckedChange = { actions.setDone(todo, it) })
        Column(Modifier.weight(1f)) {
            Text(
                todo.text, style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            if (!showNote.isNullOrBlank()) Text(
                showNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A reminder in the list of every note's reminders: its box on the left like a to-do's, what it
 * says, its time, and the title of its note; tapping it opens the note.
 */
@Composable
fun ReminderRow(r: Reminder, actions: TodoActions, showNote: String) {
    val context = LocalContext.current
    val done = !r.open
    val check = r.state == Reminder.State.CHECK
    val urgent = r.state == Reminder.State.RINGING || check
    Row(
        Modifier.fillMaxWidth().clickable { actions.open(r.noteId) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = done, onCheckedChange = { actions.setDone(r, it) })
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(
                r.text, style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                Icon(Icons.Filled.Alarm, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(timeLine(context, r, check), style = MaterialTheme.typography.labelLarge, color = color)
            }
            if (showNote.isNotBlank()) Text(
                showNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Picks a day, then a time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimeDialog(initial: Long, onDone: (Long?) -> Unit) {
    val zone = ZoneId.systemDefault()
    val start = remember(initial) { LocalDateTime.ofInstant(Instant.ofEpochMilli(initial), zone) }
    var day by rememberSaveable { mutableStateOf<Long?>(null) } // epoch day, once picked
    if (day == null) {
        // The date picker works in UTC days
        val dates = rememberDatePickerState(initialSelectedDateMillis = start.toLocalDate().atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { onDone(null) },
            confirmButton = {
                TextButton(onClick = { day = (dates.selectedDateMillis ?: return@TextButton) / 86_400_000L }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(dates) }
    } else {
        val context = LocalContext.current
        val time = rememberTimePickerState(start.hour, start.minute, android.text.format.DateFormat.is24HourFormat(context))
        AlertDialog(
            onDismissRequest = { onDone(null) },
            text = { TimePicker(time) },
            confirmButton = {
                TextButton(onClick = {
                    val at = LocalDateTime.of(LocalDate.ofEpochDay(day!!), LocalTime.of(time.hour, time.minute))
                    onDone(at.atZone(zone).toInstant().toEpochMilli())
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { onDone(null) }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * Every note's reminders and to-dos in one list: reminders to come, open to-dos, then the
 * ones done lately.
 */
@Composable
fun TodoList(notes: List<Note>, todos: List<Todo>, reminders: List<Reminder>, actions: TodoActions) {
    val titles = remember(notes) { notes.associate { it.id to it.displayTitle } }
    val open = reminders.filter { it.open }
    val openTodos = todos.filter { it.done == null }
    val done: List<Doable> = remember(todos, reminders) {
        (todos.filter { it.done != null }.map { it to it.done!! } + reminders.filter { !it.open }.map { it to it.at })
            .sortedByDescending { it.second }.take(MAX_DONE_SHOWN).map { it.first }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (open.isEmpty() && openTodos.isEmpty()) {
            Text(
                stringResource(R.string.todo_empty), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
            )
        }
        if (open.isNotEmpty()) SoftCard {
            Text(stringResource(R.string.reminders_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            for (r in open) ReminderRow(r, actions, showNote = titles[r.noteId].orEmpty())
        }
        if (openTodos.isNotEmpty()) SoftCard {
            Text(stringResource(R.string.todo_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            for (t in openTodos) TodoRow(t, actions, showNote = titles[t.noteId].orEmpty())
        }
        if (done.isNotEmpty()) {
            SectionTitle(stringResource(R.string.todo_done_title))
            SoftCard {
                for (item in done) when (item) {
                    is Todo -> TodoRow(item, actions, showNote = titles[item.noteId].orEmpty())
                    is Reminder -> ReminderRow(item, actions, showNote = titles[item.noteId].orEmpty())
                }
            }
        }
        Spacer(Modifier.width(1.dp))
    }
}

/** A short line for a note's card: its next reminder and how many to-dos are open. */
@Composable
fun TodoSummary(todos: List<Todo>, reminders: List<Reminder>) {
    val context = LocalContext.current
    val next = reminders.filter { it.open }.minByOrNull { it.at }
    val open = todos.count { it.done == null }
    if (next == null && open == 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (next != null) {
            Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(Reminders.format(context, next.at), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
        }
        if (open > 0) Text(
            "☐ " + androidx.compose.ui.res.pluralStringResource(R.plurals.todo_count, open, open),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        )
    }
}

private const val MAX_DONE_SHOWN = 20

/** [TodoActions] on the app's notes. */
class StoreTodoActions(
    private val context: android.content.Context,
    private val onOpen: (Long) -> Unit,
    /** Shows that [item] was removed, with a way to put it back ([restore]). */
    private val onRemoved: (item: Doable, restore: () -> Unit) -> Unit = { _, _ -> },
) : TodoActions {
    private val store get() = io.github.ljlies.innermonologue.App.storeOf(context)

    /**
     * Once the person ticks or removes an item, the card is theirs: the tidy answer's count no
     * longer offers to look again for more items.
     */
    private fun taken(noteId: Long) {
        store.update(noteId) { if (it.expectedItems > 0) it.copy(expectedReminders = -1, expectedTodos = -1) else it }
    }

    override fun remove(item: Doable) {
        taken(item.noteId)
        when (item) {
            is Todo -> {
                store.deleteTodo(item.id)
                onRemoved(item) {
                    val id = store.addTodo(item.noteId, item.text, item.created)
                    if (item.done != null) store.setTodoDone(id, true)
                }
            }
            is Reminder -> {
                store.deleteReminder(item.id)
                onRemoved(item) { store.addReminder(item.noteId, item.text, item.at, item.said, item.state) }
            }
        }
    }

    override fun setDone(item: Doable, done: Boolean) {
        if (done) taken(item.noteId)
        when (item) {
            is Todo -> { store.setTodoDone(item.id, done) }
            is Reminder -> if (done) store.setReminderState(item.id, Reminder.State.DONE)
            // Not done after all: it waits for its time again, or rings again if that has passed
            else store.setReminderTime(item.id, maxOf(item.at, System.currentTimeMillis() + 1000))
        }
    }

    override fun pin(noteId: Long, pinned: Boolean) {
        store.update(noteId) { it.copy(pinned = pinned) }
        if (!pinned) Reminders.clearUnderstood(context, noteId)
    }

    override fun dismiss(noteId: Long) {
        if (store.dismissCard(noteId)) Reminders.clearUnderstood(context, noteId)
    }

    override fun expand(noteId: Long) = ProcessingService.expand(context, noteId)

    override fun changeTime(reminder: Reminder, at: Long) {
        store.setReminderTime(reminder.id, at)
    }
    override fun open(noteId: Long) = onOpen(noteId)
    override fun undo(noteId: Long) = Reminders.undo(context, noteId)
    override fun choose(note: Note, keys: Set<String>) = io.github.ljlies.innermonologue.work.Understand.choose(store, note, keys)
}
