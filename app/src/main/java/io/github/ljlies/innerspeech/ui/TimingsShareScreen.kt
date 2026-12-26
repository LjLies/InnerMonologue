// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.ai.TimingsShare
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.NoteStore
import io.github.ljlies.innerspeech.store
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Chooses what of the Timings log to share (ai/TimingsShare.kt). The layout and the wording are the
 * same in all of LjL's apps: LjL-Droid's docs/app-guidelines.md, "Sharing logs".
 */
@Composable
fun TimingsShareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by Timings.entries.collectAsState()
    val notes by context.store.notes.collectAsState()
    val settings = remember { Settings(context) }
    var choice by remember { mutableStateOf(settings.timingsShare) }
    TimingsShareContent(
        entries, notes, choice, onBack,
        onChoice = {
            choice = it.forLog(entries)
            settings.timingsShare = choice
        },
        onShare = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, TimingsShare.text(entries, notes, choice))
            context.startActivity(Intent.createChooser(send, null))
        },
        onShareFile = { shareFile(context, TimingsShare.text(entries, notes, choice)) },
    )
}

/**
 * Shares [text] as a .txt file: as plain text a long log crashes some apps (KDE Connect). The file
 * stays in the cache for a day, since the app that gets it may take a while to read it.
 */
internal fun shareFile(context: Context, text: String) {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val now = Date()
    dir.listFiles()?.filter { it.lastModified() < now.time - 24 * 3_600_000L }?.forEach { it.delete() }
    val file = File(dir, "inner-speech-timings-" + SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.ROOT).format(now) + ".txt")
    file.writeText(text)
    val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri(null, uri) // what carries the permission through the chooser
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
fun TimingsShareContent(
    entries: List<Timings.Entry>,
    notes: List<Note>,
    choice: TimingsShare.Choice,
    onBack: () -> Unit,
    onChoice: (TimingsShare.Choice) -> Unit,
    onShare: () -> Unit,
    onShareFile: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val time = remember(locale) { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale) }
    val categories = remember(notes, choice.leftOut) {
        val used = NoteStore.categoriesOf(notes)
        // One left out stays, to be put back, also once it has no notes
        used + choice.leftOut.filter { c -> used.none { it.equals(c, ignoreCase = true) } }
    }
    val groups = remember(entries, notes, choice) { TimingsShare.groups(entries, notes, choice) }
    val count = remember(entries, notes, choice) { TimingsShare.chosen(entries, notes, choice).size }
    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.timings_share_title), onBack) },
        bottomBar = {
            Column(Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(pluralStringResource(R.plurals.timings_share_steps, count, count), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onShareFile, enabled = count > 0, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.timings_share_file)) }
                    FilledTonalButton(onClick = onShare, enabled = count > 0, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.timings_share_text)) }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.timings_share_desc), modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SwitchRow(
                stringResource(R.string.timings_share_words),
                stringResource(R.string.timings_share_words_desc),
                choice.words,
            ) { onChoice(choice.copy(words = it)) }
            if (entries.size > 1) {
                val last = choice.last.coerceAtMost(entries.size)
                Text(
                    if (last == entries.size) stringResource(R.string.timings_share_all, last) else stringResource(R.string.timings_share_last, last, entries.size),
                    modifier = Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge,
                )
                Slider(
                    value = last.toFloat(),
                    // At the end it means all, also once there are more
                    onValueChange = { v -> v.roundToInt().let { onChoice(choice.copy(last = if (it >= entries.size) Timings.KEEP else it)) } },
                    valueRange = 1f..entries.size.toFloat(),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (categories.isNotEmpty()) {
                SectionTitle(stringResource(R.string.timings_share_categories))
                Text(
                    stringResource(R.string.timings_share_categories_desc), modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in categories) {
                        val included = !choice.isLeftOut(c)
                        FilterChip(selected = included, onClick = { onChoice(choice.withCategory(c, !included)) }, label = { Text(c) })
                    }
                }
            }
            val listed = groups.filter { it.hasWords }
            if (listed.isNotEmpty()) SectionTitle(stringResource(R.string.timings_share_notes))
            for (g in listed) ListItem(
                onClick = { onChoice(choice.copy(picked = choice.picked + (g.key to !g.included))) },
                leadingContent = { Checkbox(checked = g.included, onCheckedChange = null) },
                supportingContent = {
                    val category = if (g.question) "" else g.notes.firstOrNull()?.category.orEmpty()
                    Text(listOf(time.format(Date(g.entries.maxOf { it.at })), category).filter { it.isNotBlank() }.joinToString(" · "))
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) { Text(name(g), maxLines = 2, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** What the list calls [g]: the note's title, or the question's words. */
@Composable
private fun name(g: TimingsShare.Group): String = when {
    g.question -> stringResource(R.string.timings_share_question, g.entries.firstNotNullOfOrNull { it.sent }?.lines()?.last()?.removePrefix("Question: ").orEmpty())
    else -> g.notes.firstOrNull()?.displayTitle?.ifBlank { null } ?: stringResource(R.string.timings_share_deleted)
}
