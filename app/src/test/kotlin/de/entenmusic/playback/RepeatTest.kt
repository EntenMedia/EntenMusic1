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

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

class RepeatTest {

    @Test
    fun `a tap goes off, whole playlist, song once, song endless, off`() {
        assertEquals(Repeat.ALL, Repeat.OFF.next())
        assertEquals(Repeat.ONCE, Repeat.ALL.next())
        assertEquals(Repeat.ONE, Repeat.ONCE.next())
        assertEquals(Repeat.OFF, Repeat.ONE.next())
    }

    @Test
    fun `the player's modes map back and forth`() {
        assertEquals(Repeat.OFF, Repeat.of(Repeat.OFF.playerMode))
        assertEquals(Repeat.ALL, Repeat.of(Repeat.ALL.playerMode))
        assertEquals(Repeat.ONE, Repeat.of(Repeat.ONE.playerMode))
        assertEquals(Repeat.ONCE, Repeat.of(Repeat.ONE.playerMode, once = true))
        assertEquals(Repeat.OFF, Repeat.of(Repeat.OFF.playerMode, once = true))
        assertEquals(Repeat.OFF, Repeat.of(Player.REPEAT_MODE_OFF))
        assertEquals(Repeat.OFF, Repeat.of(99))
    }
}
