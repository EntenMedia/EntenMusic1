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
import org.junit.Assert.assertNull
import org.junit.Test

class SongFadeTest {

    private val song = 200_000L
    private val fade = 6_000L

    @Test
    fun theStartComesUpFromSilence() {
        assertEquals(0f, SongFade.gain(0, song, fade), 0.001f)
        assertEquals(0.5f, SongFade.gain(3_000, song, fade), 0.001f)
        assertEquals(1f, SongFade.gain(6_000, song, fade), 0.001f)
    }

    @Test
    fun theEndGoesDownToSilence() {
        assertEquals(1f, SongFade.gain(194_000, song, fade), 0.001f)
        assertEquals(0.5f, SongFade.gain(197_000, song, fade), 0.001f)
        assertEquals(0f, SongFade.gain(200_000, song, fade), 0.001f)
    }

    @Test
    fun theMiddleIsUntouched() {
        assertEquals(1f, SongFade.gain(100_000, song, fade), 0f)
    }

    @Test
    fun aShortSongFadesAtMostHalfEachWay() {
        // 8 s song, 10 s fade: 4 s up, 4 s down
        assertEquals(1f, SongFade.gain(4_000, 8_000, 10_000), 0.001f)
        assertEquals(0.5f, SongFade.gain(2_000, 8_000, 10_000), 0.001f)
    }

    @Test
    fun offOrWithoutDurationThereIsNoFade() {
        assertEquals(1f, SongFade.gain(0, song, 0), 0f)
        assertEquals(1f, SongFade.gain(5, 0, fade), 0f)
        assertNull(SongFade.msUntilFade(0, song, 0))
        assertNull(SongFade.msUntilFade(0, -9223372036854775807L, fade))
    }

    @Test
    fun theWaitUntilTheNextFadeIsKnown() {
        assertEquals(0L, SongFade.msUntilFade(1_000, song, fade))
        assertEquals(94_000L, SongFade.msUntilFade(100_000, song, fade))
        assertEquals(0L, SongFade.msUntilFade(195_000, song, fade))
    }
}
