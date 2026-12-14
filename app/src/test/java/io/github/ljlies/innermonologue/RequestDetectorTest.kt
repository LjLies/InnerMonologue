// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.voice.RequestDetector
import io.github.ljlies.innermonologue.voice.RequestDetector.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class RequestDetectorTest {
    private fun check(expected: Kind, cases: List<String>) {
        val wrong = cases.filter { RequestDetector.read(it) != expected }
            .map { "\"$it\" → ${RequestDetector.read(it)}" }
        assertEquals("expected $expected", emptyList<String>(), wrong)
    }

    @Test
    fun questions() = check(
        Kind.QUESTION,
        listOf(
            "When is the dentist?",
            "when is the dentist",
            "What did Anna say about the party",
            "Where did I put the car keys",
            "Did I pay the electricity bill",
            "how much were the flights",
            "Quando devo andare dal dentista",
            "Cosa mi ha detto Marco della cena",
            "dov'è il parcheggio dell'ospedale",
            "Quanto costavano i biglietti?",
            "Ho già pagato la bolletta?", // Italian yes-or-no: the engine's "?"
            "Devo comprare il latte?",
            "dentista?",
            "Tell me what the plumber said",
            "Dimmi cosa ha detto l'idraulico",
            "When is it? At what time?", // two questions
        ),
    )

    @Test
    fun searches() = check(
        Kind.SEARCH,
        listOf(
            "Find the note about the plumber",
            "find plumber",
            "search for the books to buy",
            "Show me the shopping list",
            "Cerca la lista della spesa",
            "trova idraulico",
            "Fammi vedere le note sul viaggio",
            "Mostrami gli appunti della riunione",
        ),
    )

    @Test
    fun notes() = check(
        Kind.NOTE,
        listOf(
            "Remind me to call Anna tomorrow at six",
            "Ricordami di chiamare Anna domani alle sei",
            "I have to buy milk",
            "Devo comprare il latte",
            "Non dimenticare le chiavi",
            "Note to self, the parking is on level 3",
            "Idea for the app: a widget",
            // A statement that goes on: dictating
            "The meeting went well. Marco agreed to the new schedule and we start Monday",
            "La riunione è andata bene. Marco è d'accordo con il nuovo orario",
            // Starts like a question, but goes on past a full stop
            "What a day. I finally fixed the bike and took it for a ride",
            // Too long for a request
            "When I went to the market this morning I saw that the fish stall had moved to the other side " +
                "next to the bakery and the man said they would stay there all winter",
        ),
    )

    @Test
    fun unsureUntilThereIsASign() = check(
        Kind.UNSURE,
        listOf(
            "",
            "When", // could go anywhere: never cut off on one word
            "what is",
            "The meeting went well",
            "Ho parlato con Anna",
            "Do the laundry before Friday", // an imperative to-do, not "do I…"
            "c'è da pagare il bollo", // not a question without "?"
            "find", // nothing to find yet
        ),
    )

    @Test
    fun aNoteStaysANote() {
        var kind = Kind.UNSURE
        for (t in listOf("Devo", "Devo comprare", "Devo comprare il latte. Quando?")) {
            kind = RequestDetector.next(kind, t)
        }
        assertEquals(Kind.NOTE, kind)
        // A question that goes on turns into a note, and stays one
        kind = RequestDetector.next(Kind.UNSURE, "What did Anna say")
        assertEquals(Kind.QUESTION, kind)
        kind = RequestDetector.next(kind, "What did Anna say. She said the party is on Friday at her place")
        assertEquals(Kind.NOTE, kind)
        assertEquals(Kind.NOTE, RequestDetector.next(kind, "What did Anna say?"))
    }

    @Test
    fun longSpeechIsANote() {
        assertEquals(Kind.QUESTION, RequestDetector.read("When is the dentist", speechMs = 3_000))
        assertEquals(Kind.NOTE, RequestDetector.read("When is the dentist", speechMs = 20_000))
    }

    @Test
    fun aPauseTheEngineEndedWithAFullStopIsNotYetANote() {
        // The recogniser's full stops can be pauses (design.md): a few words after one are allowed
        assertEquals(Kind.QUESTION, RequestDetector.read("What did Anna say. About the party"))
    }

    @Test
    fun aSearchLosesItsOpening() {
        assertEquals("the note about the plumber", RequestDetector.query("Find the note about the plumber."))
        assertEquals("the books to buy", RequestDetector.query("search for the books to buy"))
        assertEquals("la lista della spesa", RequestDetector.query("Fammi vedere la lista della spesa"))
        assertEquals("When is the dentist", RequestDetector.query("When is the dentist?"))
    }
}
