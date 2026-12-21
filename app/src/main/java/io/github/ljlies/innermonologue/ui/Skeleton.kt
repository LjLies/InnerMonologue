// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.work.Work
import kotlinx.coroutines.launch

/**
 * The reminders and to-dos the tidy answer counted, while the next step writes them: their
 * placeholders. Nothing when it counted none: the step still looks, quietly, and a card shows
 * only if it finds something.
 */
fun expected(note: Note, work: Work?): Pair<Int, Int>? {
    if (note.understood || work?.noteId != note.id) return null
    if (work.step != Work.Step.TIDYING && work.step != Work.Step.UNDERSTANDING) return null
    if (note.expectedReminders < 0 || note.expectedTodos < 0) return null
    // Don't let a malformed model answer create thousands of composables.
    val counted = note.expectedReminders.coerceIn(0, 12) to note.expectedTodos.coerceIn(0, 12)
    return counted.takeIf { it.first + it.second > 0 }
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
 * The note's reminders and to-dos card. It fades in, at first with as many placeholders as the
 * tidy answer counted ([expected]), which then give way to the items as they're written.
 * [hasItems]: whether [content] shows anything. A pinned card is filled with the secondary
 * container colour; a suggestion is an outlined, quieter card that swipes away. A pinned card
 * only gives a little when dragged, and calls [onPinnedSwipe] so that its [pin] can say why.
 */
@Composable
fun ColumnScope.TodoCardHost(
    note: Note, expected: Pair<Int, Int>?, hasItems: Boolean, onDismiss: () -> Unit,
    onPinnedSwipe: () -> Unit, pin: @Composable () -> Unit,
    footer: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = expected != null || hasItems,
        enter = fadeIn(tween(FADE_MS)) + expandVertically(),
        exit = fadeOut(tween(FADE_MS)) + shrinkVertically(),
    ) {
        key(note.id, note.pinned) {
            if (note.pinned) {
                Box(Modifier.rubberBand(onPinnedSwipe)) { CardBody(true, expected, pin, footer, content) }
            } else {
                val state = rememberSwipeToDismissBoxState()
                SwipeToDismissBox(
                    state = state, backgroundContent = {},
                    onDismiss = { onDismiss() },
                    modifier = Modifier.semantics { dismiss { onDismiss(); true } },
                ) { CardBody(false, expected, pin, footer, content) }
            }
        }
    }
}

@Composable
private fun CardBody(
    pinned: Boolean, expected: Pair<Int, Int>?, pin: @Composable () -> Unit,
    footer: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box {
        SoftCard(
            container = if (pinned) scheme.secondaryContainer else scheme.surfaceContainerLow,
            border = if (pinned) null else BorderStroke(1.dp, scheme.outlineVariant),
            modifier = Modifier.animateContentSize(),
        ) {
            AnimatedContent(expected, transitionSpec = { fadeIn(tween(FADE_MS)) togetherWith fadeOut(tween(FADE_MS)) }, label = "items") { e ->
                // Room on the right for the pin
                Column(Modifier.padding(end = 28.dp)) {
                    if (e != null) SkeletonItems(e.first, e.second) else content()
                }
            }
            footer()
        }
        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { pin() }
    }
}

/** Follows a sideways drag a little and springs back; past a few dp, calls [onPull] once. */
@Composable
private fun Modifier.rubberBand(onPull: () -> Unit): Modifier {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { 24.dp.toPx() }
    return this
        .graphicsLayer { translationX = offset.value }
        .pointerInput(Unit) {
            var pulled = false
            detectHorizontalDragGestures(
                onDragStart = { pulled = false },
                onDragEnd = { scope.launch { offset.animateTo(0f, spring()) } },
                onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
            ) { change, amount ->
                change.consume()
                scope.launch { offset.snapTo((offset.value + amount * 0.25f).coerceIn(-limit * 2, limit * 2)) }
                if (!pulled && kotlin.math.abs(offset.value) > limit) {
                    pulled = true
                    onPull()
                }
            }
        }
}

/**
 * Placeholders laid out like the card will be: a heading with an alarm for each counted
 * reminder, then the "To do" heading, each with rows of boxes and bars, pulsing.
 */
@Composable
private fun SkeletonItems(reminders: Int, todos: Int) {
    val alpha = pulse()
    val on = LocalContentColor.current
    val bar = on.copy(alpha = 0.16f)
    val description = stringResource(R.string.status_understanding)
    Column(Modifier.semantics { contentDescription = description }.graphicsLayer { this.alpha = alpha }) {
        repeat(reminders) { i ->
            GroupHeading(Icons.Filled.Alarm, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)) { Bar(0.35f, 12.dp, bar) }
            SkeletonRow(WIDTHS[i % WIDTHS.size], bar)
        }
        if (todos > 0) {
            GroupHeading(Glyphs.Checklist, on.copy(alpha = 0.5f)) { Bar(0.2f, 12.dp, bar) }
            repeat(todos) { i -> SkeletonRow(WIDTHS[(i + 1) % WIDTHS.size], bar) }
        }
    }
}

/** A box where a checkbox will be (where Material draws one) and a bar where its text will be. */
@Composable
private fun SkeletonRow(width: Float, bar: Color) {
    Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.padding(15.dp).size(18.dp).border(2.dp, bar, RoundedCornerShape(2.dp)))
        Bar(width, 16.dp, bar)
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

/**
 * Lines of text still to come, pulsing: an answer being written, or more notes being looked
 * through under an answer ([description] for screen readers).
 */
@Composable
fun PendingLines(lines: Int, description: String, modifier: Modifier = Modifier) {
    val alpha = pulse()
    val bar = LocalContentColor.current.copy(alpha = 0.2f)
    Column(
        modifier.semantics { contentDescription = description }.graphicsLayer { this.alpha = alpha },
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        repeat(lines) { i -> Bar(WIDTHS[i % WIDTHS.size], 14.dp, bar) }
    }
}

private const val PULSE_MS = 800
private const val FADE_MS = 400
