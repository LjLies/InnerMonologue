// SPDX-FileCopyrightText: 2026 LjL
// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.ljlies.innermonologue

import io.github.ljlies.innermonologue.data.Night
import io.github.ljlies.innermonologue.data.Night.Said
import io.github.ljlies.innermonologue.data.When
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

/** Night hours (docs/plan.md G3), with LjL's rules of 13 December. */
class NightTest {
    private val night = Night.Window.DEFAULT // 23:00–07:00
    private fun at(d: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, d, h, m)

    @Test
    fun theWindowCrossesMidnight() {
        assertTrue(LocalTime.of(23, 0) in night)
        assertTrue(LocalTime.of(2, 0) in night)
        assertFalse(LocalTime.of(7, 0) in night)
        assertFalse(LocalTime.of(14, 0) in night)
        val day = Night.Window(LocalTime.of(1, 0), LocalTime.of(6, 0))
        assertTrue(LocalTime.of(3, 0) in day)
        assertFalse(LocalTime.of(23, 0) in day)
    }

    @Test
    fun aBareHourAtNightMovesToTheDayWithoutAsking() {
        // "alle 2", read as 02:00: 14:00, set as sure
        assertEquals(Night.Outcome(at(15, 14), false), Night.place(at(15, 2), Said.BARE_HOUR, night))
        // "alle 11" said late, read as 23:00: 11:00 the next day
        assertEquals(Night.Outcome(at(16, 11), false), Night.place(at(15, 23), Said.BARE_HOUR, night))
        // in the day already: as it is
        assertEquals(Night.Outcome(at(15, 9), false), Night.place(at(15, 9), Said.BARE_HOUR, night))
    }

    @Test
    fun aTimeMeantForTheNightWaitsToBeChecked() {
        // "alle 2 di notte", "alle 23": as said, to check
        assertEquals(Night.Outcome(at(15, 2), true), Night.place(at(15, 2), Said.EXPLICIT, night))
        // "tra 30 minuti" said at 23:40
        assertEquals(Night.Outcome(at(16, 0, 10), true), Night.place(at(16, 0, 10), Said.FROM_NOW, night))
        // in the day: nothing to check
        assertEquals(Night.Outcome(at(15, 15), false), Night.place(at(15, 15), Said.FROM_NOW, night))
    }

    @Test
    fun anHourTheAppChoseMovesAfterTheNight() {
        val late = Night.Window(LocalTime.of(2, 0), LocalTime.of(10, 0))
        // "domani" read as 9:00, still in a night that ends at 10: 10:30, ringing as set
        assertEquals(Night.Outcome(at(16, 10, 30), false), Night.place(at(16, 9), Said.OTHER, late))
        // the evening side of a long night stays as it is, to check
        val long = Night.Window(LocalTime.of(18, 0), LocalTime.of(7, 0))
        assertEquals(Night.Outcome(at(15, 19), true), Night.place(at(15, 19), Said.OTHER, long))
        // the usual night (23 to 7) leaves 9:00 alone
        assertEquals(Night.Outcome(at(16, 9), false), Night.place(at(16, 9), Said.OTHER, night))
    }

    @Test
    fun onANightLongerThanTwelveHoursBothReadingsAreAtNight() {
        val long = Night.Window(LocalTime.of(18, 0), LocalTime.of(7, 0))
        // "alle 6": 06:00 and 18:00 are both at night: as read, to check
        assertEquals(Night.Outcome(at(16, 6), true), Night.place(at(16, 6), Said.BARE_HOUR, long))
    }

    @Test
    fun howATimeWasSaid() {
        assertEquals(Said.BARE_HOUR, Night.saidOf(false, null, "2", null, false))
        assertEquals(Said.BARE_HOUR, Night.saidOf(false, "tomorrow", "6:30", null, false))
        assertEquals(Said.EXPLICIT, Night.saidOf(false, null, "2", "morning", false)) // "alle 2 di notte"
        assertEquals(Said.EXPLICIT, Night.saidOf(false, null, "23", null, false))
        assertEquals(Said.EXPLICIT, Night.saidOf(false, null, "0", null, false))
        assertEquals(Said.EXPLICIT, Night.saidOf(false, "today", null, "night", false)) // "stanotte"
        assertEquals(Said.EXPLICIT, Night.saidOf(false, "tomorrow", null, null, true)) // "domani a quest'ora"
        assertEquals(Said.FROM_NOW, Night.saidOf(true, null, null, null, false))
        assertEquals(Said.OTHER, Night.saidOf(false, "tomorrow", null, null, false))
        assertEquals(Said.OTHER, Night.saidOf(false, "today", null, "evening", false))
        // The model's fields, for languages InTime doesn't read
        assertEquals(Said.FROM_NOW, Night.saidOf(When.Fields(minutesLater = 30.0)))
        assertEquals(Said.BARE_HOUR, Night.saidOf(When.Fields(daysLater = 1, clock = "3")))
        assertEquals(Said.EXPLICIT, Night.saidOf(When.Fields(clock = "3", partOfDay = "night")))
    }

    @Test
    fun tomorrowSaidAfterMidnightIsTodaysDate() {
        assertTrue(night.notSleptYet(at(16, 1, 30)))
        assertFalse(night.notSleptYet(at(15, 23, 30))) // before midnight, tomorrow is tomorrow
        assertFalse(night.notSleptYet(at(16, 8)))
        // a night that ends at noon: at 11:16 the speaker is up, tomorrow is tomorrow
        assertFalse(Night.Window(LocalTime.of(2, 0), LocalTime.of(12, 0)).notSleptYet(at(16, 11, 16)))
        // A night that doesn't cross midnight but starts after it
        assertTrue(Night.Window(LocalTime.of(0, 30), LocalTime.of(6, 0)).notSleptYet(at(16, 2)))
        // nor one in the evening: "tomorrow" at 21:00 is tomorrow
        assertFalse(Night.Window(LocalTime.of(20, 0), LocalTime.of(23, 0)).notSleptYet(at(15, 21)))
    }
}
