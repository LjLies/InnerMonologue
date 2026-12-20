// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Icons the Compose icon set lacks or draws in its older style. The pins are Material Symbols'
 * "keep" (Rounded), the Material 3 pin; the paths are Google's, under the Apache License 2.0.
 */
object Glyphs {
    /** A pinned card's pin. */
    val Pinned: ImageVector by lazy { symbol("Pinned", KEEP_FILLED) }

    /** An unpinned (suggested) card's pin. */
    val Unpinned: ImageVector by lazy { symbol("Unpinned", KEEP_OUTLINED) }

    /** The heading over a card's to-dos. */
    val Checklist: ImageVector by lazy {
        ImageVector.Builder("Checklist", 24.dp, 24.dp, 24f, 24f)
            .addPath(addPathNodes(CHECKLIST), fill = SolidColor(Color.Black)).build()
    }

    /** An alarm with a question mark in place of its hands: a time to check. */
    val AlarmCheck: ImageVector by lazy {
        ImageVector.Builder("AlarmCheck", 24.dp, 24.dp, 24f, 24f)
            .addPath(addPathNodes(ALARM_RING), fill = SolidColor(Color.Black))
            .addGroup(pivotX = 12f, pivotY = 12.5f, scaleX = 0.42f, scaleY = 0.42f, translationY = 0.6f)
            .addPath(addPathNodes(QUESTION), fill = SolidColor(Color.Black))
            .clearGroup()
            .build()
    }

    /** A Material Symbols path, drawn in a 960 box whose top is at y = -960. */
    private fun symbol(name: String, path: String) =
        ImageVector.Builder(name, 24.dp, 24.dp, 960f, 960f)
            .addGroup(translationY = 960f)
            .addPath(addPathNodes(path), fill = SolidColor(Color.Black))
            .clearGroup()
            .build()

    private const val KEEP_FILLED = "M640-760v280l68 68q6 6 9 13.5t3 15.5v23q0 17-11.5 28.5T680-320H520v234q0 17-11.5 28.5T480-46q-17 0-28.5-11.5T440-86v-234H280q-17 0-28.5-11.5T240-360v-23q0-8 3-15.5t9-13.5l68-68v-280q-17 0-28.5-11.5T280-800q0-17 11.5-28.5T320-840h320q17 0 28.5 11.5T680-800q0 17-11.5 28.5T640-760Z"
    private const val KEEP_OUTLINED = "M640-760v280l68 68q6 6 9 13.5t3 15.5v23q0 17-11.5 28.5T680-320H520v234q0 17-11.5 28.5T480-46q-17 0-28.5-11.5T440-86v-234H280q-17 0-28.5-11.5T240-360v-23q0-8 3-15.5t9-13.5l68-68v-280q-17 0-28.5-11.5T280-800q0-17 11.5-28.5T320-840h320q17 0 28.5 11.5T680-800q0 17-11.5 28.5T640-760ZM354-400h252l-46-46v-314H400v314l-46 46Zm126 0Z"
    private const val CHECKLIST = "M22 7h-9v2h9V7zm0 8h-9v2h9v-2zM5.54 11L2 7.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 11zm0 8L2 15.46l1.41-1.41 2.12 2.12 4.24-4.24 1.41 1.41L5.54 19z"
    private const val ALARM_RING = "M22 5.72l-4.6-3.86-1.29 1.53 4.6 3.86L22 5.72zM7.88 3.39L6.6 1.86 2 5.71l1.29 1.53 4.59-3.85zM12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9c4.97 0 9-4.03 9-9s-4.03-9-9-9zm0 16c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"
    private const val QUESTION = "M11.07 12.85c.77-1.39 2.25-2.21 3.11-3.44.91-1.29.4-3.7-2.18-3.7-1.69 0-2.52 1.28-2.87 2.34L6.54 6.96C7.25 4.83 9.18 3 11.99 3c2.35 0 3.96 1.07 4.78 2.41.7 1.15 1.11 3.3.03 4.9-1.2 1.77-2.35 2.31-2.97 3.45-.25.46-.35.76-.35 2.24h-2.89c-.01-.78-.13-2.05.48-3.15zM14 20c0 1.1-.9 2-2 2s-2-.9-2-2 .9-2 2-2 2 .9 2 2z"
}
