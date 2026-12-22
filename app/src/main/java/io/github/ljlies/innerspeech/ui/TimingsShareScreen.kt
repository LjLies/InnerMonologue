// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import io.github.ljlies.innerspeech.R
import io.github.ljlies.innerspeech.Settings
import io.github.ljlies.innerspeech.ai.Timings
import io.github.ljlies.innerspeech.ai.TimingsShare
import io.github.ljlies.innerspeech.data.Note
import io.github.ljlies.innerspeech.data.NoteStore
import io.github.ljlies.innerspeech.store
import java.text.DateFormat
import java.util.Date

/** Chooses what of the Timings log to share (ai/TimingsShare.kt). */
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
    )
}

@Composable
fun TimingsShareContent(
    entries: List<Timings.Entry>,
    notes: List<Note>,
    choice: TimingsShare.Choice,
    onBack: () -> Unit,
    onChoice: (TimingsShare.Choice) -> Unit,
    onShare: () -> Unit,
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
            Button(onClick = onShare, enabled = count > 0, modifier = Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp)) {
                Text(pluralStringResource(R.plurals.timings_share_steps, entries.size, count, entries.size))
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SwitchRow(
                stringResource(R.string.timings_share_words),
                stringResource(if (choice.words) R.string.timings_share_words_on else R.string.timings_share_words_off),
                choice.words,
            ) { onChoice(choice.copy(words = it)) }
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
    g.key == TimingsShare.OLD -> stringResource(R.string.timings_share_old)
    g.question -> stringResource(R.string.timings_share_question, g.entries.firstNotNullOfOrNull { it.sent }?.lines()?.last()?.removePrefix("Question: ").orEmpty())
    else -> g.notes.firstOrNull()?.displayTitle?.ifBlank { null } ?: stringResource(R.string.timings_share_deleted)
}
