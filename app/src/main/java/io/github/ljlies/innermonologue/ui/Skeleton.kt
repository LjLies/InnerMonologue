// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.key
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.work.Work

/** Show a neutral placeholder even when the first pass found nothing. */
fun expected(note: Note, work: Work?): Pair<Int, Int>? {
    if (note.understood || work?.noteId != note.id) return null
    val counted = work.step == Work.Step.TIDYING && note.expectedReminders >= 0 && note.expectedTodos >= 0
    if (!counted && work.step != Work.Step.UNDERSTANDING) return null
    // Don't let a malformed model answer create thousands of composables.
    return note.expectedReminders.coerceIn(0, 12) to note.expectedTodos.coerceIn(0, 12)
}

/** The slow pulse of things still loading, as Material's placeholders do. */
@Composable
private fun pulse(): Float {
    val t = rememberInfiniteTransition(label = "pulse")
    val alpha by t.animateFloat(0.45f, 1f, infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse), label = "alpha")
    return alpha
}

/** A grey bar where text will be. */
@Composable
private fun Bar(fraction: Float, height: Dp, color: Color, modifier: Modifier = Modifier) =
    Box(modifier.fillMaxWidth(fraction).height(height).background(color, RoundedCornerShape(height / 2)))

private val WIDTHS = listOf(0.7f, 0.5f, 0.85f, 0.6f)

/**
 * The note's reminders and to-dos card. It slides in from the left (it will be swiped away), at
 * first with as many placeholders as the tidy answer counted ([expected]), which then give way
 * to the items as they're written. [hasItems]: whether [content] shows anything.
 */
@Composable
fun ColumnScope.TodoCardHost(
    note: Note, expected: Pair<Int, Int>?, hasItems: Boolean, onDismiss: () -> Unit,
    footer: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = expected != null || hasItems,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = fadeOut(),
    ) {
        key(note.id) {
            val state = rememberSwipeToDismissBoxState()
            SwipeToDismissBox(
                state = state, backgroundContent = {}, gesturesEnabled = !note.pinned,
                enableDismissFromStartToEnd = !note.pinned, enableDismissFromEndToStart = !note.pinned,
                onDismiss = { onDismiss() },
                modifier = Modifier.semantics {
                    if (!note.pinned) dismiss { onDismiss(); true }
                },
            ) {
                SoftCard(
                    container = if (note.pinned) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.animateContentSize().alpha(if (note.pinned) 1f else 0.75f),
                ) {
                    AnimatedContent(expected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "items") { e ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (e != null) SkeletonItems(e.first, e.second) else content()
                        }
                    }
                    footer()
                }
            }
        }
    }
}

/** Placeholder rows shaped like reminders and to-dos, pulsing, until the real ones are written. */
@Composable
private fun ColumnScope.SkeletonItems(reminders: Int, todos: Int) {
    val alpha = pulse()
    val on = MaterialTheme.colorScheme.onSecondaryContainer
    val bar = on.copy(alpha = 0.16f)
    val description = stringResource(R.string.status_understanding)
    Column(Modifier.semantics { contentDescription = description }.graphicsLayer { this.alpha = alpha }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (reminders + todos == 0) {
            Bar(0.75f, 16.dp, bar)
            Bar(0.45f, 12.dp, bar)
        }
        repeat(reminders) { i ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Filled.Alarm, contentDescription = null, tint = bar,
                    modifier = Modifier.padding(top = 12.dp, start = 12.dp, end = 12.dp).size(22.dp),
                )
                Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Bar(WIDTHS[i % WIDTHS.size], 16.dp, bar)
                    Bar(0.4f, 12.dp, bar)
                }
            }
        }
        if (todos > 0) {
            Text(stringResource(R.string.todo_title), style = MaterialTheme.typography.titleSmall, color = on)
            repeat(todos) { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = false, onCheckedChange = null, enabled = false, modifier = Modifier.padding(12.dp))
                    Bar(WIDTHS[(i + 1) % WIDTHS.size], 16.dp, bar, Modifier.padding(end = 12.dp))
                }
            }
        }
    }
}

/** On a note's card in the list: the counts known so far, pulsing, in place of the summary. */
@Composable
fun SkeletonSummary(reminders: Int, todos: Int) {
    val alpha = pulse()
    val color = MaterialTheme.colorScheme.primary
    Row(Modifier.graphicsLayer { this.alpha = alpha }, verticalAlignment = Alignment.CenterVertically) {
        if (reminders + todos == 0) Bar(0.4f, 12.dp, color.copy(alpha = 0.2f))
        if (reminders > 0) {
            Icon(Icons.Filled.Alarm, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Box(Modifier.width(72.dp).height(12.dp).background(color.copy(alpha = 0.2f), RoundedCornerShape(6.dp)))
            Spacer(Modifier.width(12.dp))
        }
        if (todos > 0) Text(
            "☐ " + pluralStringResource(R.plurals.todo_count, todos, todos),
            style = MaterialTheme.typography.labelLarge, color = color,
        )
    }
}

private const val PULSE_MS = 800
