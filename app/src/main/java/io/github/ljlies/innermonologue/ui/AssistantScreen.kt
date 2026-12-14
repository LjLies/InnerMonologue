// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.assist.Assistant
import io.github.ljlies.innermonologue.voice.Speaker

/**
 * Settings → Phone assistant: turning the assistant on, step by step (docs/design.md, "The
 * assistant"). Each step shows whether it's done; the screen can be left and come back to.
 */
@Composable
fun AssistantScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(Assistant.isOn(context)) }
    // Read again on return from the system's pages
    var resumed by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumed++
        onPauseOrDispose { }
    }
    val mic = remember(resumed) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    var micGranted by remember { mutableStateOf<Boolean?>(null) }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { micGranted = it }
    val chosen = remember(resumed, on) { Assistant.isDefault(context) }

    Scaffold(topBar = { BackTopBar(stringResource(R.string.settings_phone_assistant), onBack) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.assistant_intro), style = MaterialTheme.typography.bodyMedium)
            SwitchRow(stringResource(R.string.assistant_switch), null, on) {
                on = it
                Assistant.setOn(context, it)
                if (!it) Speaker.stop()
            }
            if (on) {
                Step(
                    stringResource(R.string.assistant_step_mic),
                    stringResource(if (mic || micGranted == true) R.string.assistant_step_mic_ok else R.string.assistant_step_mic_no),
                    done = mic || micGranted == true,
                ) {
                    FilledTonalButton(onClick = { askMic.launch(Manifest.permission.RECORD_AUDIO) }) {
                        Text(stringResource(R.string.assistant_step_mic_button))
                    }
                }
                Step(
                    stringResource(R.string.assistant_step_role),
                    stringResource(if (chosen) R.string.assistant_step_role_ok else R.string.assistant_step_role_no),
                    done = chosen,
                ) {
                    FilledTonalButton(onClick = { Assistant.openSystemPage(context) }) {
                        Text(stringResource(R.string.assistant_step_role_button))
                    }
                }
                val sample = stringResource(R.string.assistant_voice_sample)
                Step(stringResource(R.string.assistant_step_voice), stringResource(R.string.assistant_step_voice_desc), done = null, alwaysShow = true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { Speaker.speak(context, sample) }) { Text(stringResource(R.string.assistant_step_voice_try)) }
                        OutlinedButton(onClick = { Assistant.openSpeechSettings(context) }) { Text(stringResource(R.string.assistant_step_voice_settings)) }
                    }
                }
                Text(
                    stringResource(R.string.assistant_lock_note), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(R.string.assistant_off_note), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One step: done or not, what it means, and the button that does it (while not done). */
@Composable
private fun Step(title: String, desc: String, done: Boolean?, alwaysShow: Boolean = false, action: @Composable () -> Unit) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (done != null) Icon(
                if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle, contentDescription = null,
                tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (done != true || alwaysShow) action()
    }
}
