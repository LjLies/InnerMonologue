// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.transcribe

import android.content.Context
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import java.io.File
import java.text.Normalizer
import java.util.Locale

/**
 * Checks that a speech engine transcribes the audio it's given: the phone's text-to-speech says
 * a known sentence into a file, the engine transcribes the file, and the words are compared.
 * Meanwhile, the phone's active recordings are watched: an Android speech service that ignores
 * the audio it's given opens the microphone instead (docs/research.md §1).
 */
object EngineTest {
    sealed interface Outcome {
        data class Passed(val heard: String) : Outcome

        /** It opened the microphone: it would transcribe the room, not the recording. */
        data class UsedMicrophone(val heard: String) : Outcome

        /** It answered, but not with the sentence. */
        data class Mismatch(val expected: String, val heard: String) : Outcome
        data class Failed(val message: String) : Outcome

        /** No text-to-speech engine to make the test sentence with. */
        data object NoSpeechSynthesis : Outcome
    }

    fun sentence(language: String): String = when (language.take(2)) {
        "it" -> "Domani mattina devo comprare il pane e chiamare la nonna alle dieci."
        "es" -> "Mañana por la mañana tengo que comprar pan y llamar a la abuela a las diez."
        "fr" -> "Demain matin je dois acheter du pain et appeler grand-mère à dix heures."
        "de" -> "Morgen früh muss ich Brot kaufen und um zehn Uhr die Oma anrufen."
        "pt" -> "Amanhã de manhã tenho de comprar pão e ligar para a avó às dez."
        else -> "Tomorrow morning I need to buy bread and call grandma at ten."
    }

    suspend fun run(context: Context, engine: EngineInfo, language: String): Outcome {
        val lang = language.ifBlank { Locale.getDefault().toLanguageTag() }
        val text = sentence(lang)
        val file = File(context.cacheDir, "engine-test.wav")
        try {
            if (!synthesize(context, text, Locale.forLanguageTag(lang), file)) return Outcome.NoSpeechSynthesis
            val audio = context.getSystemService(AudioManager::class.java)
            val baseline = audio.activeRecordingConfigurations.size
            var most = baseline
            val watcher = object : AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
                    most = maxOf(most, configs.size)
                }
            }
            val main = Handler(Looper.getMainLooper())
            audio.registerAudioRecordingCallback(watcher, main)
            val heard = try {
                withTimeout(TEST_TIMEOUT_MS) {
                    Engines.open(context, engine).transcribeFile(file, language.ifBlank { null }).text
                }
            } catch (e: TimeoutCancellationException) {
                return Outcome.Failed("No answer within ${TEST_TIMEOUT_MS / 1000} s")
            } catch (e: Exception) {
                return Outcome.Failed(e.message ?: e.toString())
            } finally {
                most = maxOf(most, audio.activeRecordingConfigurations.size)
                audio.unregisterAudioRecordingCallback(watcher)
            }
            if (most > baseline) return Outcome.UsedMicrophone(heard)
            return if (matches(text, heard)) Outcome.Passed(heard) else Outcome.Mismatch(text, heard)
        } finally {
            file.delete()
        }
    }

    /** Whether most of the words of [expected] are in [heard] (spelling of numbers aside). */
    fun matches(expected: String, heard: String): Boolean {
        val want = words(expected)
        val got = words(heard).toSet()
        if (want.isEmpty()) return false
        return want.count { it in got }.toDouble() / want.size >= 0.6
    }

    private fun words(s: String): List<String> =
        Regex("[\\p{L}\\p{N}]+").findAll(
            Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), ""),
        ).map { it.value }.toList()

    /** Speaks [text] into [file] with the phone's text-to-speech; false if there's none (or it failed). */
    private suspend fun synthesize(context: Context, text: String, locale: Locale, file: File): Boolean {
        val ready = CompletableDeferred<Boolean>()
        val tts = TextToSpeech(context.applicationContext) { status -> ready.complete(status == TextToSpeech.SUCCESS) }
        try {
            if (!withTimeout(SYNTH_TIMEOUT_MS) { ready.await() }) return false
            if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) tts.language = locale
            val done = CompletableDeferred<Boolean>()
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    done.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    done.complete(false)
                }
            })
            if (tts.synthesizeToFile(text, Bundle(), file, "engine-test") != TextToSpeech.SUCCESS) return false
            return withTimeout(SYNTH_TIMEOUT_MS) { done.await() } && file.length() > 1000
        } catch (e: TimeoutCancellationException) {
            return false
        } finally {
            tts.shutdown()
        }
    }

    private const val SYNTH_TIMEOUT_MS = 20_000L
    private const val TEST_TIMEOUT_MS = 90_000L
}
