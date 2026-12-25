// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

/**
 * Where the writing model runs, in the order the speed test ([Bench]) tries them. The CPU has two
 * engines: XNNPACK, and LiteRT-LM's newer, experimental YNNPACK, faster on the phones tried and
 * slower on a computer (docs/research.md §2).
 */
enum class Processor(
    /** What the Timings call it. */
    val label: String,
) {
    CPU("CPU with XNNPACK"),
    YNNPACK("CPU with YNNPACK"),
    GPU("GPU"),
    ;

    companion object {
        fun of(name: String?): Processor? = entries.firstOrNull { it.name == name }
    }
}
