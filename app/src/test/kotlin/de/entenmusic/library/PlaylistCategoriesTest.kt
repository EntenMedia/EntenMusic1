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

package de.entenmusic.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistCategoriesTest {

    @Test
    fun `a category is added once and blank names are ignored`() {
        val c = PlaylistCategories().added(" Rock ").added("rock").added("  ")
        assertEquals(listOf("Rock"), c.names)
    }

    @Test
    fun `a playlist sits in one category and only in one that exists`() {
        val c = PlaylistCategories().added("Rock").added("Pop")
            .assign(1, "Rock").assign(1, "Pop").assign(2, "Jazz")
        assertEquals("Pop", c.categoryOf(1))
        assertNull(c.categoryOf(2))
        assertNull(c.assign(1, null).categoryOf(1))
    }

    @Test
    fun `removing a category empties it and renaming takes the playlists along`() {
        val c = PlaylistCategories().added("Rock").added("Pop").assign(1, "Rock").assign(2, "Pop")
        val removed = c.removed("Rock")
        assertEquals(listOf("Pop"), removed.names)
        assertNull(removed.categoryOf(1))
        val renamed = c.renamed("Pop", "Pop & Co")
        assertEquals("Pop & Co", renamed.categoryOf(2))
        assertEquals(c, c.renamed("Pop", "rock"))
    }

    @Test
    fun `what is written can be read again and nonsense is dropped`() {
        val c = PlaylistCategories().added("Rock; 80er").added("Pop").assign(7, "Rock; 80er").assign(9, "Pop")
        val (names, assigned) = c.encode()
        assertEquals(c, PlaylistCategories.decode(names, assigned))
        assertEquals(
            listOf("A"),
            PlaylistCategories.decode("A", setOf("x:A", "3:B")).names,
        )
        assertEquals(emptyMap<Long, String>(), PlaylistCategories.decode("A", setOf("x:A", "3:B")).assigned)
    }
}
