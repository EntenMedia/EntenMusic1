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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WaveformTest {

    @Test
    fun `a place that was not played has no level`() {
        val waveform = Waveform(10_000)
        waveform.record(1_000, 0.5f)
        assertEquals(0.5f, waveform.levelBetween(1_000, 1_100), 0f)
        assertEquals(-1f, waveform.levelBetween(5_000, 5_100), 0f)
    }

    @Test
    fun `the highest level of a range counts`() {
        val waveform = Waveform(10_000)
        waveform.record(1_000, 0.2f)
        waveform.record(1_100, 0.9f)
        waveform.record(1_150, 0.4f)
        assertEquals(0.9f, waveform.levelBetween(1_000, 1_300), 0f)
        assertEquals(0.9f, waveform.peak, 0f)
    }

    @Test
    fun `a place outside the song is ignored`() {
        val waveform = Waveform(1_000)
        waveform.record(5_000, 1f)
        waveform.record(-5, 1f)
        assertEquals(0f, waveform.peak, 0f)
    }

    @Test
    fun `the tap gives the effective level once and starts again`() {
        LevelTap.take()
        // Two values of 0.6 and two of 0.8: the effective level is sqrt((2 * 0.36 + 2 * 0.64) / 4)
        LevelTap.offer(0.72, 2)
        LevelTap.offer(1.28, 2)
        assertEquals(kotlin.math.sqrt(0.5).toFloat(), LevelTap.take(), 0.0001f)
        assertEquals(0f, LevelTap.take(), 0f)
    }

    @Test
    fun `songs are kept by id and a song of another length starts again`() {
        Waveforms.record("a", 500, 10_000, 0.5f)
        assertNotNull(Waveforms.of("a"))
        assertNull(Waveforms.of("b"))
        Waveforms.record("a", 500, 60_000, 0.2f)
        assertEquals(60_000, Waveforms.of("a")!!.lengthMs)
        Waveforms.record(null, 500, 10_000, 0.5f)
    }
}
