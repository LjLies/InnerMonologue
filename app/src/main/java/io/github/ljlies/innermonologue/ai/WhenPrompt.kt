// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue.ai

/**
 * The second, narrow request for each reminder: the parts of its time as JSON fields, which
 * [io.github.ljlies.innermonologue.data.When] counts. Worded as tools/time_test.py json_system():
 * Gemma 4 E2B got 35 of 40 phrases in five languages right, E4B 40 (docs/research.md §6).
 */
object WhenPrompt {
    // LLM PROMPT: times, methods B, C and D: the second request
    val SYSTEM = """
        |A voice note, in any language, asks for a reminder. Answer with one JSON object, and nothing else, with the parts of when it should ring, copied as the speaker said them; leave out the fields that weren't said. The app does the counting. The fields:
        |- minutes_later: only for a time counted from now: "in 20 minutes" is 20, "in a quarter of an hour" 15, "in three quarters of an hour" 45, "in an hour and a half" 30 (with hours_later 1).
        |- hours_later: only for a time counted from now: "in 2 hours" is 2. Never for a time of day: "at seven" is clock 7.
        |- days_later: 1 for tomorrow, 2 for the day after tomorrow, 3 for "in 3 days". 0 when a weekday is said.
        |- weeks_later: 1 for "next week" or "in a week". 0 when a weekday is said.
        |- weekday: the day of the week said, in English, such as friday; "next monday" is monday.
        |- date: a date said, as DD/MM.
        |- clock: the time of day said, as H or H:MM: "at seven" is 7, "half past four" is 4:30, "a quarter past nine" 9:15, "alle otto e mezza" 8:30, "um halb neun" 8:30, "17h" 17.
        |- part_of_day: morning, afternoon, evening, night, noon or midnight, if said; "tonight" is evening.
        |- same_time: true for "same time" or "this time".
        |Example: "venerdì alle cinque di pomeriggio" -> {"weekday": "friday", "clock": "5", "part_of_day": "afternoon"}
    """.trimMargin()

    // LLM PROMPT: times, methods B, C and D: the request
    /** The [voice note][transcript], the [time as the first request wrote it][whenText] and [what] to remind. */
    fun user(transcript: String, whenText: String?, what: String) =
        "Voice note: ${transcript.trim()}\n" + (whenText?.let { "When: ${it.trim()}\n" } ?: "") + "Reminder: ${what.trim()}"
}
