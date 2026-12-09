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
package de.entenmusic.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGenresTest {

    @Test
    fun `every genre has a label and a query of its own`() {
        assertTrue(HomeGenres.ALL.all { it.label.isNotBlank() && it.query.isNotBlank() })
        assertEquals(HomeGenres.ALL.size, HomeGenres.ALL.map { it.label }.toSet().size)
        assertEquals(HomeGenres.ALL.size, HomeGenres.ALL.map { it.query }.toSet().size)
    }

    @Test
    fun `the query names the genre`() {
        assertEquals("Rock Playlist", HomeGenres.ALL.first { it.label == "Rock" }.query)
    }

    @Test
    fun `moods and themes of YouTube Music are there`() {
        val labels = HomeGenres.ALL.map { it.label }
        assertTrue(labels.containsAll(listOf("Filmmusik", "Gaming-Musik", "Fitness & Workout", "Schlafen", "Fokus")))
    }

    @Test
    fun `genres and moods fill whole columns of four rows, only the last may have gaps`() {
        val all = HomeGenres.GENRES + HomeGenres.MOODS_AND_THEMES
        val columns = columnsOf(all)
        assertEquals((all.size + 3) / 4, columns)
        assertEquals(all.take(4).map { it.label }, columnOf(all, 0).map { it?.label })
        (0 until columns - 1).forEach { assertTrue(columnOf(all, it).none { genre -> genre == null }) }
        assertEquals(null, columnOf(all, columns).first())
    }
}
