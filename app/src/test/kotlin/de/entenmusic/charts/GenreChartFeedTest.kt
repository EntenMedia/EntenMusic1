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
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class GenreChartFeedTest {

    private val now = Instant.parse("2026-12-07T10:00:00Z")

    private fun feed(updated: String, entries: String) =
        """{"feed":{"updated":{"label":"$updated"},"entry":$entries}}"""

    private fun entry(title: String, artist: String) =
        """{"im:name":{"label":"$title"},"im:artist":{"label":"$artist"}}"""

    @Test
    fun `a fresh chart is read in order`() {
        val chart = GenreChartFeed.parse(
            feed("2026-12-07T01:00:00-07:00", "[${entry("Eins", "A")},${entry("Zwei", "B")}]"), now
        )!!
        assertEquals(listOf("Eins", "Zwei"), chart.entries.map { it.title })
        assertEquals(listOf(1, 2), chart.entries.map { it.rank })
        assertEquals("B", chart.entries[1].artist)
    }

    @Test
    fun `a single entry comes as an object`() {
        assertEquals(1, GenreChartFeed.parse(feed("2026-12-07T01:00:00-07:00", entry("Eins", "A")), now)!!.entries.size)
    }

    @Test
    fun `an old chart is not used`() {
        assertNull(GenreChartFeed.parse(feed("2026-10-01T01:00:00-07:00", "[${entry("Eins", "A")}]"), now))
    }

    @Test
    fun `anything that is not the feed gives nothing`() {
        assertNull(GenreChartFeed.parse("<html>", now))
        assertNull(GenreChartFeed.parse("""{"feed":{"results":[]}}""", now))
        assertNull(GenreChartFeed.parse(feed("2026-12-07T01:00:00-07:00", "[]"), now))
    }

    @Test
    fun `only known genres have a number`() {
        assertEquals(18, GenreChartFeed.genreId("Hip-Hop"))
        assertNull(GenreChartFeed.genreId("Schlager"))
    }
}
