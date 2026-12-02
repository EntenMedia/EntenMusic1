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
package de.entenmusic.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioRulesTest {

    @Test
    fun `a loud song is turned down, by the volume`() {
        val level = LoudnessLeveler.level(6.0)
        assertEquals(0.501f, level.volume, 0.001f)
        assertEquals(0, level.boostMb)
    }

    @Test
    fun `a quiet song is boosted, never above the limit`() {
        assertEquals(LoudnessLeveler.Level(1f, 300), LoudnessLeveler.level(-3.0))
        assertEquals(LoudnessLeveler.Level(1f, 600), LoudnessLeveler.level(-40.0))
    }

    @Test
    fun `the cut has a limit too`() {
        assertEquals(LoudnessLeveler.level(12.0), LoudnessLeveler.level(80.0))
    }

    @Test
    fun `an unknown loudness changes nothing`() {
        assertEquals(LoudnessLeveler.Level.NONE, LoudnessLeveler.level(null))
        assertEquals(LoudnessLeveler.Level.NONE, LoudnessLeveler.level(Double.NaN))
        assertEquals(LoudnessLeveler.Level.NONE, LoudnessLeveler.level(0.0))
    }

    @Test
    fun `flat leaves every band alone`() {
        assertEquals(listOf(0, 0, 0), EqPreset.FLAT.levels(listOf(60, 1000, 10000), -1500, 1500))
    }

    @Test
    fun `a device with the five usual bands gets the preset as it is`() {
        assertEquals(
            listOf(600, 400, 0, 0, 0),
            EqPreset.BASS.levels(EqPreset.REFERENCE_HZ, -1500, 1500)
        )
    }

    @Test
    fun `bands in between are read off the curve`() {
        // Halfway on the log scale between 60 and 230 Hz is about 117 Hz, between 6 and 4 dB
        val level = EqPreset.BASS.levels(listOf(117), -1500, 1500).single()
        assertTrue("was $level", level in 480..520)
    }

    @Test
    fun `levels stay inside what the device can do`() {
        assertEquals(listOf(300), EqPreset.BASS.levels(listOf(60), -300, 300))
        assertEquals(listOf(600), EqPreset.BASS.levels(listOf(20), -1500, 1500))
    }

    @Test
    fun `an unknown preset name is flat`() {
        assertEquals(EqPreset.FLAT, EqPreset.named("gone"))
        assertEquals(EqPreset.ROCK, EqPreset.named("ROCK"))
    }
}
