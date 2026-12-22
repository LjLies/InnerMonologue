// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innerspeech.ai

/**
 * What the language model is asked, and how its answer is read. The wording was tried on
 * invented Italian and English notes (docs/research.md §2); keep changes there in step.
 */
object NotePrompt {
    // LLM PROMPT: tidying: the default writing instructions
    /**
     * How the note itself is written: the part the user can change in the settings. The rest of
     * the instructions (the answer's format, the language, the categories) stays fixed, because
     * the app reads the answer by its labels.
     */
    val DEFAULT_STYLE = """
        - Remove filler words, false starts and repetitions. When the speaker corrects themselves ("no wait", "actually", "anzi"), keep only the correction.
        - Keep the speaker's point of view and wording where you can. Keep every fact, name, number, date and place. Add nothing that isn't in the voice note. Don't answer questions found in it: they are part of the note.
        - Write sentences in short paragraphs, the way the speaker would write the note by hand; don't put each sentence on its own bullet. When the speaker lists several things (things to buy, to do or to read, steps in order), write those as bullet points ("- "). For example, "I need milk, eggs and, uh, bread" becomes three bullets; "I saw Marco, he left his job, he wants to open a shop" stays one paragraph.
    """.trimIndent()

    // LLM PROMPT: tidying: the instructions
    /**
     * The instructions for a note (or the first part of a long one), with [style] for the writing.
     * [counts]: also how many reminders and to-dos the note asks for, to choose the initial pin and show
     * placeholders during extraction (docs/plan.md G8; the wording was tried on 83 notes, research.md
     * §6). The counts come before the note: asked for after it, the model often stopped without
     * them.
     */
    fun system(style: String = DEFAULT_STYLE, counts: Boolean = false): String = """
        |You turn a transcribed voice note into a clear written note for the person who spoke it. The transcript comes from speech recognition: it may contain filler words, repetitions, false starts, self-corrections and misheard words, and its full stops and capital letters are often wrong: a full stop may only mean the speaker paused, and a sentence may run on into the next. Punctuate by the meaning.
        |
        |Answer in exactly this format, with these English labels:
        |TITLE: a short title in the language of the voice note, at most 8 words
        |CATEGORY: one subject category
        |TAGS: up to 4 short tags, separated by commas, or nothing
        |${if (counts) "REMINDERS: a number\nTODOS: a number\n" else ""}NOTE:
        |the note
        |
        |Write the title, tags and note in the language of the voice note, even when the categories are in another language. Use a category for what the note is about, such as Health for calling a dentist or Home for fixing a leak. Having something to do or asking for a reminder does not make the subject Personal Planning. Use Personal Planning only when the subject is organising plans themselves. Prefer an existing category if its subject fits and copy its spelling exactly, even if it is in another language. If no existing category fits, use an appropriate starter topic when provided and copy its spelling exactly. Otherwise use a short reusable subject in the language of the note.
        |
        |How to write the note:
        |${style.trim()}${if (counts) "\n\n" + COUNTS else ""}
    """.trimMargin()

    // LLM PROMPT: tidying: how to count reminders and to-dos (G8)
    private val COUNTS = """
        |REMINDERS is how many different times the speaker asks to be reminded at. "Remind me at nine to water the plants and at noon to call the bank" is 2; "remind me tomorrow to buy milk and call Anna" is 1. A voice note may ask for no reminder, for one, or for several; when it asks for none, write 0. Count only when the speaker asks to be reminded or alerted, or to remember something at a given time ("remind me", "remember to … tomorrow", "ricordami", "avvisami"); a note that only mentions a time or a date asks for none.
        |TODOS is how many things the speaker says they themselves must, need or want to do, buy or get ("I need", "I have to", "devo", "mi serve"), each counted once: "I need batteries, a ladder and some glue" is 3. Not what goes in a reminder. When there are none, write 0. A list that only informs (a recipe, the steps of a job, what someone said or decided) has no to-dos. An idea, a fact, an opinion, something already done, what someone else has to do, or a request about how to write the note is not a to-do.
        |REMINDERS and TODOS don't change how the note is written.
    """.trimMargin()

    // LLM PROMPT: tidying a long note: the instructions for the later parts
    /** The instructions for a part after the first of a long note: only its text is wanted. */
    fun systemContinuation(style: String = DEFAULT_STYLE): String = """
        |You turn part of a transcribed voice note into clear written text for the person who spoke it. The transcript comes from speech recognition: it may contain filler words, repetitions, false starts, self-corrections and misheard words, and its full stops and capital letters are often wrong: a full stop may only mean the speaker paused, and a sentence may run on into the next. Punctuate by the meaning.
        |
        |Answer with the text only, in the same language as the voice note, written this way:
        |${style.trim()}
    """.trimMargin()

    // LLM PROMPT: tidying: the request
    /** [language]: the note's language in English ("Italian"), named to the model if known. */
    fun user(
        transcript: String, categories: List<String>, language: String? = null, starterLanguage: String? = language,
    ): String = buildString {
        append(CATEGORIES)
        append(if (categories.isEmpty()) "(none yet)" else categories.take(MAX_CATEGORIES).joinToString(", "))
        val starters = StarterTopics.suggest(categories, starterLanguage)
        if (starters.isNotEmpty()) append("\nStarter topics: ").append(starters.joinToString(", "))
        append(if (language != null) "\n\nVoice note, in $language:\n" else "\n\nVoice note:\n")
        append(transcript.trim())
    }

    private const val CATEGORIES = "Existing categories: "

    /** [request] (from [user]) without the names of [leftOut] in its list of categories, for sharing the log. */
    fun withoutCategories(request: String, leftOut: Set<String>): String {
        if (!request.startsWith(CATEGORIES)) return request
        val line = request.substringBefore('\n')
        // Longest first: "Work, home" before "Work"
        val names = leftOut.sortedByDescending { it.length }.fold(line.removePrefix(CATEGORIES)) { list, name ->
            list.replace(Regex("(^|, )" + Regex.escape(name) + "(?=, |$)", RegexOption.IGNORE_CASE), "")
        }
        return CATEGORIES + names.removePrefix(", ") + request.removePrefix(line)
    }

    // LLM PROMPT: tidying a long note: the request for a later part
    fun userContinuation(part: String, language: String? = null): String =
        (if (language != null) "Part of the voice note, in $language:\n" else "Part of the voice note:\n") + part.trim()

    /** [reminders] and [todos]: the counts, when asked for and given (G8); null otherwise. */
    data class Parsed(val title: String, val category: String, val tags: List<String>, val body: String, val reminders: Int? = null, val todos: Int? = null)

    private val label = Regex(
        """^[\s*#_>\-]*(TITLE|TITOLO|CATEGORY|CATEGORIA|TAGS?|ETICHETTE|REMINDERS|TODOS|NOTE|NOTA|TESTO)[\s*_]*:[\s*_]*(.*)$""",
        RegexOption.IGNORE_CASE,
    )

    /** Reads the model's answer; anything missing comes back empty. [partial]: see [cleanBody]. */
    fun parse(output: String, categories: List<String>, partial: Boolean = false): Parsed {
        val lines = output.trim().removeSurrounding("```").lines().dropWhile { it.isBlank() }
        var title = ""
        var category = ""
        var tags = ""
        var reminders: Int? = null
        var todos: Int? = null
        val body = StringBuilder()
        var inBody = false
        for (line in lines) {
            val m = if (inBody) null else label.find(line)
            if (m == null) {
                if (inBody || line.isNotBlank()) {
                    inBody = true
                    body.appendLine(line)
                }
                continue
            }
            val value = m.groupValues[2].trim()
            when (m.groupValues[1].uppercase()) {
                "TITLE", "TITOLO" -> title = value
                "CATEGORY", "CATEGORIA" -> category = value
                "TAG", "TAGS", "ETICHETTE" -> tags = value
                "REMINDERS" -> reminders = Regex("""\d+""").find(value)?.value?.toIntOrNull()
                "TODOS" -> todos = Regex("""\d+""").find(value)?.value?.toIntOrNull()
                else -> {
                    inBody = true
                    if (value.isNotEmpty()) body.appendLine(value)
                }
            }
        }
        return Parsed(
            title = if (looksLikeJson(title)) "" else cleanTitle(title),
            category = matchCategory(cleanCategory(category), categories),
            tags = tags.split(',', ';').map { it.trim().trim('#', '*', '"', '\'', '.').trim() }
                .filter { it.isNotEmpty() && !it.equals("none", true) && !it.equals("nessuno", true) }
                .distinctBy { it.lowercase() }.take(MAX_TAGS),
            body = cleanBody(body.toString(), part = partial),
            reminders = reminders,
            todos = todos,
        )
    }

    /** An answer still being written, as far as it goes: see [draft]. */
    data class Draft(val title: String, val body: String, val reminders: Int? = null, val todos: Int? = null)

    /**
     * The title, text and counts so far of an answer still being written, to show it as it grows.
     * A last line that could still become a label ("CATEG") is left out until it's whole, so it
     * doesn't show up as the start of the text; a lone bullet stays a bullet, since more may
     * follow. A count is taken once its line has ended, so "1" isn't shown before "12".
     */
    fun draft(output: String): Draft {
        val lines = output.lines()
        val ended = parse(lines.dropLast(1).joinToString("\n"), emptyList(), partial = true)
        val last = lines.last().trimStart(' ', '*', '#', '_', '>', '-').uppercase()
        val unfinishedLabel = ':' !in last && last.isNotEmpty() && LABELS.any { it.startsWith(last) }
        // Once the text has begun, a line is text however it starts
        val p = if (unfinishedLabel && ended.body.isEmpty()) ended else parse(output, emptyList(), partial = true)
        return Draft(p.title, p.body, ended.reminders, ended.todos)
    }

    private val LABELS = listOf("TITLE", "TITOLO", "CATEGORY", "CATEGORIA", "TAGS", "ETICHETTE", "REMINDERS", "TODOS", "NOTE", "NOTA", "TESTO")

    private fun cleanTitle(s: String): String {
        val marks = charArrayOf('*', '#', '"', '\'', '“', '”', '«', '»', ' ')
        return s.trim(*marks).removeSuffix(".").trim(*marks).take(MAX_TITLE)
    }

    private fun cleanCategory(s: String): String {
        val c = s.split(',', ';', '/').first().trim().trim('*', '#', '"', '\'', '.').trim().take(MAX_CATEGORY)
        return c.replaceFirstChar { it.titlecase() }
    }

    /** Reuses an existing exact label or a known translation of a starter topic. */
    fun matchCategory(category: String, categories: List<String>): String {
        if (category.isEmpty()) return ""
        val key = categoryKey(category)
        return categories.firstOrNull { categoryKey(it) == key }
            ?: StarterTopics.findExisting(key, categories)
            ?: category
    }

    /**
     * Bullets as "- ", no runs of blank lines, no stray markdown fences. Bullets the model ran
     * together on one line ("- One. - Two.") go on lines of their own, and a single bullet, which
     * is never a list, becomes plain text (both seen on the phone, 2026-12-13). [part]: a later
     * part of a long note, whose one bullet may carry on the list of the part before.
     */
    fun cleanBody(s: String, part: Boolean = false): String {
        val text = cleanLines(s.lines().flatMap { line ->
            if (line.trimStart().startsWith("- ")) line.split(RUN_TOGETHER) else listOf(line)
        })
        if (looksLikeJson(text)) return ""
        val bullets = text.lines().filter { it.startsWith("- ") }
        if (part || bullets.size != 1) return text
        return text.lines().joinToString("\n") { if (it.startsWith("- ")) it.removePrefix("- ") else it }
    }

    /** "- One. - Two.": a sentence end, then a dash that starts another bullet. */
    private val RUN_TOGETHER = Regex("""(?<=[.!?;])\s+(?=- \S)""")

    private fun cleanLines(lines: List<String>): String = lines
        .map { it.trimEnd() }
        .filterNot { it.trim().startsWith("```") }
        .map { line ->
            val t = line.trimStart()
            val indent = line.length - t.length
            when {
                t.startsWith("* ") || t.startsWith("• ") || t.startsWith("– ") -> " ".repeat(indent) + "- " + t.substring(2).trimStart()
                else -> line
            }
        }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    /**
     * Splits a long transcript into parts the model can take, at sentence ends where possible.
     * Gemma reads about 3.5-4 characters per token; with a 4096-token window, the prompt and up to
     * 1024 tokens of answer, a part of [max] characters fits.
     */
    fun chunks(text: String, max: Int = CHUNK_CHARS): List<String> {
        val t = text.trim()
        if (t.length <= max) return listOf(t)
        val parts = mutableListOf<String>()
        var start = 0
        while (start < t.length) {
            var end = minOf(start + max, t.length)
            if (end < t.length) {
                val window = t.substring(start, end)
                val cut = Regex("[.!?…]\\s").findAll(window).lastOrNull()?.range?.last
                    ?: window.lastIndexOf(' ').takeIf { it > max / 2 }
                if (cut != null && cut > max / 3) end = start + cut + 1
            }
            parts += t.substring(start, end).trim()
            start = end
        }
        return parts.filter { it.isNotEmpty() }
    }

    /**
     * If the model has started repeating itself (the same line three times in a row, or the same
     * long stretch twice at the end), the text before the loop; null if it hasn't.
     */
    fun cutLoop(text: String): String? {
        val lines = text.trimEnd().lines().filter { it.isNotBlank() }
        val last = lines.lastOrNull()?.trim().orEmpty()
        val run = lines.asReversed().takeWhile { it.trim() == last }.size
        if (last.length > 3 && run >= 3) return lines.dropLast(run - 1).joinToString("\n")
        // The same stretch (of at least MIN_LOOP characters, with letters in it) twice at the end
        val t = text.trimEnd()
        for (len in MIN_LOOP..minOf(MAX_LOOP, t.length / 2)) {
            val tail = t.substring(t.length - len)
            if (tail.any { it.isLetter() } && t.regionMatches(t.length - 2 * len, tail, 0, len)) {
                return t.substring(0, t.length - len).trimEnd()
            }
        }
        return null
    }

    const val CHUNK_CHARS = 6000
    private const val MIN_LOOP = 40
    private const val MAX_LOOP = 600
    const val MAX_CATEGORIES = 40
    private const val MAX_TAGS = 5
    private const val MAX_TITLE = 90
    private const val MAX_CATEGORY = 32
}
