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

class PlaylistSuggesterTest {

    private val empty = TasteProfile.from(emptyList(), 100 * DAY)
    private val p1 = track("p1", artist = "Mine 1")
    private val p2 = track("p2", artist = "Mine 2")
    private val twelve = (1..12).map { track("s$it") }

    @Test
    fun `eight suggestions by default, none from the playlist`() = runBlocking {
        val source = FakeSource(similar = mapOf("p2" to listOf(p1) + twelve))
        val result = PlaylistSuggester(source)
            .suggest(listOf(p1, p2), empty, SimilarityLevel.BALANCED)

        assertEquals(8, result.tracks.size)
        assertFalse(result.tracks.any { it.id == "p1" || it.id == "p2" })
    }

    @Test
    fun `a rejected suggestion is replaced by one not shown yet`() = runBlocking {
        val suggester = PlaylistSuggester(FakeSource(similar = mapOf("p2" to twelve)))
        val first = suggester.suggest(listOf(p1, p2), empty, SimilarityLevel.BALANCED)
        val rejected = first.tracks.first()

        val replacement = suggester.suggest(
            listOf(p1, p2), empty, SimilarityLevel.BALANCED,
            shown = first.tracks.drop(1),
            rejected = setOf(rejected.id),
            count = 1,
        )

        val id = replacement.tracks.single().id
        assertTrue(id !in first.tracks.map { it.id })
    }

    @Test
    fun `a failing source is counted and the rest is used`() = runBlocking {
        val source = FakeSource(
            similar = mapOf("p2" to twelve),
            failFor = setOf("p1"),
        )
        val result = PlaylistSuggester(source)
            .suggest(listOf(p1, p2), empty, SimilarityLevel.BALANCED)

        assertEquals(1, result.failedSources)
        assertTrue(result.tracks.isNotEmpty())
    }

    @Test
    fun `fewer fitting songs than asked for are reported, not filled`() = runBlocking {
        val source = FakeSource(similar = mapOf("p2" to twelve.take(3)))
        val result = PlaylistSuggester(source)
            .suggest(listOf(p1, p2), empty, SimilarityLevel.BALANCED)

        assertEquals(3, result.tracks.size)
        assertEquals(5, result.shortfall)
    }

    @Test
    fun `same artist asks the source for the artist's songs`() = runBlocking {
        val own = listOf(Track("o1", "Own 1", listOf("Band"), 200))
        val source = FakeSource(
            similar = mapOf("p2" to listOf(track("x", artist = "Elsewhere"))),
            byArtist = mapOf("Mine 2" to own),
        )
        val result = PlaylistSuggester(source)
            .suggest(listOf(p1, p2), empty, SimilarityLevel.SAME_ARTIST)

        // Only songs of the artists of the playlist's seeds, "Band" is none of them
        assertTrue(result.tracks.isEmpty())
    }

    @Test
    fun `a duplicate is found by id and as the same song under another id`() {
        val playlist = listOf(Track("1", "Song", listOf("X")))
        assertTrue(isDuplicate(playlist, Track("1", "Anything", listOf("Z"))))
        assertTrue(isDuplicate(playlist, Track("2", "Song (feat. Y)", listOf("X"))))
        assertFalse(isDuplicate(playlist, Track("3", "Other", listOf("X"))))
    }

    @Test
    fun `the duplicate message is the one asked for`() {
        assertEquals("Dieser Song ist bereits in deiner Playlist.", DUPLICATE_MESSAGE)
    }
}
