// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.ljlies.innerspeech.ai.TimingsShare

/** User settings, in SharedPreferences. */
class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** The speech engine ([io.github.ljlies.innerspeech.transcribe.EngineInfo.id]), or null if none was chosen. */
    var engine: String?
        get() = prefs.getString("engine", null)
        set(v) = prefs.edit { putString("engine", v) }

    /** The language the notes are spoken in (BCP 47), or "" to let the engine decide. */
    var noteLanguage: String
        get() = prefs.getString("note_language", "") ?: ""
        set(v) = prefs.edit { putString("note_language", v) }

    /** Opening the app (from the launcher) starts a note at once. */
    var recordOnOpen: Boolean
        get() = prefs.getBoolean("record_on_open", false)
        set(v) = prefs.edit { putBoolean("record_on_open", v) }

    /** New notes are tidied by the language model, when it's installed. */
    var tidy: Boolean
        get() = prefs.getBoolean("tidy", true)
        set(v) = prefs.edit { putBoolean("tidy", v) }

    /** The language model looks for to-dos, reminders and things done in new notes. */
    var actions: Boolean
        get() = prefs.getBoolean("actions", true)
        set(v) = prefs.edit { putBoolean("actions", v) }

    /**
     * Where the language model runs: [PROCESSOR_AUTO] (as the speed test found; YNNPACK until
     * it's run), [PROCESSOR_CPU] (XNNPACK), [PROCESSOR_YNNPACK] or [PROCESSOR_GPU] (both falling
     * back to the CPU with XNNPACK if they won't start).
     */
    var processor: String
        get() = prefs.getString("processor", null)
            ?: if (prefs.getBoolean("gpu", false)) PROCESSOR_GPU else PROCESSOR_AUTO // the old switch
        set(v) = prefs.edit { putString("processor", v) }

    /**
     * Debug mode: each request to the writing model is sent again on the other processor, and the
     * Timings say whether the answers differ ([io.github.ljlies.innerspeech.ai.Compare]).
     */
    var compareProcessors: Boolean
        get() = prefs.getBoolean("compare_processors", false)
        set(v) = prefs.edit { putBoolean("compare_processors", v) }

    /**
     * The writing model gets ready while a note is dictated ([io.github.ljlies.innerspeech.work.Warmup]).
     * Can be turned off to compare how the speech recognition does without it.
     */
    var readAhead: Boolean
        get() = prefs.getBoolean("read_ahead", true)
        set(v) = prefs.edit { putBoolean("read_ahead", v) }

    /** While it gets ready, it runs on all cores at idle priority; if not, it reads on the slow cores only. To compare. */
    var readAheadIdle: Boolean
        get() = prefs.getBoolean("read_ahead_idle", true)
        set(v) = prefs.edit { putBoolean("read_ahead_idle", v) }

    /** What was last chosen to share of the Timings ([io.github.ljlies.innerspeech.ai.TimingsShare]). */
    var timingsShare: TimingsShare.Choice
        get() = prefs.getString("timings_share", null)?.let { runCatching { TimingsShare.Choice.fromJson(it) }.getOrNull() }
            ?: TimingsShare.Choice()
        set(v) = prefs.edit { putString("timings_share", v.toJson()) }

    /** The last speed test's result ([io.github.ljlies.innerspeech.ai.Bench.Result], as JSON). */
    var benchResult: String?
        get() = prefs.getString("bench_result", null)
        set(v) = prefs.edit { putString("bench_result", v) }

    /** How many times in a row the app died while using YNNPACK, and with what ([io.github.ljlies.innerspeech.ai.Bench.died]). */
    var ynnpackDeaths: String?
        get() = prefs.getString("ynnpack_deaths", null)
        set(v) = prefs.edit { putString("ynnpack_deaths", v) }

    /** The writing model picked ([io.github.ljlies.innerspeech.ai.Model] name). */

    var writer: String
        get() = prefs.getString("writer", null) ?: "WRITER"
        set(v) = prefs.edit { putString("writer", v) }

    /** Search by meaning too (with the search model), not only by words. */
    var smartSearch: Boolean
        get() = prefs.getBoolean("smart_search", true)
        set(v) = prefs.edit { putBoolean("smart_search", v) }

    /** The user's own instructions on how to write the note, or null for the default ones. */
    var writingStyle: String?
        get() = prefs.getString("writing_style", null)?.takeIf { it.isNotBlank() }
        set(v) = prefs.edit { putString("writing_style", v?.takeIf { it.isNotBlank() }) }

    /**
     * When night is (docs/plan.md G3), as minutes from midnight: a reminder that would ring then
     * is moved to the day or waits to be checked ([io.github.ljlies.innerspeech.data.Night]).
     */
    var nightStart: Int
        get() = prefs.getInt("night_start", 23 * 60)
        set(v) = prefs.edit { putInt("night_start", v) }

    var nightEnd: Int
        get() = prefs.getInt("night_end", 7 * 60)
        set(v) = prefs.edit { putInt("night_end", v) }

    val night: io.github.ljlies.innerspeech.data.Night.Window
        get() = io.github.ljlies.innerspeech.data.Night.Window(
            java.time.LocalTime.of(nightStart / 60, nightStart % 60), java.time.LocalTime.of(nightEnd / 60, nightEnd % 60),
        )

    /** Which answers are read aloud: [SPEAK_ALWAYS], [SPEAK_VOICE] (asked by voice) or [SPEAK_NEVER]. */
    var speakAnswers: String
        get() = prefs.getString("speak_answers", null) ?: SPEAK_VOICE
        set(v) = prefs.edit { putString("speak_answers", v) }

    companion object {
        const val SPEAK_ALWAYS = "always"
        const val SPEAK_VOICE = "voice"
        const val SPEAK_NEVER = "never"
        val SPEAK_CHOICES = listOf(SPEAK_VOICE, SPEAK_ALWAYS, SPEAK_NEVER)

        const val PROCESSOR_AUTO = "auto"
        const val PROCESSOR_CPU = "cpu"
        const val PROCESSOR_YNNPACK = "ynnpack"
        const val PROCESSOR_GPU = "gpu"
    }
}
