// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.height
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.ai.looksLikeJson
import io.github.ljlies.innerspeech.data.Doable
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Reminder
import io.github.ljlies.innerspeech.data.Todo
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.work.ProcessingService
import io.github.ljlies.innerspeech.remind.Reminders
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

    /** Makes a reminder waiting to be checked a to-do, with no time (LjL, 21 December). */
    fun toTodo(reminder: Reminder) {}

    /** Undoes what the voice note [noteId] understood. */
    fun undo(noteId: Long)

    /** Crosses off the items picked from a note's choices (none: the note asks no more). */
    fun choose(note: Note, keys: Set<String>)
}

/**
 * What the language model understood from a note, right under its title, so that a mistake is
 * seen and put right at once. Every group has a heading: each time over the reminders that ring
 * then (tap it to change the time), then "To do" over the to-dos. Items have their box on the
 * left, between the heading's icon and its text. The card's pin sits top right.
 */
@Composable
fun androidx.compose.foundation.layout.ColumnScope.UnderstoodCard(
    note: Note, todos: List<Todo>, reminders: List<Reminder>, crossed: List<Doable>, choices: List<Doable>, actions: TodoActions,
    expected: Pair<Int, Int>? = null,
) {
    val hasItems = todos.isNotEmpty() || reminders.isNotEmpty() || crossed.isNotEmpty() || choices.isNotEmpty()
    // Fewer items than the tidy answer counted: offer to look again, splitting lists
    // Fewer items than counted, or fewer reminders: "dal dentista fra una settimana e dal
    // cardiologo fra due" was counted 2 reminders and answered as 2 to-dos (LjL's ci542 log)
    val missing = note.understood && note.stage == Stage.DONE &&
        (note.expectedItems > todos.size + reminders.size || note.expectedReminders > reminders.size)
    var nudged by remember { mutableIntStateOf(0) }
    // A suggestion that has just appeared: its pin shakes once, to say that pinning it makes it
    // stick (LjL, 21 December). Once per card while the app runs; not for older cards.
    LaunchedEffect(note.id, note.pinned, hasItems) {
        if (note.pinned || !hasItems || System.currentTimeMillis() - note.created > FRESH_SUGGESTION_MS || !shaken.add(note.id)) {
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(400)
        nudged++
    }
    TodoCardHost(
        note, expected, hasItems || missing,
        onDismiss = { actions.dismiss(note.id) },
        onPinnedSwipe = { nudged++ },
        pin = { PinButton(note.pinned, nudged) { actions.pin(note.id, it) } },
        footer = {
            // Nothing found at all: the button says what it does, on a card that would otherwise be
            // empty but for it (LjL's screenshot, 19 December)
            if (missing && expected == null && !hasItems) {
                TextButton(onClick = { actions.expand(note.id) }) {
                    Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.look_again))
                }
            } else if (missing && expected == null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { actions.expand(note.id) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.FormatListBulleted,
                        contentDescription = stringResource(if (note.expectedItems == 1) R.string.retry else R.string.expand_items),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
    ) {
        // One heading per time; reminders at the same moment share it
        for ((_, group) in reminders.groupBy { it.at }.toSortedMap()) {
            ReminderGroup(group, actions, removable = note.pinned)
        }
        if (todos.isNotEmpty()) {
            GroupHeading(Glyphs.Checklist, LocalContentColor.current.copy(alpha = 0.75f)) {
                Text(stringResource(R.string.todo_title), style = MaterialTheme.typography.titleSmall)
            }
            for (t in todos) Removable(t, note.pinned, actions) { ItemRow(t, actions) }
        }
        if (crossed.isNotEmpty()) {
            Text(stringResource(R.string.understood_crossed), style = MaterialTheme.typography.titleSmall)
            for (item in crossed) Text("✓  " + item.text, style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = { actions.undo(note.id) }) { Text(stringResource(R.string.undo)) }
        }
        if (choices.isNotEmpty()) Choices(note, choices, actions)
    }
}

/** Suggestions whose pin has already shaken. */
private val shaken = mutableSetOf<Long>()

private const val FRESH_SUGGESTION_MS = 10 * 60_000L

/**
 * The card's pin, Material 3's "keep": solid in the theme's colour while the card is pinned (its
 * items are active), a muted outline while they're only suggested. [nudged] grows each time
 * someone tries to swipe a pinned card away: the pin gives a short shake, which says why the card
 * stayed.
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
            if (pinned) Glyphs.Pinned else Glyphs.Unpinned,
            contentDescription = stringResource(if (pinned) R.string.unpin_items else R.string.pin_items),
            tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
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

private const val BREATH_MS = 2000L

/** How faint a breathing time gets: clearly moving, but still readable. */
private const val BREATH_FAINTEST = 0.35f

/**
 * Fades slowly out and back, like breathing, to say that a time is still to be checked. The phase
 * comes from the frame's own time, so that all the times on the screen breathe together. Only the
 * layer is redrawn at each frame. Steady, at full strength, when the phone's animations are off.
 */
@Composable
private fun Modifier.breathing(): Modifier {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        while (true) withInfiniteAnimationFrameMillis { phase.floatValue = (it % BREATH_MS) / BREATH_MS.toFloat() }
    }
    return graphicsLayer {
        val breath = (1 - kotlin.math.cos(phase.floatValue * 2 * Math.PI).toFloat()) / 2
        alpha = 1f - (1f - BREATH_FAINTEST) * breath
    }
}

/** How far a heading's icon sits in from the card's edge: the items' boxes fall between it and its text. */
private val HEADING_INSET = 4.dp

/**
 * A group's heading on a card: an icon and its label. An item's box, under it, sits between the
 * icon's middle and the label, so items are indented only a little.
 */
@Composable
internal fun GroupHeading(
    icon: ImageVector, tint: Color, modifier: Modifier = Modifier, iconDescription: String? = null,
    iconModifier: Modifier = Modifier,
    label: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(HEADING_INSET))
        Icon(icon, contentDescription = iconDescription, tint = tint, modifier = iconModifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        label()
    }
}

/**
 * A time as a heading, and the reminders that ring then under it. Tapping the heading changes the
 * time of all of them. A time to check has a question mark in its alarm, in the error colour, and
 * breathes: it won't ring until it's confirmed.
 */
@Composable
private fun ReminderGroup(group: List<Reminder>, actions: TodoActions, removable: Boolean) {
    val context = LocalContext.current
    val first = group.first()
    val check = group.any { it.state == Reminder.State.CHECK }
    val urgent = check || group.any { it.state == Reminder.State.RINGING }
    val color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val breath = if (check) Modifier.breathing() else Modifier
    var changing by rememberSaveable(first.id) { mutableStateOf(false) }
    GroupHeading(
        if (check) Glyphs.AlarmCheck else Icons.Filled.Alarm, color,
        modifier = Modifier.clip(MaterialTheme.shapes.small).clickable { changing = true },
        iconDescription = if (check) stringResource(R.string.time_to_check) else null,
        iconModifier = breath,
    ) {
        Text(
            timeLine(context, first), style = MaterialTheme.typography.titleSmall, color = color,
            modifier = Modifier.weight(1f).then(breath).padding(vertical = 8.dp),
        )
        // A time to check may not be meant at all ("I need milk for tomorrow" made a reminder of a
        // to-do): checking it confirms it, and an X in the time's colour says "no time", leaving
        // to-dos (LjL, 21 December: an icon, not words; not on times that are sure)
        if (check) IconButton(onClick = { group.filter { it.state == Reminder.State.CHECK }.forEach(actions::toTodo) }) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.reminder_to_todo), tint = color)
        }
    }
    val said = first.said
    if (said.isNotBlank() && !looksLikeJson(said)) Text(
        stringResource(R.string.reminder_said, said), style = MaterialTheme.typography.labelMedium,
        color = LocalContentColor.current.copy(alpha = 0.75f), modifier = Modifier.padding(start = HEADING_INSET + 32.dp),
    )
    for (r in group) Removable(r, removable, actions) { ItemRow(r, actions) }
    // Confirming the time in the picker is what checking it means; it moves every item under it
    if (changing) ReminderTimeDialog(first.at) { at ->
        changing = false
        if (at != null) for (r in group) actions.changeTime(r, at)
    }
}

/** An item on a card: its box and its text, which fades to a new wording as the model refines it. */
@Composable
private fun ItemRow(item: Doable, actions: TodoActions) {
    val done = when (item) {
        is Todo -> item.done != null
        is Reminder -> !item.open
    }
    val color = LocalContentColor.current.let { if (done) it.copy(alpha = 0.6f) else it }
    Row(Modifier.fillMaxWidth().clickable { actions.setDone(item, !done) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = done, onCheckedChange = { actions.setDone(item, it) })
        Crossfade(item.text, Modifier.weight(1f), label = "item text") { text ->
            Text(
                text, style = MaterialTheme.typography.bodyLarge, color = color,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

/** "Tomorrow at 18:00 · In 26 hours", as Android words it. */
private fun timeLine(context: android.content.Context, r: Reminder): String {
    val now = System.currentTimeMillis()
    val until = if (r.open && r.at > now) " · " + android.text.format.DateUtils.getRelativeTimeSpanString(
        r.at, now, android.text.format.DateUtils.MINUTE_IN_MILLIS,
    ) else ""
    return Reminders.format(context, r.at) + until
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

/** A to-do in the list of every note's to-dos: its box, what it says, and its note's title; tapping it opens the note. */
@Composable
fun TodoRow(todo: Todo, actions: TodoActions, showNote: String?) {
    ListRow(todo, done = todo.done != null, actions, meta = null, showNote = showNote)
}

/**
 * A reminder in the list of every note's reminders, with its box in the same column as the
 * to-dos': what it says, then its time and its note's title on one small line.
 */
@Composable
fun ReminderRow(r: Reminder, actions: TodoActions, showNote: String) {
    val context = LocalContext.current
    val check = r.state == Reminder.State.CHECK
    val late = r.open && (r.state == Reminder.State.RINGING || r.at < System.currentTimeMillis())
    val color = if (check || late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val breath = if (check) Modifier.breathing() else Modifier
    ListRow(r, done = !r.open, actions, showNote = showNote, meta = {
        Icon(
            if (check) Glyphs.AlarmCheck else Icons.Filled.Alarm,
            contentDescription = if (check) stringResource(R.string.time_to_check) else null,
            tint = color, modifier = breath.size(15.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(timeLine(context, r), style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, modifier = breath)
    })
}

@Composable
private fun ListRow(
    item: Doable, done: Boolean, actions: TodoActions, showNote: String?,
    meta: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)?,
) {
    Row(
        Modifier.fillMaxWidth().clickable { actions.open(item.noteId) },
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(checked = done, onCheckedChange = { actions.setDone(item, it) })
        Column(Modifier.weight(1f).padding(top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.text, style = MaterialTheme.typography.bodyMedium,
                textDecoration = if (done) TextDecoration.LineThrough else null,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            if (meta != null || !showNote.isNullOrBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta != null) {
                    meta()
                    if (!showNote.isNullOrBlank()) Text(
                        "  ·  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!showNote.isNullOrBlank()) Text(
                    showNote, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
            }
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
/**
 * The to-do view: open reminders, open to-dos and the latest done, as rows of the notes list
 * itself, so only the rows on screen are drawn (LjL, 20 December: with 58 to-dos the view took
 * a moment to open, drawn all at once). Each group still looks like one card.
 */
fun LazyListScope.todoItems(notes: List<Note>, todos: List<Todo>, reminders: List<Reminder>, actions: TodoActions) {
    val titles = notes.associate { it.id to it.displayTitle }
    val open = reminders.filter { it.open }
    val openTodos = todos.filter { it.done == null }
    val done: List<Doable> = (todos.filter { it.done != null }.map { it to it.done!! } + reminders.filter { !it.open }.map { it to it.at })
        .sortedByDescending { it.second }.take(MAX_DONE_SHOWN).map { it.first }
    if (open.isEmpty() && openTodos.isEmpty()) item(key = "todo-empty") {
        Text(
            stringResource(R.string.todo_empty), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
        )
    }
    fun row(item: Doable) = @Composable {
        when (item) {
            is Todo -> TodoRow(item, actions, showNote = titles[item.noteId].orEmpty())
            is Reminder -> ReminderRow(item, actions, showNote = titles[item.noteId].orEmpty())
        }
    }
    if (open.isNotEmpty()) cardGroup("reminders", R.string.reminders_title, open, ::row)
    if (openTodos.isNotEmpty()) cardGroup("todos", R.string.todo_title, openTodos, ::row)
    if (done.isNotEmpty()) {
        item(key = "done-title") { SectionTitle(stringResource(R.string.todo_done_title)) }
        cardGroup("done", null, done, ::row)
    }
}

/** [rows] as one card: a heading ([title]) on top, each row an item of its own. */
private fun LazyListScope.cardGroup(key: String, title: Int?, rows: List<Doable>, row: (Doable) -> @Composable () -> Unit) {
    if (title != null) item(key = "$key-title") {
        CardPart(first = true, last = false) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
    itemsIndexed(rows, key = { _, it -> "$key-${if (it is Todo) "t" else "r"}${it.id}" }) { i, item ->
        CardPart(first = title == null && i == 0, last = i == rows.lastIndex) { row(item)() }
    }
    item(key = "$key-gap") { Spacer(Modifier.height(12.dp)) }
}

/** A slice of a card: rounded at the top if [first], at the bottom if [last]. */
@Composable
private fun CardPart(first: Boolean, last: Boolean, content: @Composable () -> Unit) {
    val corner = (MaterialTheme.shapes.large as? androidx.compose.foundation.shape.CornerBasedShape)
    val none = androidx.compose.foundation.shape.CornerSize(0.dp)
    val shape = when {
        corner == null -> androidx.compose.ui.graphics.RectangleShape
        first && last -> corner
        first -> corner.copy(bottomStart = none, bottomEnd = none)
        last -> corner.copy(topStart = none, topEnd = none)
        else -> androidx.compose.ui.graphics.RectangleShape
    }
    androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = shape, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = if (first) 20.dp else 4.dp, bottom = if (last) 20.dp else 4.dp)) { content() }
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
    private val store get() = io.github.ljlies.innerspeech.App.storeOf(context)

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
        // Pinned here: the notification of a suggestion is out of date, and the card says it all
        Reminders.clearUnderstood(context, noteId)
    }

    override fun dismiss(noteId: Long) {
        if (store.dismissCard(noteId)) Reminders.clearUnderstood(context, noteId)
    }

    override fun expand(noteId: Long) = ProcessingService.expand(context, noteId)

    override fun changeTime(reminder: Reminder, at: Long) {
        store.setReminderTime(reminder.id, at)
    }
    override fun toTodo(reminder: Reminder) {
        taken(reminder.noteId)
        store.deleteReminder(reminder.id)
        val todo = store.addTodo(reminder.noteId, reminder.text)
        Reminders.clearUnderstood(context, reminder.noteId)
        // A tap on a reminder that was right can be undone from the snackbar, as a removal can
        onRemoved(reminder) {
            store.deleteTodo(todo)
            store.addReminder(reminder.noteId, reminder.text, reminder.at, reminder.said, reminder.state)
        }
    }

    override fun open(noteId: Long) = onOpen(noteId)
    override fun undo(noteId: Long) = Reminders.undo(context, noteId)
    override fun choose(note: Note, keys: Set<String>) = io.github.ljlies.innerspeech.work.Understand.choose(store, note, keys)
}
