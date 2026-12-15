// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.ljlies.innermonologue.R
import kotlin.math.PI
import kotlin.math.sin

/** Keep the pen clear of the last line, including when the transcript is playable. */
@Composable
fun WritingText(writing: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(if (writing) Modifier.padding(bottom = 34.dp) else Modifier) { content() }
        if (writing) WritingHand(Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
private fun WritingHand(modifier: Modifier) {
    val ink = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.status_tidying)
    val progress by rememberInfiniteTransition(label = "writing").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "pen",
    )
    val hand = remember {
        PathParser().parsePathString(
            "M32 17 L25 10 Q22 7 19 9 L11 13 Q9 14 10 17 " +
                "M32 26 L27 26 Q21 29 16 26 L12 23 Q10 21 13 19 L18 16 " +
                "M16 20 L19 18 Q22 16 20 14 Q19 13 17 14 L10 18 Q7 20 9 23 L14 27",
        ).toPath()
    }
    val pen = remember {
        PathParser().parsePathString("M3 29 L4 24 L9 19 L12 22 L7 28 Z M15 13 L25 3 Q28 0 29 4 L24 9 L20 8 Z").toPath()
    }
    Canvas(modifier.size(62.dp, 34.dp).semantics { contentDescription = description }) {
        scale(size.width / 62f, pivot = Offset.Zero) {
            // Trace four small cursive strokes, then lift the nib and return to the left.
            val sweep = (progress / 0.8f).coerceAtMost(1f)
            val back = (progress - 0.8f).coerceAtLeast(0f) * 5f
            val x = 26f * sweep
            fun wave(at: Float) = (2 * sin(at * 8 * PI / 26)).toFloat()
            for (i in 0 until x.toInt()) {
                drawLine(ink.copy(alpha = 1f - back), Offset(3f + i, 29 + wave(i.toFloat())),
                    Offset(4f + i, 29 + wave(i + 1f)), 1.6f, StrokeCap.Round)
            }
            translate(x * (1f - back), wave(x) - (3 * sin(back * PI)).toFloat()) {
                drawPath(pen, ink)
                drawPath(hand, ink, style = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
