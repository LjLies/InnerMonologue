// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.data.Backup
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.NoteStore
import io.github.ljlies.innermonologue.data.Reminder
import io.github.ljlies.innermonologue.data.Segment
import io.github.ljlies.innermonologue.data.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun exportsAndImportsWithoutDoubling() {
        val from = NoteStore(context, name = null)
        File(from.audioDir, "a.wav").writeBytes(byteArrayOf(1, 2, 3))
        val list = from.add(
            Note(0, 1000, audio = "a.wav", transcript = "buy milk", segments = listOf(Segment(0, 900, "buy milk")),
                title = "Milk", body = "- Milk", category = "Shopping", tags = listOf("food"), stage = Stage.DONE, tidied = true, understood = true),
        )
        val cmd = from.add(Note(0, 2000, transcript = "bought it", stage = Stage.DONE, understood = true))
        val todo = from.addTodo(list, "Buy milk", 1000)
        from.setTodoDone(todo, true, by = cmd)
        from.addReminder(list, "Call mum", 5000, "tomorrow 11:00") // long past
        val bytes = ByteArrayOutputStream().also { assertEquals(2, Backup.export(from, it)) }.toByteArray()
        File(from.audioDir, "a.wav").delete()

        val to = NoteStore(context, name = null)
        val r = Backup.import(to, ByteArrayInputStream(bytes))
        assertEquals(Backup.Result(2, 0), r)
        val milk = to.notes.value.first { it.title == "Milk" }
        assertEquals(listOf(Segment(0, 900, "buy milk")), milk.segments)
        assertEquals(listOf("food"), milk.tags)
        assertTrue(to.audioFile(milk)!!.readBytes().contentEquals(byteArrayOf(1, 2, 3)))
        val t = to.todos.value.single()
        assertEquals(milk.id, t.noteId)
        assertEquals(to.notes.value.first { it.transcript == "bought it" }.id, t.doneBy)
        // A reminder whose time went by shows as due rather than waiting for a past time
        assertEquals(Reminder.State.RINGING, to.reminders.value.single().state)
        // Again: nothing added
        assertEquals(Backup.Result(0, 2), Backup.import(to, ByteArrayInputStream(bytes)))
        assertEquals(1, to.todos.value.size)
    }

    @Test
    fun restoresThePinAndTheFirstPassCounts() {
        val from = NoteStore(context, name = null)
        val id = from.add(Note(0, 1000, stage = Stage.DONE, transcript = "Shopping", pinned = false, expectedTodos = 3))
        from.addTodo(id, "Buy milk, bread, butter")
        val bytes = ByteArrayOutputStream().also { Backup.export(from, it) }.toByteArray()
        val to = NoteStore(context, name = null)
        Backup.import(to, ByteArrayInputStream(bytes))
        assertEquals(3, to.notes.value.single().expectedItems)
        assertEquals(1, to.todos.value.size)
        assertTrue(to.activeTodos.value.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesOtherFiles() {
        val zip = ByteArrayOutputStream().also { out ->
            java.util.zip.ZipOutputStream(out).use { it.putNextEntry(java.util.zip.ZipEntry("x.txt")); it.write(1) }
        }.toByteArray()
        Backup.import(NoteStore(context, name = null), ByteArrayInputStream(zip))
    }
}
