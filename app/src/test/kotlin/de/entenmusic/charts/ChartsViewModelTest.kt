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

class ChartsViewModelTest {

    @Test
    fun `several artists are told apart`() {
        assertEquals(listOf("A", "B"), ChartsViewModel.splitArtists("A & B"))
        assertEquals(listOf("A", "B"), ChartsViewModel.splitArtists("A, B"))
        assertEquals(listOf("A", "B"), ChartsViewModel.splitArtists("A feat. B"))
        assertEquals(listOf("A", "B", "C"), ChartsViewModel.splitArtists("A, B & C"))
    }

    @Test
    fun `a single artist stays whole`() {
        assertEquals(listOf("The Weeknd"), ChartsViewModel.splitArtists("The Weeknd"))
        assertEquals(listOf("Alex"), ChartsViewModel.splitArtists("Alex"))
    }
}
