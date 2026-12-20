// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import io.github.ljlies.innermonologue.data.Note
import io.github.ljlies.innermonologue.work.Work

/**
 * The title and text to show for [note]: while it's being transcribed or written, what's there so
 * far ([Work.title], [Work.body]) in place of the note's own, part by part as each appears.
 */
class LiveNote(note: Note, work: Work?) {
    val liveTitle = !work?.title.isNullOrBlank()
    val liveBody = !work?.body.isNullOrBlank()
    /**
     * Still waiting for the tidied text: the shimmer goes on after the title arrives, until the
     * text itself has a few words (LjL, 19 December: it stopped at the title, before anything changed).
     */
    val writing = (work?.step == Work.Step.LOADING_MODEL || work?.step == Work.Step.TIDYING) &&
        (!liveBody || work!!.body.trim().split(Regex("\\s+")).size < WRITTEN_WORDS)
    val title: String = if (liveTitle) work!!.title else note.displayTitle
    val body: String = if (liveBody) work!!.body else note.displayBody

    private companion object {
        const val WRITTEN_WORDS = 3
    }
}

/**
 * Fades the element in each time [live] turns true: when the model's title or text takes the
 * place of what was there. Not when it turns false again, since the finished note then shows
 * the same text.
 */
@Composable
fun Modifier.fadeInWhen(live: Boolean): Modifier {
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(live) {
        if (live) {
            alpha.snapTo(0f)
            alpha.animateTo(1f, tween(FADE_MS))
        }
    }
    return graphicsLayer { this.alpha = alpha.value }
}

private const val FADE_MS = 700
