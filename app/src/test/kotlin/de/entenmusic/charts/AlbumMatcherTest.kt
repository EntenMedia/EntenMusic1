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
package de.entenmusic.charts

import org.junit.Assert.assertEquals
import org.junit.Test

class AlbumMatcherTest {

    private fun candidate(name: String, vararg artists: String) =
        AlbumMatcher.Candidate(name, artists.toList())

    @Test
    fun theSameTitleAndArtistFits() {
        val list = listOf(candidate("Anderes", "Y"), candidate("Hits", "A", "B"))
        assertEquals(1, AlbumMatcher.pick("hits", listOf("B"), list))
    }

    @Test
    fun aDeluxeSuffixIsIgnored() {
        assertEquals(0, AlbumMatcher.pick("Hits (Deluxe Version)", listOf("A"), listOf(candidate("Hits", "A"))))
        assertEquals(0, AlbumMatcher.pick("Hits", listOf("A"), listOf(candidate("Hits [Remastered]", "A"))))
    }

    @Test
    fun anotherArtistDoesNotFit() {
        assertEquals(-1, AlbumMatcher.pick("Hits", listOf("A"), listOf(candidate("Hits", "Z"))))
    }

    @Test
    fun anotherTitleDoesNotFit() {
        assertEquals(-1, AlbumMatcher.pick("Hits", listOf("A"), listOf(candidate("Hits 2", "A"))))
    }
}
