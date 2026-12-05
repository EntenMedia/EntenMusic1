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

class HomeLayoutTest {

    @Test
    fun `the Ente comes first and the genres next by default`() {
        val order = HomeLayout().order

        assertEquals(HomeSection.ENTE, order[0])
        assertEquals(HomeSection.GENRES, order[1])
        assertEquals(HomeSection.entries.toSet(), order.toSet())
    }

    @Test
    fun `a section moves one place up or down`() {
        val moved = HomeLayout().moveDown(HomeSection.ENTE)

        assertEquals(HomeSection.GENRES, moved.order[0])
        assertEquals(HomeSection.ENTE, moved.order[1])
        assertEquals(HomeLayout().order, moved.moveUp(HomeSection.ENTE).order)
    }

    @Test
    fun `the first cannot go up and the last cannot go down`() {
        val layout = HomeLayout()

        assertEquals(layout, layout.moveUp(layout.order.first()))
        assertEquals(layout, layout.moveDown(layout.order.last()))
    }

    @Test
    fun `a hidden section is not visible but keeps its place`() {
        val layout = HomeLayout().withHidden(HomeSection.GENRES, true)

        assertTrue(HomeSection.GENRES !in layout.visible)
        assertTrue(HomeSection.GENRES in layout.order)
        assertTrue(HomeSection.GENRES in layout.withHidden(HomeSection.GENRES, false).visible)
    }

    @Test
    fun `what is saved is read back`() {
        val layout = HomeLayout().moveDown(HomeSection.ENTE).moveDown(HomeSection.ENTE)
            .withHidden(HomeSection.SEASONAL, true)

        assertEquals(layout, HomeLayout.decode(layout.encode()))
    }

    @Test
    fun `nothing readable gives the default`() {
        assertEquals(HomeLayout(), HomeLayout.decode(null))
        assertEquals(HomeLayout(), HomeLayout.decode(""))
        assertEquals(HomeLayout(), HomeLayout.decode("???"))
    }

    @Test
    fun `an unknown name is dropped and a new section is added at the end`() {
        val layout = HomeLayout.decode("MINE,GONE,ENTE|GONE")

        assertEquals(HomeSection.MINE, layout.order[0])
        assertEquals(HomeSection.ENTE, layout.order[1])
        assertEquals(HomeSection.entries.toSet(), layout.order.toSet())
        assertEquals(HomeSection.entries.size, layout.order.size)
        assertTrue(layout.hidden.isEmpty())
    }
}
