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
package de.entenmusic.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TrackTest {

    @Test
    fun `case, punctuation and spacing do not make another song`() {
        val a = Track("1", "Hello,  World!", listOf("The Band"))
        val b = Track("2", "hello world", listOf("THE BAND"))
        assertEquals(a.key, b.key)
    }

    @Test
    fun `feat and video tags do not make another song`() {
        val a = Track("1", "Song", listOf("X"))
        assertEquals(a.key, Track("2", "Song (feat. Y)", listOf("X")).key)
        assertEquals(a.key, Track("3", "Song [Official Video]", listOf("X")).key)
    }

    @Test
    fun `live and remix versions stay other songs`() {
        val a = Track("1", "Song", listOf("X"))
        assertNotEquals(a.key, Track("2", "Song (Live)", listOf("X")).key)
        assertNotEquals(a.key, Track("3", "Song (Remix)", listOf("X")).key)
    }

    @Test
    fun `the same title by another artist is another song`() {
        assertNotEquals(
            Track("1", "Song", listOf("X")).key,
            Track("2", "Song", listOf("Y")).key,
        )
    }

    @Test
    fun `umlauts are kept`() {
        assertEquals("für elise", normalizeText("Für Elise!"))
    }
}
