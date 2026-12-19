// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import java.text.Normalizer

/**
 * Suggested to the writer until the library has a category of its own, in the app's language. A
 * topic exists only once used. Offered any longer, they turned into stray categories that drew
 * unrelated notes, in another language than the person's own categories (docs/research.md §2).
 */
internal object StarterTopics {
    private class Topic(
        val english: String, val italian: String, val german: String, val french: String, val spanish: String,
    ) {
        val keys = listOf(english, italian, german, french, spanish).map(::categoryKey).toSet()

        fun label(language: String?) = when (language) {
            "English" -> english
            "Italian" -> italian
            "German" -> german
            "French" -> french
            "Spanish" -> spanish
            else -> null
        }
    }

    private val topics = listOf(
        Topic("Home", "Casa", "Haushalt", "Maison", "Hogar"),
        Topic("Health", "Salute", "Gesundheit", "Santé", "Salud"),
        Topic("Finance", "Finanze", "Finanzen", "Finances", "Finanzas"),
        Topic("Work", "Lavoro", "Arbeit", "Travail", "Trabajo"),
        Topic("Travel", "Viaggi", "Reisen", "Voyages", "Viajes"),
        Topic("Transport", "Trasporti", "Verkehr", "Transports", "Transporte"),
        Topic("Cooking", "Cucina", "Kochen", "Cuisine", "Cocina"),
        Topic("Groceries", "Spesa", "Einkäufe", "Courses", "Compras"),
        Topic("Reading", "Lettura", "Lesen", "Lecture", "Lectura"),
        Topic("Family", "Famiglia", "Familie", "Famille", "Familia"),
        Topic("Pets", "Animali", "Haustiere", "Animaux", "Mascotas"),
        Topic("Gardening", "Giardinaggio", "Garten", "Jardinage", "Jardinería"),
        Topic("Sports", "Sport", "Sport", "Sport", "Deportes"),
        Topic("Admin", "Documenti", "Verwaltung", "Administratif", "Trámites"),
    )

    fun suggest(existing: List<String>, language: String?): List<String> {
        val used = existing.map(::categoryKey).filter { it.isNotBlank() }.toSet()
        if (used.isNotEmpty()) return emptyList()
        return topics.filter { it.keys.none(used::contains) }.mapNotNull { it.label(language) }
    }

    /** Reuse a translation of a starter topic when the same topic already has a label. */
    fun findExisting(key: String, categories: List<String>): String? {
        val topic = topics.firstOrNull { key in it.keys } ?: return null
        return categories.firstOrNull { categoryKey(it) in topic.keys }
    }
}

private val accentMarks = Regex("\\p{M}+")

internal fun categoryKey(label: String): String =
    Normalizer.normalize(label.lowercase().trim(), Normalizer.Form.NFD).replace(accentMarks, "")
