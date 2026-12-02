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
import org.junit.Test

class ListeningStatsTest {

    private val t = 10 * DAY

    @Test
    fun `no listens give empty statistics`() {
        assertEquals(ListeningStats.EMPTY, ListeningStats.of(emptyList()))
    }

    @Test
    fun `plays, minutes and the favourites are counted`() {
        val a = track("a", artist = "A")
        val b = track("b", artist = "B")
        val stats = ListeningStats.of(
            listOf(
                listen(a, t, 180), listen(a, t + 1, 180), listen(a, t + 2, 180),
                listen(b, t + 3, 120),
            )
        )
        assertEquals(4, stats.plays)
        assertEquals(11, stats.minutes)
        assertEquals(listOf(Ranked("Song a – A", 3), Ranked("Song b – B", 1)), stats.topSongs)
        assertEquals(listOf(Ranked("A", 3), Ranked("B", 1)), stats.topArtists)
    }

    @Test
    fun `a skipped listen is not a play`() {
        val a = track("a")
        val stats = ListeningStats.of(listOf(listen(a, t, 200), listen(a, t + 1, 2)))
        assertEquals(1, stats.plays)
    }

    @Test
    fun `the same song under two ids is one song and an artist is one whatever the case`() {
        val one = Track("1", "Song", listOf("ABBA"))
        val two = Track("2", "Song (feat. X)", listOf("abba"))
        val stats = ListeningStats.of(listOf(listen(one, t), listen(two, t + 1)))
        assertEquals(listOf(Ranked("Song – ABBA", 2)), stats.topSongs)
        assertEquals(listOf(Ranked("ABBA", 2)), stats.topArtists)
    }

    @Test
    fun `the lists are cut at the top size`() {
        val listens = (1..8).map { listen(track("t$it", artist = "A$it"), t + it) }
        val stats = ListeningStats.of(listens, top = 3)
        assertEquals(3, stats.topSongs.size)
        assertEquals(3, stats.topArtists.size)
    }
}
