// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.Manifest
import android.content.Intent
import io.github.ljlies.innermonologue.record.RecordingService
import io.github.ljlies.innermonologue.record.RecordingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** A recording ended as a request to the assistant is put aside, not saved as a note. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AssistRequestTest {
    @Test
    fun aRequestIsNotSavedAsANote() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        val controller = Robolectric.buildService(RecordingService::class.java).create()
        val service = controller.get()
        val before = app.store.notes.value.size
        service.onStartCommand(Intent(app, RecordingService::class.java).setAction("start"), 0, 1)
        assertEquals(RecordingState.Phase.RECORDING, RecordingService.state.value.phase)
        Thread.sleep(800)
        ShadowLooper.idleMainLooper()
        service.onText("Quando devo andare dal dentista?")
        service.onStartCommand(Intent(app, RecordingService::class.java).setAction("request"), 0, 2)
        ShadowLooper.idleMainLooper()
        val state = RecordingService.state.value
        assertEquals(RecordingState.Phase.IDLE, state.phase)
        assertNotNull("no request held", state.request)
        assertEquals("Quando devo andare dal dentista?", state.request!!.text)
        assertEquals(before, app.store.notes.value.size)
        assertTrue(state.finishedNoteId == null)
    }
}
