// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.Manifest
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.ljlies.innermonologue.assist.AssistScreen
import io.github.ljlies.innermonologue.record.RecordingService
import io.github.ljlies.innermonologue.record.RecordingState
import io.github.ljlies.innermonologue.ui.InnerMonologueTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AssistScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * A question heard, then silence: the assistant ends it as a request, not a note. (The first
     * version ended it with the "kind" of an earlier composition, so as a note: LjL's ci211.)
     */
    @Test
    fun aQuestionEndsByItselfAsARequest() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val service = Robolectric.buildService(RecordingService::class.java).create().get()
        service.onStartCommand(Intent(app, RecordingService::class.java).setAction("start"), 0, 1)
        // As with a speech engine, which there isn't here
        val field = RecordingService::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val state = field.get(null) as MutableStateFlow<RecordingState>
        state.value = state.value.copy(transcribing = true)
        compose.setContent { InnerMonologueTheme { AssistScreen(false, { then, _ -> then() }, {}, {}, {}) } }
        compose.runOnUiThread { service.onText("A che ora devo andare dal dentista?") }
        compose.waitForIdle()
        compose.onNodeWithText("Question").assertExists()
        while (shadowOf(app).nextStartedService != null) Unit
        compose.mainClock.autoAdvance = false
        repeat(15) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(200))
            compose.mainClock.advanceTimeBy(200)
        }
        assertEquals("request", shadowOf(app).nextStartedService?.action)
        service.onStartCommand(Intent(app, RecordingService::class.java).setAction("discard"), 0, 2)
    }
}
