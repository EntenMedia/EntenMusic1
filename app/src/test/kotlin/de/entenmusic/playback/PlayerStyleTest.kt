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
            controls = listOf(PlayerControl.LYRICS, PlayerControl.DELETE, PlayerControl.SHUFFLE),
            skipButtons = false,
            upNext = false,
            blurredBackground = false,
        )
        assertEquals(style, PlayerStyle.decode(style.encode()))
    }

    @Test
    fun `no controls at all is kept and is not the default`() {
        val style = PlayerStyle(controls = emptyList())
        assertEquals(emptyList<PlayerControl>(), PlayerStyle.decode(style.encode()).controls)
    }

    @Test
    fun `an old saved style gets the endless mix, leveling and equalizer buttons once`() {
        val old = PlayerStyle.decode("controls=SHUFFLE,MORE")
        assertEquals(
            listOf(PlayerControl.SHUFFLE, PlayerControl.MORE, PlayerControl.ENDLESS, PlayerControl.NORMALIZE, PlayerControl.EQUALIZER),
            old.controls,
        )
        // Once written again they stay as the user left them, also when taken away
        val taken = PlayerStyle(controls = listOf(PlayerControl.SHUFFLE))
        assertEquals(listOf(PlayerControl.SHUFFLE), PlayerStyle.decode(taken.encode()).controls)
    }

    @Test
    fun `the order of the buttons is kept and doubles are dropped`() {
        val read = PlayerStyle.decode("controls=SHARE,MORE,SHARE,SHUFFLE;ctl2=1;ctl3=1")
        assertEquals(listOf(PlayerControl.SHARE, PlayerControl.MORE, PlayerControl.SHUFFLE), read.controls)
    }

    @Test
    fun `a button moves one place and stops at the ends`() {
        val style = PlayerStyle(controls = listOf(PlayerControl.SHUFFLE, PlayerControl.REPEAT, PlayerControl.SHARE))
        assertEquals(
            listOf(PlayerControl.REPEAT, PlayerControl.SHUFFLE, PlayerControl.SHARE),
            style.moved(PlayerControl.SHUFFLE, 1).controls,
        )
        assertEquals(style, style.moved(PlayerControl.SHUFFLE, -1))
        assertEquals(style, style.moved(PlayerControl.SHARE, 1))
        assertEquals(style, style.moved(PlayerControl.DELETE, 1))
    }

    @Test
    fun `the buttons of the more menu are marked as such`() {
        assertEquals(false, PlayerControl.MORE.inMenu)
        assertEquals(true, PlayerControl.DELETE.inMenu)
    }

    @Test
    fun `nothing saved or garbage gives the default`() {
        assertEquals(PlayerStyle(), PlayerStyle.decode(null))
        assertEquals(PlayerStyle(), PlayerStyle.decode("??;;="))
        assertEquals(PlayerLayout.CLASSIC, PlayerStyle.decode("layout=GONE").layout)
    }

    @Test
    fun `a control that is not known any more is dropped`() {
        assertEquals(listOf(PlayerControl.MORE), PlayerStyle.decode("controls=OLD,MORE;ctl2=1;ctl3=1").controls)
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
