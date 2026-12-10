// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.record.RecordingState
import kotlinx.coroutines.delay

/** While recording: the time, the voice's level, what the engine heard so far, Done and Discard. */
@Composable
fun RecordScreen(state: RecordingState, onDone: () -> Unit, onDiscard: () -> Unit) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(state.phase) {
        while (state.phase == RecordingState.Phase.RECORDING) {
            now = SystemClock.elapsedRealtime()
            delay(200)
        }
    }
    val recording = state.phase == RecordingState.Phase.RECORDING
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
                    onClick = onDone, enabled = recording, modifier = Modifier.weight(1.4f).height(64.dp),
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

/** One line, shrinking with large font sizes rather than wrapping ("Discar/d"). */
@Composable
private fun ButtonLabel(text: String) {
    val style = MaterialTheme.typography.titleMedium
    Text(
        text, style = style, maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize),
    )
}
