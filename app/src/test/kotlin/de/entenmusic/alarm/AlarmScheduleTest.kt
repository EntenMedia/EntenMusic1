/*
 * EntenMusic
 * Copyright (C) 2026 EntenMusic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.entenmusic.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class AlarmScheduleTest {

    private val berlin = TimeZone.getTimeZone("Europe/Berlin")

    private fun at(y: Int, month: Int, d: Int, h: Int, min: Int, sec: Int = 0): Long =
        Calendar.getInstance(berlin).apply { clear(); set(y, month - 1, d, h, min, sec) }.timeInMillis

    // 2026-12-03 is a Thursday
    @Test
    fun aTimeLaterTodayRingsToday() {
        assertEquals(at(2026, 12, 3, 7, 30), AlarmSchedule.next(7, 30, emptySet(), at(2026, 12, 3, 6, 0), berlin))
    }

    @Test
    fun aTimeThatHasPassedRingsTomorrow() {
        assertEquals(at(2026, 12, 4, 7, 30), AlarmSchedule.next(7, 30, emptySet(), at(2026, 12, 3, 8, 0), berlin))
    }

    @Test
    fun theSecondOfTheTimeItselfIsAlreadyOver() {
        assertEquals(at(2026, 12, 4, 7, 30), AlarmSchedule.next(7, 30, emptySet(), at(2026, 12, 3, 7, 30), berlin))
    }

    @Test
    fun onlyTheChosenWeekdaysRing() {
        val monday = setOf(Calendar.MONDAY)
        // From Thursday the next Monday is the 7th
        assertEquals(at(2026, 12, 7, 6, 45), AlarmSchedule.next(6, 45, monday, at(2026, 12, 3, 12, 0), berlin))
        // On Monday before the time it is that day, after it a week later
        assertEquals(at(2026, 12, 7, 6, 45), AlarmSchedule.next(6, 45, monday, at(2026, 12, 7, 5, 0), berlin))
        assertEquals(at(2026, 12, 14, 6, 45), AlarmSchedule.next(6, 45, monday, at(2026, 12, 7, 7, 0), berlin))
    }

    @Test
    fun theTimeHoldsAcrossTheChangeToWinterTime() {
        // Clocks go back on 2026-10-25, 07:00 stays 07:00 on the clock
        assertEquals(at(2026, 10, 26, 7, 0), AlarmSchedule.next(7, 0, emptySet(), at(2026, 10, 25, 8, 0), berlin))
    }

    @Test
    fun anImpossibleTimeOrDayIsRefused() {
        assertThrows(IllegalArgumentException::class.java) { AlarmSchedule.next(24, 0, emptySet(), 0L, berlin) }
        assertThrows(IllegalArgumentException::class.java) { AlarmSchedule.next(7, 0, setOf(9), 0L, berlin) }
    }
}
