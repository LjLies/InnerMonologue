// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** User settings, in SharedPreferences. */
class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** The speech engine ([io.github.ljlies.innermonologue.transcribe.EngineInfo.id]), or null if none was chosen. */
    var engine: String?
        get() = prefs.getString("engine", null)
        set(v) = prefs.edit { putString("engine", v) }

    /** The language the notes are spoken in (BCP 47), or "" to let the engine decide. */
    var noteLanguage: String
        get() = prefs.getString("note_language", "") ?: ""
        set(v) = prefs.edit { putString("note_language", v) }

    /** Opening the app (from the launcher) starts a note at once. */
    var recordOnOpen: Boolean
        get() = prefs.getBoolean("record_on_open", true)
        set(v) = prefs.edit { putBoolean("record_on_open", v) }

    /** New notes are tidied by the language model, when it's installed. */
    var tidy: Boolean
        get() = prefs.getBoolean("tidy", true)
        set(v) = prefs.edit { putBoolean("tidy", v) }

    /** Run the language model on the GPU (falls back to the CPU if that fails). */
    var gpu: Boolean
        get() = prefs.getBoolean("gpu", false)
        set(v) = prefs.edit { putBoolean("gpu", v) }

    companion object {
        /** Note languages offered; "" is "let the engine decide". */
        val NOTE_LANGUAGES = listOf("", "en-US", "it-IT", "es-ES", "fr-FR", "de-DE", "pt-PT")
    }
}
