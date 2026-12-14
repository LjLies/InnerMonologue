// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.record.RecordingState
import kotlinx.coroutines.delay

/**
 * While recording: the time, the voice's level, what the engine heard so far, Done and Discard.
 * [top] goes above the title (the assistant's "note or question"). With [autoDoneMs], Done
 * presses itself once the words have stopped that long, a ring filling round it meanwhile.
 */
@Composable
fun RecordScreen(
    state: RecordingState,
    onDone: () -> Unit,
    onDiscard: () -> Unit,
    top: (@Composable () -> Unit)? = null,
    autoDoneMs: Long? = null,
) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    // When the voice was last heard, and the engine last wrote something: for Done's glow
    var lastVoice by remember { mutableLongStateOf(0L) }
    var lastWords by remember { mutableLongStateOf(0L) }
    val levelDb by rememberUpdatedState(state.levelDb)
    LaunchedEffect(state.phase) {
        while (state.phase == RecordingState.Phase.RECORDING) {
            now = SystemClock.elapsedRealtime()
            if (levelDb > VOICE_DB) lastVoice = now
            delay(200)
        }
    }
    LaunchedEffect(state.text) { if (state.text.isNotBlank()) lastWords = SystemClock.elapsedRealtime() }
    val recording = state.phase == RecordingState.Phase.RECORDING
    // Done glows once something was said and then nothing more for a while: a hint that the note
    // needs Done, which isn't obvious (an engine that ends by itself on silence doesn't need it).
    // Words count only if the engine writes any; a noisy room can't keep it from glowing forever.
    val heard = if (state.transcribing) lastWords else lastVoice
    val quiet = now - lastVoice > GLOW_QUIET_MS || now - heard > GLOW_NOISY_MS
    val glow = recording && heard > 0 && now - heard > GLOW_QUIET_MS && quiet
    // The first time it glows in a recording, a short buzz too, for a phone not being looked at;
    // only once, so that pausing to think isn't nagged. It follows the system's touch feedback
    // setting, and needs no permission.
    val view = LocalView.current
    var buzzed by remember { mutableStateOf(false) }
    LaunchedEffect(glow) {
        if (glow && !buzzed) {
            buzzed = true
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS,
            )
        }
    }
    // Ending by itself: from the last words (and the last loud sound, unless the room is noisy
    // and no words have come for a while), [autoDoneMs] later
    val currentDone by rememberUpdatedState(onDone)
    val since = if (heard == 0L) 0L else if (now - heard > GLOW_NOISY_MS) heard else maxOf(heard, lastVoice)
    val autoProgress = if (autoDoneMs != null && recording && since > 0) {
        ((now - since - AUTO_START_MS).toFloat() / (autoDoneMs - AUTO_START_MS)).coerceIn(0f, 1f)
    } else 0f
    LaunchedEffect(autoProgress >= 1f) { if (autoProgress >= 1f) currentDone() }
    val ring by animateFloatAsState(autoProgress, tween(200, easing = LinearEasing), label = "auto")
    val elapsed = if (recording) now - state.startedAt else state.durationMs
    var confirmDiscard by remember { mutableStateOf(false) }
    // -60 dBFS (quiet room) to -10 (loud voice) → 1.0 to 1.35
    val level = ((state.levelDb + 60f) / 50f).coerceIn(0f, 1f)
    val scale by animateFloatAsState(if (recording) 1f + 0.35f * level else 1f, tween(90), label = "level")
    val scroll = rememberScrollState()
    LaunchedEffect(state.text) { scroll.animateScrollTo(scroll.maxValue) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            top?.invoke()
            Text(
                stringResource(if (recording) R.string.listening else R.string.finishing),
                style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary,
            )
            Text(formatDuration(elapsed), style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(140.dp).scale(scale)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                )
                Box(
                    Modifier.size(96.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (recording) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(48.dp))
                    } else {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            SoftCard(Modifier.weight(1f)) {
                Column(Modifier.fillMaxWidth().verticalScroll(scroll)) {
                    val hint = when {
                        state.text.isNotBlank() -> null
                        !state.transcribing && recording -> stringResource(R.string.record_audio_only)
                        recording -> stringResource(R.string.record_hint)
                        else -> stringResource(R.string.record_finishing_hint)
                    }
                    Text(
                        hint ?: state.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (hint != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textAlign = if (hint != null) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { if (elapsed > 5000) confirmDiscard = true else onDiscard() },
                    enabled = recording,
                    modifier = Modifier.weight(1f).height(64.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    ButtonLabel(stringResource(R.string.discard))
                }
                Button(
                    onClick = onDone, enabled = recording,
                    modifier = Modifier.weight(1.4f).height(64.dp)
                        .glow(glow && autoDoneMs == null, MaterialTheme.colorScheme.primary)
                        .ring(ring, MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    ButtonLabel(stringResource(R.string.done))
                }
            }
        }
    }
    if (confirmDiscard) ConfirmDialog(
        stringResource(R.string.discard_confirm), yes = stringResource(R.string.discard),
        onYes = { confirmDiscard = false; onDiscard() }, onNo = { confirmDiscard = false },
    )
}

/** Louder than this (dBFS) counts as the voice; a quiet room is about -60, speech -35 to -10. */
private const val VOICE_DB = -40f

/** Silence after the last words before Done glows (3.5 s was too late, LjL 2026-12-13). */
private const val GLOW_QUIET_MS = 2500L

/** No new words for this long glows even if the room isn't quiet. */
private const val GLOW_NOISY_MS = 6000L

/** Quiet this long before the ring starts filling. */
private const val AUTO_START_MS = 300L

/** A line drawn round a pill-shaped button, [fraction] of the way. */
private fun Modifier.ring(fraction: Float, color: androidx.compose.ui.graphics.Color): Modifier =
    if (fraction <= 0f) this else drawBehind {
        val g = 5.dp.toPx()
        val w = size.width + 2 * g
        val h = size.height + 2 * g
        val path = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(-g, -g, w - g, h - g, CornerRadius(h / 2)))
        }
        val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
        val part = androidx.compose.ui.graphics.Path()
        measure.getSegment(0f, measure.length * fraction, part, true)
        drawPath(part, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }

/** Pills drawn on top of each other: denser near the button, so the glow fades out softly. */
private const val GLOW_LAYERS = 10

/**
 * A soft halo around a pill-shaped button that slowly swells and fades, like breathing: seen
 * from the corner of the eye, but calm enough not to hurry anyone. It fades in and out over half a
 * second rather than switching.
 */
@Composable
private fun Modifier.glow(on: Boolean, color: androidx.compose.ui.graphics.Color): Modifier {
    val strength by animateFloatAsState(if (on) 1f else 0f, tween(500), label = "glow")
    // No animation running (and redrawing the screen) while it's off
    if (strength == 0f) return this
    // One breath every 2 s, eased by a cosine (2.8 s, as WakeBridge's, was too subtle)
    val phase by rememberInfiniteTransition(label = "breath").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "breath",
    )
    val breath = (1 - kotlin.math.cos(phase * 2 * Math.PI).toFloat()) / 2
    return drawBehind {
        fun pill(spread: Float, alpha: Float) {
            val g = spread.dp.toPx()
            drawRoundRect(
                color.copy(alpha = alpha * strength), Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g),
                CornerRadius((size.height + 2 * g) / 2),
            )
        }
        // A soft glow, layers fading outwards, that breathes...
        val reach = 8f + 7f * breath
        for (i in GLOW_LAYERS downTo 1) pill(reach * i / GLOW_LAYERS, 0.06f + 0.05f * breath)
        // ...and with each breath a wave drifting outwards
        pill(3f + 16f * phase, 0.18f * (1f - phase))
    }
}

/** One line, shrinking with large font sizes rather than wrapping ("Discar/d"). */
@Composable
private fun ButtonLabel(text: String) {
    val style = MaterialTheme.typography.titleMedium
    Text(
        text, style = style, maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize),
    )
}
