// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.remind

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.DateUtils
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.ljlies.innermonologue.App
import io.github.ljlies.innermonologue.MainActivity
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.store
import io.github.ljlies.innermonologue.work.ProcessingService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Makes reminders ring: keeps an exact alarm set for each one waiting (they follow the
 * reminders in the store, so changing or deleting one is enough), shows the notification when it
 * rings, and handles its buttons.
 */
object Reminders {
    private const val TAG = "Reminders"
    const val SNOOZE_MS = 15 * 60_000L

    private const val ACTION_RING = "io.github.ljlies.innermonologue.RING"
    private const val ACTION_DONE = "io.github.ljlies.innermonologue.REMINDER_DONE"
    private const val ACTION_SNOOZE = "io.github.ljlies.innermonologue.SNOOZE"
    private const val ACTION_UNDO = "io.github.ljlies.innermonologue.UNDO"
    private const val ACTION_CONFIRM = "io.github.ljlies.innermonologue.CONFIRM"
    private const val EXTRA_ID = "id"
    private const val TAG_RING = "reminder"
    private const val TAG_UNDERSTOOD = "understood"

    /** Keeps the alarms in step with the reminders, for as long as the process lives. */
    fun follow(context: Context, scope: CoroutineScope) {
        val app = context.applicationContext
        scope.launch {
            var scheduled = emptySet<Long>()
            var ringing = emptySet<Long>()
            app.store.activeReminders.collect { list ->
                val waiting = list.filter { it.state == Reminder.State.PENDING }
                for (r in waiting) schedule(app, r)
                val waitingIds = waiting.map { it.id }.toSet()
                for (id in scheduled - waitingIds) cancel(app, id)
                scheduled = waitingIds
                val ringingIds = list.filter { it.state == Reminder.State.RINGING }.map { it.id }.toSet()
                for (id in ringing - ringingIds) NotificationManagerCompat.from(app).cancel(TAG_RING, id.toInt())
                ringing = ringingIds
            }
        }
    }

    private fun alarmIntent(context: Context, id: Long) = PendingIntent.getBroadcast(
        context, id.toInt(),
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_RING).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun schedule(context: Context, r: Reminder) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(context, r.id)
        // USE_EXACT_ALARM (Android 13+) is granted with the app; on 12 the user can take
        // SCHEDULE_EXACT_ALARM away, and then the reminder rings within minutes instead
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.at, pi)
        }
    }

    private fun cancel(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context, id))
    }

    private fun button(context: Context, action: String, id: Long, code: Int): PendingIntent = PendingIntent.getBroadcast(
        context, code,
        Intent(context, ReminderReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Opens note [noteId]. */
    fun openNote(context: Context, noteId: Long): PendingIntent = PendingIntent.getActivity(
        context, noteId.toInt(),
        Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_OPEN_NOTE).putExtra(MainActivity.EXTRA_NOTE, noteId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    internal fun ring(context: Context, id: Long) {
        val store = context.store
        val r = store.reminder(id) ?: return
        if (r.state != Reminder.State.PENDING || store.get(r.noteId)?.pinned != true) return
        store.setReminderState(id, Reminder.State.RINGING)
        val note = store.get(r.noteId)
        val n = NotificationCompat.Builder(context, App.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(r.text)
            .apply { note?.displayTitle?.takeIf { it.isNotBlank() && it != r.text }?.let { setContentText(it) } }
            .setWhen(r.at)
            .setShowWhen(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openNote(context, r.noteId))
            .addAction(0, context.getString(R.string.reminder_done), button(context, ACTION_DONE, id, id.toInt() * 4 + 1))
            .addAction(0, context.getString(R.string.reminder_snooze), button(context, ACTION_SNOOZE, id, id.toInt() * 4 + 2))
            .build()
        notify(context, TAG_RING, id.toInt(), n)
    }

    /**
     * Tells what was understood from a voice note (a reminder set, something crossed off), with
     * Undo: it should never happen silently.
     */
    /**
     * What was understood from voice note [noteId]. Each reminder in [checks] waits to be checked
     * (its time was a guess, or at night: docs/plan.md G3), and gets a button to confirm its time
     * from here, so it isn't missed; tapping the notification opens the note to change it.
     */
    fun understood(context: Context, noteId: Long, title: String, text: String, checks: List<Pair<Long, Long>> = emptyList()) {
        val b = NotificationCompat.Builder(context, App.CHANNEL_UNDERSTOOD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openNote(context, noteId))
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.undo), button(context, ACTION_UNDO, noteId, -noteId.toInt() - 1))
        // Notifications show three buttons at most: Undo and up to two times to confirm
        for ((id, at) in checks.take(2)) {
            val clock = DateUtils.formatDateTime(context, at, DateUtils.FORMAT_SHOW_TIME)
            b.addAction(0, context.getString(R.string.reminder_confirm_at, clock), button(context, ACTION_CONFIRM, id, id.toInt() * 4 + 3))
        }
        notify(context, TAG_UNDERSTOOD, noteId.toInt(), b.build())
    }

    fun clearUnderstood(context: Context, noteId: Long) =
        NotificationManagerCompat.from(context).cancel(TAG_UNDERSTOOD, noteId.toInt())

    private fun notify(context: Context, tag: String, id: Int, n: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(tag, id, n)
        } catch (e: SecurityException) {
            Log.w(TAG, "No permission to notify", e) // the note shows it anyway
        }
    }

    /**
     * Undoes what was understood from voice note [noteId]. A note that was only a command
     * becomes a plain note, and is tidied like one.
     */
    fun undo(context: Context, noteId: Long) {
        val store = context.store
        val note = store.get(noteId) ?: return
        store.clearActions(noteId)
        clearUnderstood(context, noteId)
        if (!note.tidied && note.transcript.isNotBlank()) ProcessingService.redo(context, noteId, transcribe = false)
    }

    internal fun handle(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val store = context.store
        when (intent.action) {
            ACTION_RING -> ring(context, id)
            ACTION_DONE -> store.setReminderState(id, Reminder.State.DONE)
            ACTION_SNOOZE -> store.setReminderTime(id, System.currentTimeMillis() + SNOOZE_MS)
            ACTION_UNDO -> undo(context, id)
            ACTION_CONFIRM -> store.reminder(id)?.let { r ->
                store.setReminderTime(id, r.at)
                // Nothing left to check in that note: the notification has done its job
                if (store.reminders.value.none { it.noteId == r.noteId && it.id != id && it.state == Reminder.State.CHECK }) {
                    clearUnderstood(context, r.noteId)
                }
            }
        }
    }

    /** "Today, 11:00", "Tomorrow, 11:00", "Fri 12 Dec, 11:00". */
    fun format(context: Context, at: Long): String {
        val zone = ZoneId.systemDefault()
        val day = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        val clock = DateUtils.formatDateTime(context, at, DateUtils.FORMAT_SHOW_TIME)
        return when (day) {
            today -> context.getString(R.string.today_at, clock)
            today.plusDays(1) -> context.getString(R.string.tomorrow_at, clock)
            else -> DateUtils.formatDateTime(
                context, at,
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL or
                    DateUtils.FORMAT_SHOW_TIME or (if (day.year == today.year) DateUtils.FORMAT_NO_YEAR else 0),
            )
        }
    }
}

/** The reminders' alarms and buttons (only the app's own intents reach it). */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Reminders.handle(context, intent)
}

/**
 * After a restart, a change of time or time zone, or an update: starting the app's process is
 * enough, as [Reminders.follow] sets every alarm again (reminders whose time passed meanwhile
 * ring at once).
 */
@SuppressLint("UnsafeProtectedBroadcastReceiver") // it does nothing, whatever the action
class RestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
