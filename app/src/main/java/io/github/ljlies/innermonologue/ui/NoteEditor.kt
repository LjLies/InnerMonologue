// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.data.Note

/**
 * The note's title and text, to change by keyboard (M3's full-screen editing: close on the left,
 * Save on the right). The text opens with the cursor at its end, ready to add to it; from a tap
 * on the title, the title has the cursor. Closing with changes asks whether to drop them.
 *
 * [onSave] gets the new title and text; [onClose] is called after it too.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditor(note: Note, focusTitle: Boolean, onSave: (title: String, body: String) -> Unit, onClose: () -> Unit) {
    // The note's own title: a blank one shows the first words in its place, as the note does
    val startTitle = remember(note.id) { note.title }
    val startBody = remember(note.id) { note.displayBody }
    var title by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(startTitle, TextRange(startTitle.length)))
    }
    var body by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(startBody, TextRange(startBody.length)))
    }
    var asking by rememberSaveable { mutableStateOf(false) }
    val changed = title.text.trim() != startTitle.trim() || body.text.trim() != startBody.trim()
    val close = { if (changed) asking = true else onClose() }
    BackHandler(onBack = close)

    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { (if (focusTitle) titleFocus else bodyFocus).requestFocus() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.edit_note)) },
                navigationIcon = {
                    IconButton(onClick = close) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel))
                    }
                },
                actions = {
                    TextButton(onClick = { onSave(title.text.trim(), body.text.trim()); onClose() }, enabled = changed) {
                        Text(stringResource(R.string.save))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
        ) {
            TextField(
                title, { title = it },
                textStyle = MaterialTheme.typography.headlineSmall,
                placeholder = { Text(note.displayTitle.ifBlank { stringResource(R.string.edit_title) }, style = MaterialTheme.typography.headlineSmall) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = plain(),
                modifier = Modifier.fillMaxWidth().focusRequester(titleFocus),
            )
            TextField(
                body, { body = it },
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { Text(stringResource(R.string.edit_body_hint)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = plain(),
                modifier = Modifier.fillMaxWidth().focusRequester(bodyFocus),
            )
            Text(
                stringResource(R.string.edit_format_hint), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp),
            )
        }
    }

    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        text = { Text(stringResource(R.string.edit_discard_confirm)) },
        confirmButton = { TextButton(onClick = { asking = false; onClose() }) { Text(stringResource(R.string.edit_discard)) } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.edit_keep_editing)) } },
    )
}

/** A field without a box or underline: the page itself is what's edited. */
@Composable
private fun plain() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
)
