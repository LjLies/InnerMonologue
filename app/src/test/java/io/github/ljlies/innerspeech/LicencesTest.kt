// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import io.github.ljlies.innerspeech.ui.Licences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The licence texts the APK has to carry are in it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LicencesTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun theApkCarriesTheLicenceTexts() {
        val files = Licences.files(context)
        assertEquals(listOf(Licences.APP, Licences.LIBRARIES), files.take(2))
        assertTrue(Licences.lines(context, Licences.APP).any { "GNU GENERAL PUBLIC LICENSE" in it })
        assertTrue(Licences.lines(context, Licences.LIBRARIES).any { "Apache License" in it })
        // LiteRT-LM's and LiteRT's notices, each naming what they contain
        val notices = files.drop(2)
        assertTrue(notices.any { it.startsWith("litertlm-android-") })
        assertTrue(notices.any { it.startsWith("litert-") })
        for (f in notices) assertTrue(f, Licences.lines(context, f).any { it.startsWith("Abseil") })
    }
}
