// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

/**
 * Where each part of the transcript is in the recording, so that tapping a word plays from there
 * and playing shows what's being said. From the engine's timed pieces when they match the
 * transcript; otherwise estimated, by sentence, from the length of the text (people speak at a
 * fairly even pace: it lands within a word or two in a sentence, a sentence or so over a note).
 */
object Timing {
    /** A stretch of the transcript ([start] until [end], in characters) and its time. */
    data class Piece(
        val start: Int,
        val end: Int,
        val startMs: Long,
        val endMs: Long,
        val estimated: Boolean,
        /** Character offset of each timed word, and when it starts. */
        val words: List<Pair<Int, Long>> = emptyList(),
    )

    /** Played this much earlier than an estimated time, not to cut a sentence's first words. */
    const val LEAD_MS = 400L

    fun layout(transcript: String, segments: List<Segment>, durationMs: Long): List<Piece> {
        if (transcript.isBlank()) return emptyList()
        fromSegments(transcript, segments)?.let { return it }
        return estimate(transcript, durationMs)
    }

    /** The engine's pieces, found in the transcript in order; null if they don't all match. */
    private fun fromSegments(transcript: String, segments: List<Segment>): List<Piece>? {
        if (segments.isEmpty()) return null
        val pieces = mutableListOf<Piece>()
        var from = 0
        for (s in segments) {
            val text = s.text.trim()
            if (text.isEmpty()) continue
            val at = transcript.indexOf(text, from, ignoreCase = true).takeIf { it >= 0 } ?: return null
            var wordFrom = at
            val words = s.words.mapNotNull { w ->
                val i = transcript.indexOf(w.text.trim(), wordFrom, ignoreCase = true)
                if (i < 0 || i >= at + text.length) null else (i to w.startMs).also { wordFrom = i + w.text.trim().length }
            }
            pieces += Piece(at, at + text.length, s.startMs, maxOf(s.endMs, s.startMs), s.estimated, words)
            from = at + text.length
        }
        return pieces.takeIf { it.isNotEmpty() }
    }

    /** Sentences, timed by their share of the text. */
    fun estimate(transcript: String, durationMs: Long): List<Piece> {
        val ranges = sentences(transcript)
        val chars = ranges.sumOf { it.last - it.first + 1 }.coerceAtLeast(1)
        var done = 0
        return ranges.map { r ->
            val startMs = durationMs * done / chars
            done += r.last - r.first + 1
            Piece(r.first, r.last + 1, startMs, durationMs * done / chars, estimated = true)
        }
    }

    /**
     * The sentences of [text], as character ranges without the spaces between them. Without
     * punctuation (some engines give none), pieces of about [CHUNK_WORDS] words.
     */
    fun sentences(text: String): List<IntRange> {
        val out = mutableListOf<IntRange>()
        val ends = Regex("[.!?…]+[\"'”»)]*(?=\\s|$)").findAll(text).map { it.range.last }.toList()
        var start = 0
        fun add(from: Int, to: Int) { // to inclusive
            var a = from
            var b = to
            while (a <= b && text[a].isWhitespace()) a++
            while (b >= a && text[b].isWhitespace()) b--
            if (a <= b) out += a..b
        }
        if (ends.isEmpty()) {
            val words = Regex("\\S+").findAll(text).toList()
            words.chunked(CHUNK_WORDS).forEach { add(it.first().range.first, it.last().range.last) }
            return out
        }
        for (e in ends) {
            add(start, e)
            start = e + 1
        }
        add(start, text.length - 1)
        return out
    }

    /** When the character at [offset] is said (for a tap on it). */
    fun timeAt(pieces: List<Piece>, offset: Int): Long? {
        val p = pieces.lastOrNull { it.start <= offset } ?: pieces.firstOrNull() ?: return null
        p.words.lastOrNull { it.first <= offset }?.let { return it.second }
        val len = (p.end - p.start).coerceAtLeast(1)
        val share = ((offset - p.start).coerceIn(0, len)).toDouble() / len
        val t = p.startMs + ((p.endMs - p.startMs) * share).toLong()
        // Back to the start of the word, roughly, and a little before for an estimate
        return (if (p.estimated) t - LEAD_MS else t).coerceAtLeast(0)
    }

    /** What's said at [ms]: the piece's range and the word's range, in characters. */
    fun at(text: String, pieces: List<Piece>, ms: Long): Pair<IntRange, IntRange>? {
        val p = pieces.lastOrNull { it.startMs <= ms } ?: return null
        if (ms > p.endMs + GAP_MS && p == pieces.last()) return null
        val piece = p.start until p.end
        val char = p.words.lastOrNull { it.second <= ms }?.first ?: run {
            val share = if (p.endMs > p.startMs) (ms - p.startMs).toDouble() / (p.endMs - p.startMs) else 0.0
            p.start + ((p.end - p.start) * share.coerceIn(0.0, 1.0)).toInt().coerceAtMost(p.end - p.start - 1).coerceAtLeast(0)
        }
        return piece to wordAround(text, char.coerceIn(p.start, (p.end - 1).coerceAtLeast(p.start)))
    }

    /** The word containing (or just before) the character at [i]. */
    fun wordAround(text: String, i: Int): IntRange {
        if (text.isEmpty()) return IntRange.EMPTY
        var a = i.coerceIn(0, text.length - 1)
        if (!text[a].isLetterOrDigit()) {
            while (a > 0 && !text[a].isLetterOrDigit()) a--
        }
        var b = a
        while (a > 0 && text[a - 1].isLetterOrDigit()) a--
        while (b < text.length - 1 && text[b + 1].isLetterOrDigit()) b++
        return a..b
    }

    private const val CHUNK_WORDS = 15
    private const val GAP_MS = 2000L
}
