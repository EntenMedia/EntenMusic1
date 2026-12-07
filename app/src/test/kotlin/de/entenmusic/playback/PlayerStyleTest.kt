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
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerStyleTest {

    @Test
    fun `a style is read back as it was written`() {
        val style = PlayerStyle(
            layout = PlayerLayout.VINYL,
            progress = ProgressStyle.BARS,
            controls = setOf(PlayerControl.SHUFFLE, PlayerControl.LYRICS),
            skipButtons = false,
            upNext = false,
            blurredBackground = false,
        )
        assertEquals(style, PlayerStyle.decode(style.encode()))
    }

    @Test
    fun `no controls at all is kept and is not the default`() {
        val style = PlayerStyle(controls = emptySet())
        assertEquals(emptySet<PlayerControl>(), PlayerStyle.decode(style.encode()).controls)
    }

    @Test
    fun `nothing saved or garbage gives the default`() {
        assertEquals(PlayerStyle(), PlayerStyle.decode(null))
        assertEquals(PlayerStyle(), PlayerStyle.decode("??;;="))
        assertEquals(PlayerLayout.CLASSIC, PlayerStyle.decode("layout=GONE").layout)
    }

    @Test
    fun `a control that is not known any more is dropped`() {
        assertEquals(setOf(PlayerControl.MORE), PlayerStyle.decode("controls=OLD,MORE").controls)
    }

    @Test
    fun `the bars of a song are always the same and in range`() {
        val bars = PlayerStyle.barHeights("song", 48)
        assertEquals(bars, PlayerStyle.barHeights("song", 48))
        assertEquals(48, bars.size)
        assertTrue(bars.all { it in 0.2f..1f })
        assertTrue(bars != PlayerStyle.barHeights("other", 48))
    }
}
