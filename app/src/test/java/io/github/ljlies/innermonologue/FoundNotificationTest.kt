// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import io.github.ljlies.innermonologue.ai.ActionPrompt.Action
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.data.When
import io.github.ljlies.innermonologue.work.Understand
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/** The notification telling what a note's to-dos and reminders are (Reminders.found). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class FoundNotificationTest {
    private val context = RuntimeEnvironment.getApplication()
    private val store = NoteStore(context, name = null)
    private val said = LocalDateTime.of(2026, 12, 21, 18, 33).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun grant() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun offScreen() {
        MainActivity.shown = false
    }

    /** A note as tidying leaves it: [reminders] and [todos] counted (0 and 0 leave it unpinned). */
    private fun note(text: String, reminders: Int, todos: Int) =
        store.get(store.add(Note(0, said, transcript = text, stage = Stage.DONE).counted(reminders, todos)))!!

    private fun posted(): List<Notification> = shadowOf(manager).allNotifications

    private val Notification.title get() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()
    private val Notification.text get() = extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString()
    private val Notification.buttons get() = actions.orEmpty().map { it.title.toString() }

    private fun remind(what: String) = Action.Remind("december 25 16:00", what)
    private fun timesOf(a: Action.Remind) = mapOf(a to When.fields("{\"date\": \"25/12\", \"clock\": \"16\"}"))

    @Test
    fun aSuggestedReminderIsToldOffScreenWithPin() {
        // LjL's screenshot, 21 December: counted nothing, so the reminder ACTIONS found is a suggestion
        val n = note("I want to make the assistant part of the app better on December 25.", 0, 0)
        val a = remind("Make the assistant part of the app better")
        Understand.apply(context, store, n, listOf(a), emptyList(), timesOf(a))

        val shown = posted().single()
        assertEquals(context.getString(R.string.understood_suggested), shown.title)
        assertTrue(shown.text, shown.text.contains("Make the assistant part of the app better"))
        assertEquals(listOf(context.getString(R.string.pin_items)), shown.buttons)
    }

    @Test
    fun aSuggestionIsNotToldWhileTheAppIsOnScreen() {
        MainActivity.shown = true
        val n = note("I want to make the assistant part of the app better on December 25.", 0, 0)
        val a = remind("Make the assistant part of the app better")
        Understand.apply(context, store, n, listOf(a), emptyList(), timesOf(a))

        assertTrue(posted().isEmpty())
    }

    @Test
    fun toDosAreToldOffScreenOnly() {
        MainActivity.shown = true
        val inApp = note("I need stamps", 0, 1)
        Understand.apply(context, store, inApp, listOf(Action.Todo("buy stamps")), emptyList())
        assertTrue(posted().isEmpty())

        MainActivity.shown = false
        val away = note("I need bread and milk", 0, 2)
        Understand.apply(context, store, away, listOf(Action.Todo("buy bread"), Action.Todo("buy milk")), emptyList())
        val shown = posted().single()
        assertEquals(context.getString(R.string.understood_todo), shown.title)
        assertEquals(
            listOf("Buy bread", "Buy milk").map { context.getString(R.string.understood_todo_line, it) }.toSet(),
            shown.text.lines().toSet(),
        )
        assertEquals(listOf(context.getString(R.string.undo)), shown.buttons)
        assertEquals(R.drawable.ic_notification_todo, shown.smallIcon.resId)
    }

    @Test
    fun aPinnedReminderIsToldEvenOnScreenWithItsToDos() {
        MainActivity.shown = true
        val n = note("remind me on December 25 at 16 to call Anna, and I need stamps", 1, 1)
        val a = remind("call Anna")
        Understand.apply(context, store, n, listOf(a, Action.Todo("buy stamps")), emptyList(), timesOf(a))

        val shown = posted().single()
        assertEquals(context.getString(R.string.understood_reminder), shown.title)
        assertEquals(R.drawable.ic_notification_reminder, shown.smallIcon.resId)
        val lines = shown.text.lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0], lines[0].endsWith("Call Anna"))
        assertEquals(context.getString(R.string.understood_todo_line, "Buy stamps"), lines[1])
    }
}
