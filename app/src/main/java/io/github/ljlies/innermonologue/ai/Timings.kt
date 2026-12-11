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
    enum class Kind { LOAD, PRIME, TIDY, TIDY_PART, ACTIONS, WHEN, ASK, KEYWORDS, TRANSCRIBE, INDEX, OTHER }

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

    fun record(kind: Kind, startedAt: Long, firstAt: Long? = null, chars: Int? = null, reused: Boolean? = null, gpu: Boolean? = null) {
        val now = System.currentTimeMillis()
        record(Entry(now, kind, now - startedAt, firstAt?.let { it - startedAt }, chars, reused, gpu))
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
            )
        }
    }

    /** Averages by kind: (count, mean ms, mean first-words ms or null). */
    data class Summary(val kind: Kind, val reused: Boolean?, val count: Int, val meanMs: Long, val meanFirstMs: Long?)

    fun summary(entries: List<Entry>): List<Summary> =
        entries.groupBy { it.kind to it.reused }.map { (key, list) ->
            val firsts = list.mapNotNull { it.firstMs }
            Summary(key.first, key.second, list.size, list.sumOf { it.ms } / list.size, firsts.takeIf { it.isNotEmpty() }?.let { it.sum() / it.size })
        }.sortedWith(compareBy({ it.kind.ordinal }, { it.reused == true }))
}
