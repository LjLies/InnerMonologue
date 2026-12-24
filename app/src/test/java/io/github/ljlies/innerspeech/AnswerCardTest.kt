// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTouchInput
import io.github.ljlies.innerspeech.ai.AskedTime
import io.github.ljlies.innerspeech.ai.Asker
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.Stage
import io.github.ljlies.innerspeech.ui.AnswerCard
import io.github.ljlies.innerspeech.ui.InnerSpeechTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

/** The notes under an answer: those of the time asked about while it's awaited, then the ones it came from. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AnswerCardTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val question = "What did I write last week?"
    private val now = LocalDateTime.of(2026, 12, 23, 15, 20)
    private val notes = listOf("Tyres", "Dentist", "Garden").mapIndexed { i, t ->
        Note(i + 1L, now.withDayOfMonth(15 + i).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), title = t, body = "x", stage = Stage.DONE)
    }

    @Test
    fun aNoteOpensOnlyOnceTheChosenOnesAreInPlace() {
        val time = AskedTime.of(question, notes, emptyList(), now)
        var state: Asker.State by mutableStateOf(Asker.State.Answering(question, "", time))
        val opened = mutableListOf<Long>()
        compose.mainClock.autoAdvance = false
        compose.setContent { InnerSpeechTheme { AnswerCard(state, notes, onAsk = {}, onOpen = { opened += it }, showProgress = false) } }
        compose.mainClock.advanceTimeBy(2_000)

        // All of them at once, not to be tapped yet
        for (n in notes) compose.onAllNodesWithText(n.title, substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("Tyres", substring = true).onFirst().performTouchInput { click() }
        compose.mainClock.advanceTimeBy(100)
        assertEquals(emptyList<Long>(), opened)

        state = Asker.State.Answered(question, "The garden.", listOf(3L), time = time)
        compose.mainClock.advanceTimeBy(200)
        compose.onAllNodesWithText("Garden", substring = true).onLast().performTouchInput { click() }
        compose.mainClock.advanceTimeBy(100)
        assertEquals(emptyList<Long>(), opened)

        compose.mainClock.advanceTimeBy(1_000)
        compose.onAllNodesWithText("Tyres", substring = true).assertCountEquals(0)
        compose.onAllNodesWithText("Garden", substring = true).onLast().performTouchInput { click() }
        compose.mainClock.advanceTimeBy(100)
        assertEquals(listOf(3L), opened)
    }

    @Test
    fun nothingFromThatTimeIsSaidOnceAndAtOnce() {
        val question = "Which notes do I have for 3 November?"
        val time = AskedTime.of(question, notes, emptyList(), now)!!
        var state: Asker.State by mutableStateOf(Asker.State.Answering(question, "", time))
        val nothing = compose.activity.getString(R.string.ask_nothing_then)
        compose.mainClock.autoAdvance = false
        compose.setContent { InnerSpeechTheme { AnswerCard(state, notes, onAsk = {}, onOpen = {}, showProgress = false) } }
        for (next in listOf(state, Asker.State.NotFound(question, time.outside()))) {
            state = next
            compose.mainClock.advanceTimeBy(1_000)
            compose.onAllNodesWithText(nothing).assertCountEquals(1)
            compose.onAllNodesWithText("Reminders", substring = true).assertCountEquals(0)
        }
        compose.onAllNodesWithText(compose.activity.getString(R.string.ask_not_found)).assertCountEquals(0)
    }
}
