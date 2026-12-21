// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * How long things took on this phone: loading the models, each request to the writing assistant
 * (and whether its instructions were already read), transcribing a recording, indexing a note.
 * The last [KEEP] are kept in a small file, for the Timings screen.
 */
object Timings {
    /**
     * TIME: InTime reading a reminder's time; BENCH: a speed test's result; COMPARE: a request
     * sent again on the other processor, and whether the answer was the same ([Compare]).
     */
    enum class Kind { LOAD, PRIME, TIDY, TIDY_PART, ACTIONS, WHEN, ASK, KEYWORDS, TRANSCRIBE, INDEX, TIME, BENCH, COMPARE, OTHER }

    /**
     * One measurement. [firstMs]: until the first words of the answer (reading the instructions and
     * the note); [reused]: the instructions had been read before (see [NoteModel]).
     */
    data class Entry(
        val at: Long,
        val kind: Kind,
        val ms: Long,
        val firstMs: Long? = null,
        val chars: Int? = null,
        val reused: Boolean? = null,
        val gpu: Boolean? = null,
        /** The model ("Gemma 4 E2B"), and for a request what it was sent (without the instructions) and gave back. */
        val model: String? = null,
        val sent: String? = null,
        val answer: String? = null,
        /** For a COMPARE entry: whether both processors gave the same answer. */
        val same: Boolean? = null,
    )

    const val KEEP = 100
    private const val FILE = "timings.json"

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()
    private var file: File? = null

    /** Reads what was kept; called once when the app starts. */
    fun init(context: Context) {
        val f = File(context.filesDir, FILE)
        file = f
        _entries.value = runCatching { fromJson(f.readText()) }.getOrDefault(emptyList())
    }

    fun record(entry: Entry) {
        synchronized(this) {
            _entries.value = (_entries.value + entry).takeLast(KEEP)
            val text = toJson(_entries.value)
            runCatching { file?.writeText(text) }
        }
    }

    fun record(
        kind: Kind, startedAt: Long, firstAt: Long? = null, chars: Int? = null, reused: Boolean? = null, gpu: Boolean? = null,
        model: String? = null, sent: String? = null, answer: String? = null, same: Boolean? = null,
    ) {
        val now = System.currentTimeMillis()
        record(Entry(now, kind, now - startedAt, firstAt?.let { it - startedAt }, chars, reused, gpu, model, sent, answer, same))
    }

    fun clear() = synchronized(this) {
        _entries.value = emptyList()
        runCatching { file?.delete() }
    }

    fun toJson(entries: List<Entry>): String = JSONArray().apply {
        for (e in entries) put(
            JSONObject().put("at", e.at).put("kind", e.kind.name).put("ms", e.ms).apply {
                e.firstMs?.let { put("first", it) }
                e.chars?.let { put("chars", it) }
                e.reused?.let { put("reused", it) }
                e.gpu?.let { put("gpu", it) }
                e.model?.let { put("model", it) }
                e.sent?.let { put("sent", it) }
                e.answer?.let { put("answer", it) }
                e.same?.let { put("same", it) }
            },
        )
    }.toString()

    fun fromJson(text: String): List<Entry> {
        val a = JSONArray(text)
        return (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Entry(
                at = o.getLong("at"),
                kind = runCatching { Kind.valueOf(o.getString("kind")) }.getOrDefault(Kind.OTHER),
                ms = o.getLong("ms"),
                firstMs = if (o.has("first")) o.getLong("first") else null,
                chars = if (o.has("chars")) o.getInt("chars") else null,
                reused = if (o.has("reused")) o.getBoolean("reused") else null,
                gpu = if (o.has("gpu")) o.getBoolean("gpu") else null,
                model = o.optString("model").ifEmpty { null },
                sent = if (o.has("sent")) o.getString("sent") else null,
                answer = if (o.has("answer")) o.getString("answer") else null,
                same = if (o.has("same")) o.getBoolean("same") else null,
            )
        }
    }

    /** Averages by kind: (count, mean ms, mean first-words ms or null). */
    data class Summary(val kind: Kind, val reused: Boolean?, val model: String?, val count: Int, val meanMs: Long, val meanFirstMs: Long?)

    fun summary(entries: List<Entry>): List<Summary> =
        entries.groupBy { Triple(it.kind, it.reused, it.model) }.map { (key, list) ->
            val firsts = list.mapNotNull { it.firstMs }
            Summary(key.first, key.second, key.third, list.size, list.sumOf { it.ms } / list.size, firsts.takeIf { it.isNotEmpty() }?.let { it.sum() / it.size })
        }.sortedWith(compareBy({ it.kind.ordinal }, { it.model }, { it.reused == true }))

    /** All of it as plain text, to share: each step with what the model was sent and gave back. */
    fun asText(entries: List<Entry>): String = entries.joinToString("\n\n") { e ->
        buildString {
            append(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.ROOT).format(java.util.Date(e.at)))
            append("  ").append(e.kind.name).append("  ").append(e.ms).append(" ms")
            e.firstMs?.let { append(", first words ").append(it).append(" ms") }
            e.model?.let { append("  ").append(it) }
            if (e.gpu == true) append("  GPU")
            e.reused?.let { append(if (it) "  instructions already read" else "  instructions read now") }
            e.same?.let { append(if (it) "  same" else "  DIFFERENT") }
            e.sent?.let { append("\n--- sent:\n").append(it) }
            e.answer?.let { append("\n--- answer:\n").append(it) }
        }
    }
}
