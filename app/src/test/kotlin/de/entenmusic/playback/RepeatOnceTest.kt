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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatOnceTest {

    private val rule = RepeatOnce()

    @Test
    fun `the song repeats once and then the repeat is over`() {
        rule.chosen(Repeat.ONCE)
        assertTrue(rule.armed)
        assertTrue(rule.transitioned())
        assertFalse(rule.armed)
        assertFalse(rule.transitioned())
    }

    @Test
    fun `skipping to another song cancels it`() {
        rule.chosen(Repeat.ONCE)
        assertTrue(rule.transitioned())
        assertFalse(rule.armed)
    }

    @Test
    fun `another mode chosen disarms it`() {
        rule.chosen(Repeat.ONCE)
        rule.chosen(Repeat.ONE)
        assertFalse(rule.armed)
        assertFalse(rule.transitioned())
    }

    @Test
    fun `endless repeat is never ended by the rule`() {
        rule.chosen(Repeat.ONE)
        assertFalse(rule.transitioned())
    }

    @Test
    fun `a mode set from outside cancels it, the song repeat of the player does not`() {
        rule.chosen(Repeat.ONCE)
        rule.playerModeChanged(Player.REPEAT_MODE_ONE)
        assertTrue(rule.armed)
        rule.playerModeChanged(Player.REPEAT_MODE_ALL)
        assertFalse(rule.armed)
    }

    @Test
    fun `the tap order has the single repeat before the endless one`() {
        assertEquals(
            listOf(Repeat.ALL, Repeat.ONCE, Repeat.ONE, Repeat.OFF),
            generateSequence(Repeat.OFF) { it.next() }.drop(1).take(4).toList()
        )
    }
}
