// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.ljlies.innerspeech.ai.Timings.Entry
import io.github.ljlies.innerspeech.ai.Timings.Kind
import io.github.ljlies.innerspeech.ai.TimingsShare.Choice
import io.github.ljlies.innerspeech.ui.InnerSpeechTheme
import io.github.ljlies.innerspeech.ui.TimingsContent
import io.github.ljlies.innerspeech.ui.TimingsShareContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Timings and Share timings screens, as LjL-Droid's docs/app-guidelines.md, "Sharing logs", has them. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class TimingsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val load = Entry(1, Kind.LOAD, 4000, answer = "cache made")

    @Test
    fun emptyLogHasNothingToShareOrClear() {
        compose.setContent { InnerSpeechTheme { TimingsContent(emptyList(), {}, {}) } }
        compose.onNodeWithContentDescription("Share").assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithText("Clear").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Nothing yet").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun clearAsksFirst() {
        var log by mutableStateOf(listOf(load))
        compose.setContent { InnerSpeechTheme { TimingsContent(log, {}, onClear = { log = emptyList() }) } }
        compose.onNodeWithContentDescription("Share").assertIsEnabled()
        compose.onNodeWithText("Clear").performScrollTo().performClick()
        compose.onNodeWithText("Clear the timings?").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf(load), log)
    }

    @Test
    fun theWordsAreExplainedTheSameOnOrOff() {
        var choice by mutableStateOf(Choice())
        compose.setContent { InnerSpeechTheme { TimingsShareContent(listOf(load), emptyList(), choice, {}, { choice = it }, {}) } }
        val explained = "Adds what each request sent the assistant"
        compose.onNodeWithText(explained, substring = true).assertExists()
        compose.onNodeWithText("Include the words").performClick()
        compose.waitForIdle()
        assertTrue(choice.words)
        compose.onNodeWithText(explained, substring = true).assertExists()
    }
}
