// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.data

import java.io.DataInputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp

/**
 * A small neural language identifier: MediaPipe's language detector (Google, Apache-2.0; 111
 * languages, 0.3 MB), run here in plain Kotlin. Its weights are read from `language_id.bin`, which
 * `tools/language_model.py` writes from the published `.tflite`; MediaPipe's own Android library
 * would add 26 MB and Google's telemetry transport. The steps follow MediaPipe's NGramHash and
 * KmeansEmbeddingLookup ops: character 1- to 4-grams of the lowercased text, hashed into
 * embedding tables, averaged, then three dense layers and a softmax.
 */
class LanguageId private constructor(
    private val seed: Long,
    private val maxTokens: Int,
    private val heads: List<Head>,
    private val layers: List<Layer>,
    /** Language codes, as the model gives them ("it", "en", "ru-Latn", "unknown"). */
    val labels: List<String>,
) {
    private class Head(val n: Int, val vocab: Int, val encoding: Int, val block: Int, val table: ByteArray, val codebook: FloatArray)

    private class Layer(val outputs: Int, val inputs: Int, val weights: ByteArray, val scales: FloatArray, val bias: FloatArray)

    /** The probability of each of [labels] for [text]. */
    fun probabilities(text: String): FloatArray {
        val tokens = tokens(text)
        var x = FloatArray(heads.sumOf { it.encoding * it.block })
        var offset = 0
        for (head in heads) {
            val width = head.encoding * head.block
            for (start in tokens.indices) {
                var length = 0
                for (i in start until minOf(tokens.size, start + head.n)) length += tokens[i].size
                val bytes = ByteArray(length)
                var at = 0
                for (i in start until minOf(tokens.size, start + head.n)) {
                    tokens[i].copyInto(bytes, at); at += tokens[i].size
                }
                val row = (murmur(bytes, seed).toULong() % head.vocab.toULong()).toInt() + 1
                for (e in 0 until head.encoding) {
                    val code = head.table[row * head.encoding + e].toInt() and 0xff
                    for (b in 0 until head.block) x[offset + e * head.block + b] += head.codebook[code * head.block + b]
                }
            }
            for (i in offset until offset + width) x[i] /= maxOf(tokens.size, 1)
            offset += width
        }
        layers.forEachIndexed { index, layer ->
            val y = FloatArray(layer.outputs)
            for (o in 0 until layer.outputs) {
                var sum = 0f
                val base = o * layer.inputs
                for (i in 0 until layer.inputs) sum += layer.weights[base + i] * x[i]
                y[o] = sum * layer.scales[o] + layer.bias[o]
                if (index < layers.size - 1 && y[o] < 0f) y[o] = 0f
            }
            x = y
        }
        val max = x.max()
        val e = FloatArray(x.size) { exp(x[it] - max) }
        val total = e.sum()
        return FloatArray(e.size) { e[it] / total }
    }

    /**
     * MediaPipe's tokens: "^", each character (lowercased; anything but a letter becomes a
     * space) as its UTF-8 bytes, "$"; at most [maxTokens] in all.
     */
    private fun tokens(text: String): List<ByteArray> {
        val tokens = mutableListOf("^".toByteArray())
        var i = 0
        while (i < text.length && tokens.size + 1 < maxTokens) {
            val point = text.codePointAt(i)
            i += Character.charCount(point)
            tokens += if (Character.isLetter(point)) String(Character.toChars(Character.toLowerCase(point))).toByteArray() else SPACE
        }
        tokens += "$".toByteArray()
        return tokens
    }

    companion object {
        const val ASSET = "language_id.bin"

        private val SPACE = " ".toByteArray()

        private const val MUL = -0x395b586ca42e166bL // 0xc6a4a7935bd1e995

        private fun shiftMix(v: Long) = v xor (v ushr 47)

        /** MurmurHash64 with a seed, as MediaPipe's ops compute it. */
        internal fun murmur(bytes: ByteArray, seed: Long): Long {
            val aligned = bytes.size and 7.inv()
            var hash = seed xor (bytes.size.toLong() * MUL)
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var p = 0
            while (p < aligned) {
                hash = hash xor (shiftMix(buffer.getLong(p) * MUL) * MUL)
                hash *= MUL
                p += 8
            }
            if (bytes.size and 7 != 0) {
                var data = 0L
                for (i in 0 until (bytes.size and 7)) data = data or ((bytes[aligned + i].toLong() and 0xff) shl (8 * i))
                hash = hash xor data
                hash *= MUL
            }
            return shiftMix(shiftMix(hash) * MUL)
        }

        fun read(input: InputStream): LanguageId {
            val all = input.readBytes()
            val data = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN)
            val magic = ByteArray(8).also { data.get(it) }
            require(String(magic, Charsets.US_ASCII).startsWith("IMLID1")) { "Not a language model" }
            val seed = data.getLong()
            val maxTokens = data.getInt()
            val heads = List(data.getInt()) {
                val n = data.getInt(); val vocab = data.getInt(); val encoding = data.getInt()
                val codes = data.getInt(); val block = data.getInt()
                val table = ByteArray((vocab + 1) * encoding).also { data.get(it) }
                val codebook = FloatArray(codes * block) { data.getFloat() }
                Head(n, vocab, encoding, block, table, codebook)
            }
            val layers = List(data.getInt()) {
                val outputs = data.getInt(); val inputs = data.getInt()
                val weights = ByteArray(outputs * inputs).also { data.get(it) }
                Layer(outputs, inputs, weights, FloatArray(outputs) { data.getFloat() }, FloatArray(outputs) { data.getFloat() })
            }
            val labels = List(data.getInt()) {
                val bytes = ByteArray(data.get().toInt() and 0xff).also { data.get(it) }
                String(bytes, Charsets.UTF_8)
            }
            return LanguageId(seed, maxTokens, heads, layers, labels)
        }
    }
}
