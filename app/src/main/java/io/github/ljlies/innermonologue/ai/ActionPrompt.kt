// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

import java.text.Normalizer
import org.json.JSONObject

/**
 * Asks the language model what a voice note asks for: things to do and reminders. Crossing off
 * open to-dos by voice is no longer a note's job (docs/plan.md G1). The model only says what was
 * said ("tomorrow 11:00"); the app works out dates
 * ([io.github.ljlies.innermonologue.data.When]), because small models get date arithmetic wrong.
 *
 * The wording and the examples were tried on Gemma 4 E2B with English and Italian voice notes
 * (docs/research.md §6). What it still gets wrong (an idea taken as a to-do, a reminder nobody
 * asked for) is caught by [check].
 */
object ActionPrompt {
    // LLM PROMPT: to-dos and reminders: the instructions
    val SYSTEM = """
        |You read a transcribed voice note and find the things the speaker has to do or get themselves, later, and the reminders the speaker asks the app for. The app keeps a to-do list and sets reminders that ring at a time. The note itself is written by another step, which also takes care of any request about how to write it (as a list, in another language, a name corrected, a shorter title): such a request is not a TODO.
        |
        |Answer with one line per action and nothing else, in these forms:
        |TODO: a thing to do
        |REMIND: when | what to remind
        |If the voice note asks for none of these, answer only: NONE
        |
        |Rules:
        |- TODO: only when the speaker says that they themselves must, need or want to do, buy or get something ("I need", "I have to", "devo", "mi serve"), one line each, short, in the language of the voice note. An idea, a fact, an opinion, what someone else has to do, or something already done is not a TODO. Not what goes in a REMIND.
        |- REMIND: only when the speaker asks to be reminded or alerted, or to remember something at a given time ("remind me", "remember to … tomorrow", "ricordami", "avvisami"). For "when", write the day and time as said, in English, such as: tomorrow 11:00, friday 17:00, today 19:30, in 20 minutes, in 2 hours, after tomorrow morning, next monday 09:00, 15/12, wednesday evening, tomorrow same time. Use 24-hour times. Never work out a date. If you aren't sure what day or time the speaker means, end the "when" with a question mark: tomorrow evening? | … For "what to remind", write it short, in the language of the voice note, so that it makes sense on its own when it rings.
        |
        |Example 1
        |Voice note:
        |uhm so I called Anna, and remind me on Saturday at ten to take the bike in, oh and I need stamps
        |Answer:
        |REMIND: saturday 10:00 | Take the bike in
        |TODO: Buy stamps
        |
        |Example 2
        |Voice note:
        |ieri sera ho visto un documentario sulle balene, incredibile quanto cantano
        |Answer:
        |NONE
        |
        |Example 3
        |Voice note:
        |idea for the party: a seventies theme. And Marco has to renew his passport before the trip
        |Answer:
        |NONE
    """.trimMargin()

    /**
     * Ways of getting a reminder's time, to compare on the phone (docs/research.md §6), all ending
     * in the JSON fields that [io.github.ljlies.innermonologue.data.When] counts.
     */
    enum class TimeMethod(val label: String) {
        B("B: two steps, the second sees the first's time"),
        C("C: two steps, the second sees only the note"),
        D("D: two steps, the first copies the time as said"),
        E("E: one step, the time as JSON"),
        F("F: one step, JSON with \"in\" or a day"),
    }

    // LLM PROMPT: times, methods B and C: how to write "when"
    private val WHEN_ENGLISH = """For "when", write the day and time as said, in English, such as: tomorrow 11:00, friday 17:00, today 19:30, in 20 minutes, in 2 hours, after tomorrow morning, next monday 09:00, 15/12, wednesday evening, tomorrow same time. Use 24-hour times. Never work out a date."""
    // LLM PROMPT: times, method D: how to write "when"
    private val WHEN_AS_SAID = """For "when", copy the words for the day and time exactly as the speaker said them, in the language of the voice note, such as: tomorrow at eleven, venerdì alle cinque, in twenty minutes, tra un quarto d'ora, the day after tomorrow in the morning, lunedì prossimo, il 15 dicembre, same time tomorrow. Don't translate them and never work anything out."""
    // LLM PROMPT: times, method E: the JSON fields
    private val WHEN_JSON = """For "when", write one JSON object with the parts of the time, copied as the speaker said them, leaving out the fields that weren't said; the app does the counting. The fields:
- minutes_later: only for a time counted from now: "in 20 minutes" is 20, "in a quarter of an hour" 15, "in three quarters of an hour" 45, "in an hour and a half" 30 (with hours_later 1).
- hours_later: only for a time counted from now: "in 2 hours" is 2. Never for a time of day: "at seven" is clock 7.
- days_later: 1 for tomorrow, 2 for the day after tomorrow, 3 for "in 3 days". 0 when a weekday is said.
- weeks_later: 1 for "next week" or "in a week". 0 when a weekday is said.
- weekday: the day of the week said, in English, such as friday; "next monday" is monday.
- date: a date said, as DD/MM.
- clock: the time of day said, as H or H:MM: "at seven" is 7, "half past four" is 4:30, "a quarter past nine" 9:15, "alle otto e mezza" 8:30, "um halb neun" 8:30, "17h" 17.
- part_of_day: morning, afternoon, evening, night, noon or midnight, if said; "tonight" is evening.
- same_time: true for "same time" or "this time".
Example: "venerdì alle cinque di pomeriggio" -> {"weekday": "friday", "clock": "5", "part_of_day": "afternoon"}
"""

    // LLM PROMPT: times, method F (the default): the JSON fields
    /**
     * F: like [WHEN_JSON], but a time counted from now ("in") and a day ("day": today, tomorrow…)
     * said apart, as LjL suggested: with E's fields Gemma wrote "tomorrow at 6 PM" as 6 hours
     * later, and dropped "tomorrow" (docs/research.md §6).
     */
    private val WHEN_IN_OR_DAY = """For "when", write one JSON object with the parts of the time, copied as the speaker said them, leaving out the parts that weren't said; the app does the counting. The parts:
- in: only for a time counted from now, as hours and minutes: "in 20 minutes" is {"minutes": 20}, "in three quarters of an hour" {"minutes": 45}, "in an hour and a half" {"hours": 1, "minutes": 30}, "in 2 hours" {"hours": 2}. Never for a time of day: "at 6" is clock 6, not in 6 hours.
- day: the day said, in English: today, tomorrow, the day after tomorrow, a weekday such as friday ("next monday" is monday), next week, in 3 days, or a date as DD/MM.
- clock: the time of day said, as H or H:MM: "at seven" is 7, "half past four" is 4:30, "a quarter past nine" 9:15, "alle otto e mezza" 8:30, "um halb neun" 8:30, "17h" 17.
- part_of_day: morning, afternoon, evening, night, noon or midnight, if said; "tonight" is evening.
- same_time: true for "same time" or "this time".
Examples: "domani alle sei di sera" -> {"day": "tomorrow", "clock": "6", "part_of_day": "evening"}; "tra un'ora e mezza" -> {"in": {"hours": 1, "minutes": 30}}"""

    // LLM PROMPT: to-dos and reminders: how each method changes the instructions
    /** The instructions for [method]. */
    fun system(method: TimeMethod): String = when (method) {
        TimeMethod.B, TimeMethod.C -> SYSTEM
        TimeMethod.D -> SYSTEM.replace(WHEN_ENGLISH, WHEN_AS_SAID)
        TimeMethod.E -> SYSTEM.replace(WHEN_ENGLISH, WHEN_JSON).replace("REMIND: when | what", "REMIND: {when as JSON} | what")
            .replace("REMIND: saturday 10:00 | Take the bike in", """REMIND: {"weekday": "saturday", "clock": "10"} | Take the bike in""")
        TimeMethod.F -> SYSTEM.replace(WHEN_ENGLISH, WHEN_IN_OR_DAY).replace("REMIND: when | what", "REMIND: {when as JSON} | what")
            .replace("REMIND: saturday 10:00 | Take the bike in", """REMIND: {"day": "saturday", "clock": "10"} | Take the bike in""")
    }

    /** What tidying counted in the note, to steer the request (docs/plan.md J8). */
    sealed interface Hint {
        /** It counted nothing: the answer's items are suggestions, on an unpinned card. */
        data object Suggest : Hint

        /** It counted one to-do, and InTime found a time to come in the note. */
        data object Timed : Hint

        /** "Look for items again": it counted more than were found. */
        data class Expected(val reminders: Int, val todos: Int) : Hint
    }

    // LLM PROMPT: to-dos and reminders: to-dos a note implies (LjL, 20 December)
    private val IMPLIED = "You can also suggest to-dos the voice note implies, when they seem relevant to it: for example, " +
        "a recipe can give its ingredients to buy, such as 'TODO: Buy guanciale', 'TODO: Buy pecorino'. " +
        "Ideas, opinions and things already done are not to-dos."

    // LLM PROMPT: to-dos and reminders: suggestions when tidying counted nothing
    /**
     * For a note tidying counted nothing in: a reminder for an appointment that was only mentioned
     * ("Have an appointment to morrow with a dentist at 15", LjL's log, 20 December), and to-dos
     * the note implies, such as a recipe's ingredients (LjL). Asking for any clear to-do brought
     * back statements made into to-dos (docs/research.md §6, "Suggestions and looking again").
     */
    val SUGGEST = "The speaker didn't ask for anything in this voice note. Still, if they mention an appointment or event of their own " +
        "at a future day or time, suggest a reminder for it: a REMIND with that time. $IMPLIED If nothing like that is in the voice note, answer NONE."

    // LLM PROMPT: to-dos and reminders: a to-do with a time
    /** For a note counted as one to-do in which InTime found a time to come (docs/research.md §6). */
    val TIMED = "This voice note mentions a time to come. Answer what the speaker has to do by then as a REMIND with that time, " +
        "also when the time is a deadline (\"for tomorrow\", \"by Friday\", \"within a week\"). " +
        "Keep it a TODO only when the time isn't when it is due, such as something that already happened."

    // LLM PROMPT: to-dos and reminders: looking again for the counted items
    /** Looking again, with tidying's counts, reminders and to-dos apart. */
    fun expected(reminders: Int, todos: Int): String =
        "This voice note was counted as having ${count(reminders, "reminder", "reminders")} and ${count(todos, "to-do", "to-dos")}, " +
            "more than were found. Look for them again. " +
            "A reminder can be an appointment or something to do at a day or time the speaker gave, even without \"remind me\": write it as a REMIND with that time. " +
            "Split lists into separate lines, repeating the shared verb and any shared reminder time. " +
            "For example, 'Buy milk, bread, butter' gives 'TODO: Buy milk', 'TODO: Buy bread', 'TODO: Buy butter'. " +
            "Keep the speaker's language. $IMPLIED Never invent items only to reach the counts."

    private fun count(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

    // LLM PROMPT: to-dos and reminders: the request
    /**
     * The request: the voice note, after the [hint] if there is one. Open to-dos used to come with
     * it, so that a note could cross them off; with 14 or more the model copied them all back
     * (docs/research.md §6), and crossing off is an action better taken where it's meant
     * (docs/plan.md G1).
     */
    fun user(transcript: String, language: String? = null, hint: Hint? = null): String = buildString {
        when (hint) {
            Hint.Suggest -> append(SUGGEST).append("\n\n")
            Hint.Timed -> append(TIMED).append("\n\n")
            is Hint.Expected -> append(expected(hint.reminders.coerceAtLeast(0), hint.todos.coerceAtLeast(0))).append("\n\n")
            null -> Unit
        }
        append(if (language != null) "Voice note, in $language:\n" else "Voice note:\n")
        append(transcript.trim())
    }

    sealed interface Action {
        data class Todo(val text: String) : Action
        /** [sure] is false when the model marked the time with "?" (or the app can't read it). */
        data class Remind(val whenText: String, val what: String, val sure: Boolean = true) : Action

        /** Open to-dos (1-based, as numbered in the prompt) said to be done; unsure: ask which. */
        data class Done(val items: List<Int>, val sure: Boolean) : Action
    }

    private val line = Regex("""^[\s*#>\-]*(TODO|TO-DO|REMIND|REMINDER|DONE|NONE)\b[\s*]*:?[\s*]*(.*)$""", RegexOption.IGNORE_CASE)

    /**
     * Gemma often copies the request itself into the item ("Ricordami di controllare il pin",
     * "Remind me to call Anna"): the item is what to do, so the asking is left out.
     */
    private val asking = Regex(
        """^(?:please\s+|per favore\s+)?(?:remind me|ricordami|ricordati|ricordarmi|avvisami|remember)\b[\s,]*(?:(?:to|that|about|di|che)\b\s*)?""",
        RegexOption.IGNORE_CASE,
    )

    fun withoutAsking(text: String): String {
        val rest = text.replaceFirst(asking, "").trim()
        return if (rest.length >= 2 && rest != text.trim()) rest else text
    }

    /** Reads the answer; [openCount] open to-dos were offered. */
    fun parse(output: String, openCount: Int): List<Action> {
        val actions = mutableListOf<Action>()
        for (raw in output.lines()) {
            val m = line.find(raw.trim()) ?: continue
            val value = m.groupValues[2].trim().trim('"', '*', '`').trim()
            when (m.groupValues[1].uppercase()) {
                "TODO", "TO-DO" -> {
                    val text = if (looksLikeJson(value)) jsonText(value)?.first else value
                    if (!text.isNullOrEmpty() && fold(text) !in NOTHING) {
                        actions += Action.Todo(withoutAsking(text.removeSuffix(".")))
                    }
                }
                "REMIND", "REMINDER" -> {
                    val separator = reminderSeparator(value)
                    // Gemma sometimes writes the whole reminder as one JSON object, reading the
                    // format line's label as a key: {"what to remind": "Ask about GitLab"}. The
                    // text is still there, and so are any parts of the time beside it.
                    // Or only the time, with no text at all (LjL's ci499 log): kept with an empty
                    // text, which the caller fills with the note's title
                    val (whenText, written) = if (separator < 0) {
                        jsonText(value)?.let { (text, rest) -> rest to text } ?: timeOnly(value)?.let { it to "" } ?: continue
                    } else {
                        value.substring(0, separator).trim() to value.substring(separator + 1).trim()
                    }
                    val label = if (separator < 0 && written.isEmpty()) "" else
                        (if (looksLikeJson(written)) jsonText(written)?.first else written)?.removeSuffix(".")
                    if (label == null || (label.isBlank() && separator >= 0)) continue
                    val sure = '?' !in whenText
                    actions += Action.Remind(whenText.replace("?", "").trim(), withoutAsking(label), sure)
                }
                "DONE" -> {
                    val numbers = Regex("\\d+").findAll(value).map { it.value.toInt() }.filter { it in 1..openCount }.distinct().toList()
                    if (numbers.isEmpty()) continue
                    val sure = '?' !in value && numbers.size == 1
                    if (sure) {
                        actions += Action.Done(numbers, true)
                    } else if ('?' !in value) {
                        numbers.forEach { actions += Action.Done(listOf(it), true) }
                    } else {
                        actions += Action.Done(numbers, false)
                    }
                }
            }
        }
        return actions
    }

    /** The keys Gemma has used, or might, for the text when it wraps a whole action in JSON. */
    private val TEXT_KEYS = listOf("what to remind", "what", "reminder text", "reminder", "remind", "text", "todo", "task", "action", "label")

    /**
     * The text of an action the model wrote as a JSON object (under one of [TEXT_KEYS]), and the
     * rest of the object, for a reminder's time ("{}" when nothing is left). Null when it isn't
     * JSON or has no such text: that is dropped, never shown raw.
     */
    private fun jsonText(value: String): Pair<String, String>? {
        val start = value.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var quoted = false
        var escaped = false
        var end = -1
        for (i in start until value.length) {
            val c = value[i]
            when {
                escaped -> escaped = false
                quoted && c == '\\' -> escaped = true
                c == '"' -> quoted = !quoted
                quoted -> Unit
                c == '{' -> depth++
                c == '}' -> if (--depth == 0) { end = i; break }
            }
        }
        if (end < 0) return null
        val o = runCatching { JSONObject(value.substring(start, end + 1)) }.getOrNull() ?: return null
        val key = o.keys().asSequence().firstOrNull { k ->
            fold(k).replace('_', ' ') in TEXT_KEYS && (o.opt(k) as? String)?.isNotBlank() == true
        } ?: return null
        val text = o.getString(key).trim()
        if (looksLikeJson(text)) return null
        o.remove(key)
        return text to o.toString()
    }

    /** [value] as a JSON object with some part of a time and nothing else, or null. */
    private fun timeOnly(value: String): String? {
        val o = runCatching { JSONObject(value.trim()) }.getOrNull() ?: return null
        return if (o.length() > 0 && o.keys().asSequence().all { it in TIME_KEYS }) o.toString() else null
    }

    private val TIME_KEYS = setOf("in", "day", "clock", "part_of_day", "same_time")

    /** A pipe inside the JSON time is part of the field value. */
    private fun reminderSeparator(value: String): Int {
        if (!value.startsWith('{')) return value.indexOf('|')
        var depth = 0
        var quoted = false
        var escaped = false
        for ((i, c) in value.withIndex()) {
            when {
                escaped -> escaped = false
                quoted && c == '\\' -> escaped = true
                c == '"' -> quoted = !quoted
                quoted -> Unit
                c == '{' -> depth++
                c == '}' -> depth--
                c == '|' && depth == 0 -> return i
            }
        }
        return -1
    }

    /**
     * Drops what the model got wrong in ways the app can tell: a reminder in a note that asks for
     * none (unless [reminders] says one is wanted all the same), a to-do that is one of the open
     * ones, the same as a reminder or the whole note repeated (the model's way of filing an idea as
     * a to-do), and the same to-do twice.
     */
    fun check(actions: List<Action>, transcript: String, open: List<String>, reminders: Boolean = false): List<Action> {
        val asks = reminders || asksToRemind(transcript)
        val openKeys = open.map(::fold).toSet()
        // Only reminders that stay: one dropped (the note asks for none) mustn't take its to-do
        // twin with it, which left an empty card (LjL's log, 19 December)
        val remindKeys = if (!asks) emptySet() else actions.filterIsInstance<Action.Remind>().map { fold(it.what) }.toSet()
        val seen = mutableSetOf<String>()
        val noteWords = words(transcript)
        return actions.filter { a ->
            when (a) {
                is Action.Remind -> asks
                is Action.Done -> true
                is Action.Todo -> {
                    val key = fold(a.text)
                    val words = words(a.text)
                    val echo = noteWords.size >= ECHO_MIN_WORDS &&
                        noteWords.count { it in words } >= noteWords.size * ECHO_SHARE
                    key !in openKeys && key !in remindKeys && !echo && seen.add(key)
                }
            }
        }
    }

    /** Whether the voice note asks to be reminded, in one of the languages offered. */
    fun asksToRemind(transcript: String): Boolean {
        val t = fold(transcript)
        return REMIND_WORDS.any { it in t }
    }

    private val NOTHING = setOf("none", "nessuno", "nessuna", "niente", "-", "n/a", "nothing")

    /** Stems of "remind me", "alert me", "wake me" and the like. */
    private val REMIND_WORDS = listOf(
        "remind", "reminder", "remember", "don't forget", "don’t forget", "dont forget", "alert me", "alarm", "wake me", "tell me", "let me know", "notify",
        "ricord", "promemoria", "non dimenticar", "non scordar", "avvis", "svegli", "dimmi", "allarme",
        "recuerd", "avisa", "rappelle", "rappel", "previens", "erinner", "wecke", "lembr", "avise",
        "提醒", "通知我", "叫醒我",
    )

    private const val ECHO_MIN_WORDS = 5
    private const val ECHO_SHARE = 0.85

    private fun words(s: String) = Regex("[\\p{L}\\p{N}]+").findAll(fold(s)).map { it.value }.toSet()

    fun fold(s: String): String =
        Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").trimEnd('.', '!')
}
