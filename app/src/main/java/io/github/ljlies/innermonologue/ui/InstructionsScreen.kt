// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.Settings
import io.github.ljlies.innermonologue.ai.NotePrompt

/**
 * The instructions the language model follows when it writes a note, editable. Only how the note
 * is written: the answer's format, its language and the categories stay fixed (NotePrompt).
 */
@Composable
fun InstructionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { Settings(context) }
    var text by rememberSaveable { mutableStateOf(settings.writingStyle ?: NotePrompt.DEFAULT_STYLE) }
    fun save(new: String) {
        text = new
        // The default text, unchanged, is stored as "default": later versions may improve it
        settings.writingStyle = new.takeIf { it.trim() != NotePrompt.DEFAULT_STYLE.trim() }
    }
    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.settings_instructions), onBack) {
                if (text.trim() != NotePrompt.DEFAULT_STYLE.trim()) TextButton(onClick = { save(NotePrompt.DEFAULT_STYLE) }) {
                    Text(stringResource(R.string.instructions_reset))
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.instructions_desc), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = text,
                onValueChange = ::save,
                modifier = Modifier.fillMaxWidth(),
                minLines = 8,
                textStyle = MaterialTheme.typography.bodyMedium,
            )
            Text(
                stringResource(R.string.instructions_fixed), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
