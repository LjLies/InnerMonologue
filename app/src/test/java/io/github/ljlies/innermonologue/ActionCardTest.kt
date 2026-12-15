// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.data.Stage
import io.github.ljlies.innermonologue.ui.InnerMonologueTheme
import io.github.ljlies.innermonologue.ui.NoteScreen
import io.github.ljlies.innermonologue.ui.expected
import io.github.ljlies.innermonologue.work.Work
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ActionCardTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun onlyUnpinnedCardsSwipeAway() {
        val app = RuntimeEnvironment.getApplication()
        val store = app.store
        val id = store.add(Note(0, 100, transcript = "Shopping", stage = Stage.DONE, understood = true, expectedTodos = 3))
        store.addTodo(id, "Buy milk and bread")
        compose.setContent { InnerMonologueTheme { NoteScreen(id, {}, {}) } }
        val row = compose.onNodeWithText("Buy milk and bread")
        compose.onNodeWithText(app.getString(R.string.expand_items, 3)).assertExists()
        row.performTouchInput { swipeLeft() }
        row.assertExists()
        compose.onNodeWithContentDescription(app.getString(R.string.unpin_items)).performClick()
        compose.onNodeWithContentDescription(app.getString(R.string.pin_items)).assertExists()
        assertEquals(0, store.activeTodos.value.size)
        row.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        row.assertDoesNotExist()
        assertEquals(0, store.todos.value.size)
        assertEquals(0, store.get(id)!!.expectedItems)
    }

    @Test
    fun zeroCountsStillHaveASkeleton() {
        val note = Note(1, 100).counted(0, 0)
        val work = Work(1, Work.Step.UNDERSTANDING)
        assertEquals(0 to 0, expected(note, work))
        assertEquals(1 to 2, expected(note.counted(1, 2), work))
        assertNull(expected(note.copy(understood = true), work))
        assertNull(expected(note.copy(id = 2), work))
    }
}
