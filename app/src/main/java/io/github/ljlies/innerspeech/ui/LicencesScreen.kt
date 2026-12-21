// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.ljlies.innerspeech.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The licence texts in the APK's assets, put there by the build (LicenceTexts, app/build.gradle.kts). */
object Licences {
    const val DIR = "licences"
    const val APP = "GPL-3.0-or-later.txt"
    const val LIBRARIES = "Apache-2.0.txt"

    /** The files: the app's own licence first, then the libraries', then each native library's notices. */
    fun files(context: Context): List<String> =
        context.assets.list(DIR).orEmpty().sortedWith(compareBy({ it != APP }, { it != LIBRARIES }, { it }))

    fun lines(context: Context, file: String): List<String> =
        context.assets.open("$DIR/$file").bufferedReader().use { it.readLines() }
}

@Composable
fun LicencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val file = open
    if (file != null) {
        BackHandler { open = null }
        // The notices run to 36,000 lines: read off the main thread, and only those on screen drawn
        val lines by produceState(emptyList<String>(), file) {
            value = withContext(Dispatchers.IO) { Licences.lines(context, file) }
        }
        Scaffold(topBar = { BackTopBar(file.removeSuffix(".txt"), { open = null }) }) { padding ->
            LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                items(lines) { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    } else {
        val files = remember { Licences.files(context) }
        Scaffold(topBar = { BackTopBar(stringResource(R.string.licences_title), onBack) }) { padding ->
            LazyColumn(Modifier.padding(padding).fillMaxSize()) {
                items(files) { f ->
                    val what = when (f) {
                        Licences.APP -> R.string.licences_app
                        Licences.LIBRARIES -> R.string.licences_libraries
                        else -> R.string.licences_notices
                    }
                    Row2(f.removeSuffix(".txt"), stringResource(what)) { open = f }
                }
            }
        }
    }
}
