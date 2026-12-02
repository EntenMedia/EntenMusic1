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

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoPlaylistsTest {

    private val now = 100 * DAY
    private val builder = AutoPlaylistBuilder(FakeSource())

    private fun listens(n: Int) = (1..n).map { listen(track("t$it"), now - it * 1000L) }

    @Test
    fun `a week with enough songs has the preferred size at most`() {
        assertEquals(50, builder.own(AutoPeriod.WEEK, listens(60)).tracks.size)
        assertEquals(100, builder.own(AutoPeriod.MONTH, listens(120)).tracks.size)
        assertEquals(150, builder.own(AutoPeriod.YEAR, listens(200)).tracks.size)
    }

    @Test
    fun `the minimums are 25, 100 and 150`() {
        assertEquals(25, AutoPeriod.WEEK.minTracks)
        assertEquals(50, AutoPeriod.WEEK.preferredTracks)
        assertEquals(100, AutoPeriod.MONTH.minTracks)
        assertEquals(150, AutoPeriod.YEAR.minTracks)
    }

    @Test
    fun `too few songs are not padded and the shortfall is shown`() {
        val week = builder.own(AutoPeriod.WEEK, listens(20))
        assertEquals(20, week.tracks.size)
        assertEquals(5, week.shortfall)
        assertFalse(week.meetsMinimum)
    }

    @Test
    fun `enough songs meet the minimum`() {
        assertTrue(builder.own(AutoPeriod.WEEK, listens(30)).meetsMinimum)
    }

    @Test
    fun `the most listened song comes first, a skip does not count`() {
        val x = track("x")
        val y = track("y")
        val z = track("z")
        val week = builder.own(
            AutoPeriod.WEEK,
            listOf(
                listen(y, now - 3000),
                listen(x, now - 2000),
                listen(x, now - 1000),
                listen(z, now, playedSeconds = 5),
            ),
        )
        assertEquals(listOf("x", "y"), week.tracks.map { it.id })
    }

    @Test
    fun `the same song under two ids is one entry`() {
        val week = builder.own(
            AutoPeriod.WEEK,
            listOf(
                listen(Track("1", "Song", listOf("X"), 200), now - 2000),
                listen(Track("2", "Song (feat. Y)", listOf("X"), 200), now - 1000),
            ),
        )
        assertEquals(1, week.tracks.size)
    }

    @Test
    fun `the alternative is songs the user never listened to`() = runBlocking {
        val history = listens(5)
        val fresh = (1..40).map { track("n$it") }
        val source = FakeSource(similar = history.associate { it.track.id to (listOf(it.track) + fresh) })
        val (playlist, recommendation) = AutoPlaylistBuilder(source).alternative(
            AutoPeriod.WEEK, listens = history, history = history, nowMillis = now,
        )

        val heard = history.map { it.track.key }.toSet()
        assertTrue(playlist.tracks.isNotEmpty())
        assertTrue(playlist.tracks.none { it.key in heard })
        assertEquals(AutoVariant.ALTERNATIVE, playlist.variant)
        assertEquals(0, recommendation.failedSources)
    }

    @Test
    fun `the alternative reports a source that fails`() = runBlocking {
        val history = listens(3)
        val source = FakeSource(failFor = history.map { it.track.id }.toSet())
        val (playlist, recommendation) = AutoPlaylistBuilder(source).alternative(
            AutoPeriod.WEEK, listens = history, history = history, nowMillis = now,
        )

        assertTrue(playlist.tracks.isEmpty())
        assertEquals(3, recommendation.failedSources)
        assertEquals(25, playlist.shortfall)
    }
}
