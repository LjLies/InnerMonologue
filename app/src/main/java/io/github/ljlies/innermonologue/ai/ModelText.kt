// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

private val JSON_START = Regex("""^(?:\{\s*(?:["'}]|$)|\[\s*(?:["{\[\]0-9-]|true\b|false\b|null\b|$))""")

/** Suppress structured model output, including an object still streaming. */
internal fun looksLikeJson(text: String): Boolean =
    JSON_START.containsMatchIn(text.trimStart().removePrefix("- ").trimStart())
