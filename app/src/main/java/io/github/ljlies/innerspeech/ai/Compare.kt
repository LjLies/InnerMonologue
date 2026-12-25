// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

import android.content.Context
import io.github.ljlies.innerspeech.Settings
import org.json.JSONArray
import org.json.JSONObject

/**
 * The debug mode that runs each request to the writing model on both processors (docs/plan.md,
 * Later; docs/design.md "Comparing the processors"). The app keeps using the answers of the
 * processor it runs on; once the model is idle, [LoadedModel] unloads it, loads it on the other
 * processor, sends it the same requests and records a [Timings.Kind.COMPARE] entry for each,
 * saying whether the answers were the same; then the same on the CPU with [YNNPACK]. Never two
 * copies at once: the phones haven't the memory for them.
 *
 * Nothing here is tied to one runtime: it compares the text a [NoteModel] gave for a request.
 */
object Compare {
    /** A request and the answer it got, kept to be sent again on the other processor. */
    data class Asked(
        val system: String,
        val prompt: String,
        val kind: Timings.Kind,
        val logged: String,
        val answer: String,
        val onGpu: Boolean,
        val about: Timings.About? = null,
    )

    /** Requests kept at most until the comparison runs; older ones are dropped. */
    const val MAX_PENDING = 50

    fun enabled(context: Context) = Settings(context).compareProcessors

    /**
     * The waiting requests are kept in a file too: the app can be stopped before the model is
     * unloaded (LjL's log of 21 December lost a batch so), and they'd be lost from memory.
     */
    fun toJson(list: List<Asked>): String = JSONArray().apply {
        for (a in list) put(
            JSONObject().put("system", a.system).put("prompt", a.prompt).put("kind", a.kind.name)
                .put("logged", a.logged).put("answer", a.answer).put("gpu", a.onGpu).apply {
                    a.about?.let { b ->
                        put("notes", JSONArray(b.notes))
                        b.question?.let { put("question", it) }
                    }
                },
        )
    }.toString()

    fun fromJson(text: String): List<Asked> {
        val a = JSONArray(text)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Asked(
                o.getString("system"), o.getString("prompt"),
                runCatching { Timings.Kind.valueOf(o.getString("kind")) }.getOrDefault(Timings.Kind.OTHER),
                o.getString("logged"), o.getString("answer"), o.getBoolean("gpu"),
                Timings.aboutFrom(o),
            )
        }
    }

    /** The CPU with LiteRT-LM's newer engine ([NoteModel.cpuEngine]), as the entries call it. */
    const val YNNPACK = "CPU with YNNPACK"

    fun processor(gpu: Boolean) = if (gpu) "GPU" else "CPU"

    /** Where [a] and [b] first differ, or null if they're the same. */
    fun firstDifference(a: String, b: String): Int? {
        val n = a.commonPrefixWith(b).length
        return if (n == a.length && n == b.length) null else n
    }

    /**
     * The Timings entry's text for one request: same or different, and if different both answers
     * and where they part.
     */
    fun report(asked: Asked, otherAnswer: String, second: String = processor(!asked.onGpu)): Pair<Boolean, String> {
        val at = firstDifference(asked.answer, otherAnswer)
        val first = processor(asked.onGpu)
        // Each entry stands on its own: the original request's entry may be far back in the log
        if (at == null) return true to "${asked.kind.name}: same answer on $first and $second\n--- both:\n${asked.answer}"
        val text = buildString {
            append(asked.kind.name).append(": DIFFERENT answers, from character ").append(at)
            append(" (").append(first).append(" «").append(around(asked.answer, at))
            append("», ").append(second).append(" «").append(around(otherAnswer, at)).append("»)")
            append("\n--- ").append(first).append(":\n").append(asked.answer)
            append("\n--- ").append(second).append(":\n").append(otherAnswer)
        }
        return false to text
    }

    /** A few characters from where two answers part, to see the difference at a glance. */
    private fun around(s: String, at: Int): String {
        val from = (at - CONTEXT).coerceAtLeast(0)
        val to = (at + CONTEXT).coerceAtMost(s.length)
        return (if (from > 0) "…" else "") + s.substring(from, to).replace('\n', '⏎') + (if (to < s.length) "…" else "")
    }

    private const val CONTEXT = 20
}
