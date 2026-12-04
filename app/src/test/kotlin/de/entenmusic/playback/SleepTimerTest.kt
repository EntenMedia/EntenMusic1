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
package de.entenmusic.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {

    private val timer = SleepTimer()
    private val minute = 60_000L

    @Test
    fun `a timer that is off has nothing to say`() {
        assertFalse(timer.isActive)
        assertNull(timer.tick(1_000))
    }

    @Test
    fun `the warning comes once, three minutes before the end`() {
        timer.start(0, 10 * minute)

        assertFalse(timer.tick(6 * minute)!!.warn)
        assertTrue(timer.tick(7 * minute)!!.warn)
        assertFalse(timer.tick(7 * minute + 1_000)!!.warn)
        assertFalse(timer.tick(8 * minute)!!.warn)
    }

    @Test
    fun `a short timer warns at its first tick`() {
        timer.start(0, 2 * minute)
        assertTrue(timer.tick(1_000)!!.warn)
    }

    @Test
    fun `the volume fades out in the last seconds only`() {
        timer.start(0, minute)

        assertEquals(1f, timer.tick(minute - SleepTimer.FADE_MS)!!.volume, 0f)
        assertEquals(0.5f, timer.tick(minute - SleepTimer.FADE_MS / 2)!!.volume, 0.001f)
        assertEquals(1f, SleepTimer().apply { start(0, 5 * minute) }.tick(0)!!.volume, 0f)
    }

    @Test
    fun `when the time is up it finishes once and is off`() {
        timer.start(0, minute)

        val last = timer.tick(minute + 500)!!
        assertTrue(last.finished)
        assertEquals(0, last.remainingMs)
        assertEquals(1f, last.volume, 0f)
        assertFalse(timer.isActive)
        assertNull(timer.tick(minute + 1_000))
    }

    @Test
    fun `starting again begins anew, cancelling turns it off`() {
        timer.start(0, 4 * minute)
        assertTrue(timer.tick(2 * minute)!!.warn)

        timer.start(2 * minute, 10 * minute)
        assertEquals(12 * minute, timer.endsAt)
        assertFalse(timer.tick(3 * minute)!!.warn)

        timer.cancel()
        assertEquals(0, timer.endsAt)
        assertNull(timer.tick(4 * minute))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a duration of zero is rejected`() {
        timer.start(0, 0)
    }

    @Test
    fun `a time of day later today counts the minutes to it`() {
        assertEquals(90, SleepTimer.minutesUntil(23, 0, 21, 30, 0))
    }

    @Test
    fun `a time of day that has passed means tomorrow`() {
        assertEquals(22 * 60, SleepTimer.minutesUntil(1, 0, 3, 0, 0))
    }

    @Test
    fun `the same minute means tomorrow and a part of a minute counts whole`() {
        assertEquals(24 * 60, SleepTimer.minutesUntil(22, 15, 22, 15, 0))
        assertEquals(1, SleepTimer.minutesUntil(22, 15, 22, 14, 30))
    }
}
