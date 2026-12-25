// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.LoadedModel
import io.github.ljlies.innerspeech.ai.Timings
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** How long things took on this phone (ai/Timings.kt), for finding what's slow. */
@Composable
fun TimingsScreen(onBack: () -> Unit, onShare: () -> Unit) {
    val entries by Timings.entries.collectAsState()
    val settings = Settings(LocalContext.current)
    var compare by remember { mutableStateOf(settings.compareProcessors) }
    var readAhead by remember { mutableStateOf(settings.readAhead) }
    var idle by remember { mutableStateOf(settings.readAheadIdle) }
    val waiting by LoadedModel.waiting.collectAsState()
    val comparing by LoadedModel.comparing.collectAsState()
    val context = LocalContext.current
    TimingsContent(
        entries, onBack, onClear = { Timings.clear() }, onShare = onShare,
        readAhead = readAhead, onReadAhead = { readAhead = it; settings.readAhead = it },
        idle = idle, onIdle = { idle = it; settings.readAheadIdle = it },
        compare = compare, onCompare = { compare = it; settings.compareProcessors = it; if (!it) LoadedModel.comparingOff(context) },
        waiting = waiting, comparing = comparing, onCompareNow = { LoadedModel.compareNow(context) },
    )
}

@Composable
fun TimingsContent(
    entries: List<Timings.Entry>,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onShare: () -> Unit = {},
    readAhead: Boolean = true,
    onReadAhead: (Boolean) -> Unit = {},
    idle: Boolean = true,
    onIdle: (Boolean) -> Unit = {},
    compare: Boolean = false,
    onCompare: (Boolean) -> Unit = {},
    waiting: Int = 0,
    comparing: Boolean = false,
    onCompareNow: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    var clearing by remember { mutableStateOf(false) }
    if (clearing) AlertDialog(
        onDismissRequest = { clearing = false },
        text = { Text(stringResource(R.string.timings_clear_ask)) },
        confirmButton = { TextButton(onClick = { clearing = false; onClear() }) { Text(stringResource(R.string.timings_clear)) } },
        dismissButton = { TextButton(onClick = { clearing = false }) { Text(stringResource(R.string.cancel)) } },
    )
    Scaffold(topBar = {
        BackTopBar(stringResource(R.string.timings_title), onBack) {
            if (entries.isNotEmpty()) {
                IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share)) }
            }
        }
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.timings_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SwitchRow(stringResource(R.string.timings_ahead_switch), stringResource(R.string.timings_ahead_desc), readAhead, onReadAhead)
            if (readAhead) SwitchRow(stringResource(R.string.timings_idle_switch), stringResource(R.string.timings_idle_desc), idle, onIdle)
            SwitchRow(stringResource(R.string.timings_compare_switch), stringResource(R.string.timings_compare_desc), compare, onCompare)
            if (compare || waiting > 0 || comparing) Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (comparing) stringResource(R.string.timings_comparing)
                    else pluralStringResource(R.plurals.timings_compare_waiting, waiting, waiting),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = onCompareNow, enabled = waiting > 0 && !comparing) {
                    Text(stringResource(R.string.timings_compare_now))
                }
            }
            if (entries.isEmpty()) {
                Text(stringResource(R.string.timings_none), style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            SoftCard {
                Text(stringResource(R.string.timings_average), style = MaterialTheme.typography.titleSmall)
                for (s in Timings.summary(entries)) TimingLine(
                    kindName(s.kind, s.reused) + (s.model?.let { " · $it" } ?: "") + " ×" + s.count,
                    seconds(s.meanMs, locale) + (s.meanFirstMs?.let { " · " + stringResource(R.string.timings_first, seconds(it, locale)) } ?: ""),
                )
            }
            SoftCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.timings_recent), style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { clearing = true }) { Text(stringResource(R.string.timings_clear)) }
                }
                val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale)
                for (e in entries.asReversed()) TimingLine(
                    time.format(Date(e.at)) + "  " + kindName(e.kind, e.reused) + (e.model?.let { " · $it" } ?: "") + (if (e.gpu == true) " · GPU" else "") +
                        when (e.same) {
                            true -> " · " + stringResource(R.string.timings_same)
                            false -> " · " + stringResource(R.string.timings_different)
                            null -> ""
                        },
                    seconds(e.ms, locale) + (e.firstMs?.let { " · " + stringResource(R.string.timings_first, seconds(it, locale)) } ?: ""),
                )
            }
        }
    }
}

@Composable
private fun TimingLine(what: String, howLong: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(what, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(howLong, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun seconds(ms: Long, locale: Locale) = String.format(locale, "%.1f s", ms / 1000.0)

@Composable
private fun kindName(kind: Timings.Kind, reused: Boolean?): String {
    val name = stringResource(
        when (kind) {
            Timings.Kind.LOAD -> R.string.timings_load
            Timings.Kind.PRIME -> R.string.timings_prime
            Timings.Kind.TIDY -> R.string.timings_tidy
            Timings.Kind.TIDY_PART -> R.string.timings_tidy_part
            Timings.Kind.ACTIONS -> R.string.timings_actions
            Timings.Kind.WHEN -> R.string.timings_when
            Timings.Kind.ASK -> R.string.timings_ask
            Timings.Kind.KEYWORDS -> R.string.timings_keywords
            Timings.Kind.DICTATE -> R.string.timings_dictate
            Timings.Kind.TRANSCRIBE -> R.string.timings_transcribe
            Timings.Kind.INDEX -> R.string.timings_index
            Timings.Kind.TIME -> R.string.timings_time
            Timings.Kind.BENCH -> R.string.timings_bench
            Timings.Kind.COMPARE -> R.string.timings_compare
            Timings.Kind.OTHER -> R.string.timings_other
        },
    )
    return when (reused) {
        true -> name + " · " + stringResource(R.string.timings_reused)
        false -> name + " · " + stringResource(R.string.timings_fresh)
        null -> name
    }
}
