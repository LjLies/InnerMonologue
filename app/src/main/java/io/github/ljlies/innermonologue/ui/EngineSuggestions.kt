// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import io.github.ljlies.innermonologue.transcribe.Suggestions

/**
 * The speech apps that work with InnerMonologue, best fit first, each with a button to its
 * F-Droid page; [installed] tells which are on the phone.
 */
@Composable
fun EngineSuggestions(installed: (String) -> Boolean, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    val context = LocalContext.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (app in Suggestions.APPS.filter { Suggestions.usable(it) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(app.name, style = MaterialTheme.typography.titleSmall, color = color)
                    Text(stringResource(app.about), style = MaterialTheme.typography.bodySmall, color = color)
                }
                Spacer(Modifier.width(8.dp))
                if (installed(app.pkg)) {
                    Text(stringResource(R.string.engine_installed), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                } else {
                    FilledTonalButton(onClick = { Suggestions.open(context, app.pkg) }) { Text(stringResource(R.string.engine_get)) }
                }
            }
        }
    }
}
