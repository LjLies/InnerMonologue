// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import intime.TimeRange
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.ai.AskedTime
import io.github.ljlies.innerspeech.ai.RangeReading
import io.github.ljlies.innerspeech.ai.RangeRequest
import io.github.ljlies.innerspeech.ai.begun
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * The time a question names, as the app understood it (LjL, 24 December): the question's words
 * and the dates they were read as, and under each reading a line for the reminders due and one for
 * the notes written, with the range on it as a bar, a dot for each and a mark for now. Of too many, the
 * ones Gemma reads have larger dots. It's there
 * while the answer is awaited, and shows when a time was read wrongly or not at all.
 * With nothing due or written then, which is known at once, it says so and draws no lines (LjL);
 * nor does it for one reading of two with nothing in it, mostly left out ([AskedTime.shown]).
 */
@Composable
fun AskedTimeline(time: AskedTime, on: Color) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.ask_time_words, time.words), style = MaterialTheme.typography.labelLarge, color = on)
        if (time.empty) {
            Text(time.readings.map { rangeText(context, it.range, time.now) }.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium, color = on)
            Text(stringResource(R.string.ask_nothing_then), style = MaterialTheme.typography.bodyMedium, color = on)
            return@Column
        }
        for (r in time.shown) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val dates = rangeText(context, r.range, time.now)
            if (r.empty) {
                Text(stringResource(R.string.ask_time_none, dates), style = MaterialTheme.typography.bodyMedium, color = on)
                return@Column
            }
            Text(dates, style = MaterialTheme.typography.bodyMedium, color = on)
            Lane(Icons.Filled.Alarm, stringResource(R.string.ask_time_reminders, r.due.size), r, time.now, r.due.map { it.at }, r.dueRead.map { it.at }, on)
            // Nothing has been written in a time to come
            if (r.range.begun(time.now)) {
                Lane(Icons.AutoMirrored.Filled.Notes, stringResource(R.string.ask_time_notes, r.written.size), r, time.now, r.written.map { it.created }, r.writtenRead.map { it.created }, on)
            }
        }
        if (time.cut) Text(
            stringResource(R.string.ask_time_cut, RangeRequest.MAX_REMINDERS, RangeRequest.MAX_NOTES),
            style = MaterialTheme.typography.bodySmall, color = on,
        )
        if (time.outside) Text(stringResource(R.string.ask_time_outside), style = MaterialTheme.typography.bodySmall, color = on)
    }
}

/** One line: what is counted, and the range with a dot at each of [items], larger for the ones in [read]. */
@Composable
private fun Lane(icon: ImageVector, label: String, reading: RangeReading, now: LocalDateTime, items: List<Long>, read: List<Long>, on: Color) {
    val bar = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val zone = ZoneId.systemDefault()
    fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
    val nowMs = ms(now)
    val from = reading.range.from?.let(::ms)
    val to = reading.range.to?.let(::ms)
    // An open side reaches as far as there's something, and a little more
    val first = from ?: minOf(items.minOrNull() ?: nowMs, to ?: nowMs)
    val last = to ?: maxOf(items.maxOrNull() ?: nowMs, from ?: nowMs)
    val length = (last - first).coerceAtLeast(DateUtils.HOUR_IN_MILLIS)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = on, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = on, modifier = Modifier.weight(0.4f))
        Canvas(Modifier.weight(0.6f).height(20.dp)) {
            // The range takes the middle of the line; now, when it's outside, sits at its end
            val side = size.width * SIDE
            fun x(t: Long): Float {
                val at = when {
                    t < first -> side / 2
                    t > last -> size.width - side / 2
                    else -> side + (size.width - 2 * side) * ((t - first).toFloat() / length)
                }
                return if (rtl) size.width - at else at
            }
            val y = size.height / 2
            drawLine(on.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            // An open side runs off the line, fading
            val open = if (rtl) size.width else 0f
            val a = if (from == null) open else x(first)
            val b = if (to == null) size.width - open else x(last)
            val left = minOf(a, b)
            val right = maxOf(a, b)
            val fadeLeft = if (rtl) to == null else from == null
            val fadeRight = if (rtl) from == null else to == null
            val fill = bar.copy(alpha = 0.3f)
            drawRoundRect(
                Brush.horizontalGradient(
                    0f to if (fadeLeft) Color.Transparent else fill, 0.25f to fill, 0.75f to fill, 1f to if (fadeRight) Color.Transparent else fill,
                    startX = left, endX = right,
                ),
                topLeft = Offset(left, y - 5.dp.toPx()), size = Size(right - left, 10.dp.toPx()), cornerRadius = CornerRadius(5.dp.toPx()),
            )
            val some = read.size < items.size
            if (some) for (t in items) drawCircle(bar.copy(alpha = 0.3f), 2.dp.toPx(), Offset(x(t), y))
            for (t in read) drawCircle(bar, 3.dp.toPx(), Offset(x(t), y))
            val n = x(nowMs)
            drawLine(on, Offset(n, 1.dp.toPx()), Offset(n, size.height - 1.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** The dates of [r] in the user's language, its last day included: "Mon, 14 Dec – Sun, 20 Dec". */
@Composable
private fun rangeText(context: Context, r: TimeRange, now: LocalDateTime): String {
    val zone = ZoneId.systemDefault()
    fun ms(t: LocalDateTime) = t.atZone(zone).toInstant().toEpochMilli()
    fun whole(t: LocalDateTime) = t.toLocalTime() == LocalTime.MIDNIGHT
    fun flags(vararg t: LocalDateTime) = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL or
        (if (t.all(::whole)) 0 else DateUtils.FORMAT_SHOW_TIME) or
        (if (t.all { it.year == now.year }) DateUtils.FORMAT_NO_YEAR else DateUtils.FORMAT_SHOW_YEAR)
    fun moment(t: LocalDateTime) = DateUtils.formatDateTime(context, ms(t), flags(t))
    /** An end not included: the day before, when it's the start of a day. */
    fun end(t: LocalDateTime) = if (whole(t)) t.minusDays(1) else t
    val from = r.from
    val to = r.to
    return when {
        from == null && to == now -> stringResource(R.string.ask_time_until_now)
        from == null -> stringResource(R.string.ask_time_until, moment(end(to ?: now)))
        to == null && from == now -> stringResource(R.string.ask_time_from_now)
        to == null -> stringResource(R.string.ask_time_from, moment(from))
        from == now -> stringResource(R.string.ask_time_now_to, moment(end(to)))
        to == now -> stringResource(R.string.ask_time_to_now, moment(from))
        whole(from) && whole(to) && from.plusDays(1) == to -> moment(from)
        whole(from) && whole(to) -> moment(from) + " – " + moment(end(to))
        else -> DateUtils.formatDateRange(context, ms(from), ms(to), flags(from, to))
    }
}

/** How much of the line is left free on each side of the range. */
private const val SIDE = 0.12f
