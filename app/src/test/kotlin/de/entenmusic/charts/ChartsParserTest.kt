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
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartsParserTest {

    @Test
    fun `a feed is read in its order`() {
        val text = """
            {"feed":{"title":"Top Songs","results":[
              {"id":"1","name":"Eins","artistName":"A","artworkUrl100":"x","url":"u"},
              {"id":"2","name":"Zwei","artistName":"B & C"}
            ]}}
        """.trimIndent()

        assertEquals(
            listOf(ChartEntry(1, "Eins", "A", "x"), ChartEntry(2, "Zwei", "B & C")),
            ChartsParser.parse(text)
        )
    }

    @Test
    fun `the cover is read in a larger size`() {
        val text = """{"feed":{"results":[{"name":"E","artistName":"A","artworkUrl100":"https://i/100x100bb.jpg"}]}}"""
        assertEquals("https://i/200x200bb.jpg", ChartsParser.parse(text).single().artwork)
    }

    @Test
    fun `entries without title or artist are left out and the ranks stay in a row`() {
        val text = """{"feed":{"results":[{"name":"Eins"},{"name":"Zwei","artistName":"B"},{"artistName":"C"}]}}"""
        assertEquals(listOf(ChartEntry(1, "Zwei", "B")), ChartsParser.parse(text))
    }

    @Test
    fun `an answer that is no chart gives an empty one`() {
        assertTrue(ChartsParser.parse("").isEmpty())
        assertTrue(ChartsParser.parse("<html></html>").isEmpty())
        assertTrue(ChartsParser.parse("""{"feed":{}}""").isEmpty())
        assertTrue(ChartsParser.parse("""{"feed":{"results":"x"}}""").isEmpty())
        assertTrue(ChartsParser.parse("[1,2]").isEmpty())
    }
}
