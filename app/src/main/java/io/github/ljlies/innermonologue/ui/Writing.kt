// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.ljlies.innermonologue.R

/**
 * The text that is about to be tidied, with a shimmer passing over it while the model loads and
 * writes: the same language as the skeletons of the items, without words or extra space.
 */
@Composable
fun WritingText(writing: Boolean, content: @Composable () -> Unit) {
    if (!writing) {
        Box(Modifier.fillMaxWidth()) { content() }
        return
    }
    val description = stringResource(R.string.status_tidying)
    // The band fades the text towards the background: it shows in both themes, where a tint of
    // the primary colour was hardly seen on the dark theme's light text (LjL, 19 December)
    val glow = MaterialTheme.colorScheme.surface
    val progress by rememberInfiniteTransition(label = "shimmer").animateFloat(
        0f, 1f, infiniteRepeatable(tween(SHIMMER_MS, easing = LinearEasing)), label = "sweep",
    )
    Box(
        Modifier.fillMaxWidth()
            .semantics { contentDescription = description }
            // Offscreen, so that the sweep only tints the text, not the background behind it
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val band = size.width * 0.5f
                val x = -band + (size.width + 2 * band) * progress
                drawRect(
                    Brush.linearGradient(
                        listOf(glow.copy(alpha = 0f), glow.copy(alpha = 0.85f), glow.copy(alpha = 0f)),
                        start = Offset(x - band / 2, 0f), end = Offset(x + band / 2, size.height / 3),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
    ) { content() }
}

private const val SHIMMER_MS = 1300
