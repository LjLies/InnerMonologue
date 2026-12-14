// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import io.github.ljlies.innermonologue.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * Reads answers aloud with Android's text-to-speech: whichever engine and voice the user has
 * (an F-Droid one works), nothing bundled. One text at a time; a new one replaces the one being
 * read. The engine is kept a minute after the last words, then let go.
 */
object Speaker {
    private const val TAG = "Speaker"
    private const val IDLE_MS = 60_000L

    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false

    /** Waiting for the engine to start: the text and its language. */
    private var pending: Pair<String, Locale>? = null
    private var focus: AudioFocusRequest? = null
    private var audio: AudioManager? = null
    private var count = 0

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    private val release = Runnable {
        tts?.shutdown()
        tts = null
        ready = false
    }

    /** Whether an answer should be read aloud, by the "Read answers aloud" setting. */
    fun wanted(context: Context, byVoice: Boolean): Boolean = when (Settings(context).speakAnswers) {
        Settings.SPEAK_ALWAYS -> true
        Settings.SPEAK_VOICE -> byVoice
        else -> false
    }

    /** The language answers are read in: the notes' language if one is set, else the phone's. */
    fun locale(context: Context): Locale =
        Settings(context).noteLanguage.ifBlank { null }?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()

    /** Reads [text] aloud, stopping whatever was being read. */
    fun speak(context: Context, text: String, locale: Locale = locale(context)) {
        val app = context.applicationContext
        main.post {
            main.removeCallbacks(release)
            audio = app.getSystemService(AudioManager::class.java)
            pending = text to locale
            val engine = tts
            if (engine == null) {
                tts = TextToSpeech(app) { status ->
                    main.post {
                        ready = status == TextToSpeech.SUCCESS
                        if (!ready) {
                            Log.w(TAG, "No text-to-speech engine ($status)")
                            pending = null
                            release.run()
                        } else {
                            tts?.setOnUtteranceProgressListener(listener)
                            sayPending()
                        }
                    }
                }
            } else if (ready) {
                sayPending()
            }
        }
    }

    /** Stops reading. */
    fun stop() {
        main.post {
            pending = null
            tts?.stop()
            finished()
        }
    }

    private fun sayPending() {
        val engine = tts ?: return
        val (text, locale) = pending ?: return
        pending = null
        if (engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) engine.language = locale
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        engine.setAudioAttributes(attributes)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .build()
        if (focus == null) audio?.requestAudioFocus(request)?.let { focus = request }
        _speaking.value = true
        val id = "answer-${++count}"
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id) != TextToSpeech.SUCCESS) {
            Log.w(TAG, "speak() failed")
            finished()
        }
    }

    /** Gives the audio back, and lets the engine go after a while. */
    private fun finished() {
        _speaking.value = false
        focus?.let { audio?.abandonAudioFocusRequest(it) }
        focus = null
        main.removeCallbacks(release)
        main.postDelayed(release, IDLE_MS)
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?) {
            main.post { if (utteranceId == "answer-$count" && pending == null) finished() }
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean) {
            main.post { if (utteranceId == "answer-$count" && pending == null) finished() }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            main.post { if (utteranceId == "answer-$count" && pending == null) finished() }
        }
    }
}
