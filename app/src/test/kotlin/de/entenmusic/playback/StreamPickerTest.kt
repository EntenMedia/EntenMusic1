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
package de.entenmusic.playback

import me.knighthat.kreate3.provider.youtube.YouTubeStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class StreamPickerTest {

    private class Asked(val songId: String, val refused: Set<String>)

    private val asked = mutableListOf<Asked>()
    private var now = Instant.fromEpochSeconds(1_000_000)
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private fun stream(
        client: String = "A",
        expiresAt: Instant? = now + 60.minutes,
        rangeSize: Long? = null,
    ) = YouTubeStream(
        url = "https://example.org/$client",
        headers = emptyMap(),
        mimeType = null,
        bitrate = null,
        contentLength = null,
        loudnessDb = null,
        expiresAt = expiresAt,
        rangeSize = rangeSize,
        client = client,
        itag = 251,
    )

    private fun picker(vararg answers: YouTubeStream?): StreamPicker {
        val queue = ArrayDeque(answers.toList())
        return StreamPicker(
            ask = { songId, refused ->
                asked += Asked(songId, refused)
                queue.removeFirstOrNull()
            },
            clock = clock,
        )
    }

    @Test
    fun `a fresh stream is used again without a request`() {
        val picker = picker(stream())
        val first = picker.pick("song")
        assertSame(first, picker.pick("song"))
        assertEquals(1, asked.size)
    }

    @Test
    fun `a stream close to its expiry is asked again`() {
        val picker = picker(stream("A", expiresAt = now + 5.minutes), stream("B"))
        picker.pick("song")
        assertEquals("B", picker.pick("song").client)
        assertEquals(2, asked.size)
    }

    @Test
    fun `a stream that does not expire is kept`() {
        val picker = picker(stream(expiresAt = null))
        picker.pick("song")
        now += 1000.minutes
        picker.pick("song")
        assertEquals(1, asked.size)
    }

    @Test
    fun `a client that answers in parts is skipped`() {
        val picker = picker(stream("PARTS", rangeSize = 1_000_000), stream("WHOLE"))
        assertEquals("WHOLE", picker.pick("song").client)
        assertEquals(setOf("PARTS"), asked.last().refused)
    }

    @Test
    fun `songs are told apart`() {
        val picker = picker(stream("A"), stream("B"))
        assertEquals("A", picker.pick("one").client)
        assertEquals("B", picker.pick("two").client)
    }

    @Test
    fun `a refused client is left out of the next request`() {
        val picker = picker(stream("A"), stream("B"))
        picker.pick("song")
        picker.refuse("song")
        assertEquals("B", picker.pick("song").client)
        assertEquals(setOf("A"), asked.last().refused)
    }

    @Test
    fun `a client refused for two songs is left out for the next one`() {
        val picker = picker(stream("A"), stream("B"), stream("A"), stream("B"), stream("C"))
        picker.pick("one")
        picker.refuse("one")
        picker.pick("one")
        picker.pick("two")
        picker.refuse("two")
        picker.pick("two")
        assertEquals("C", picker.pick("three").client)
        assertEquals(setOf("A"), asked.last().refused)
    }

    @Test
    fun `a client that is left out is asked again when nothing else answers`() {
        val picker = picker(stream("A"), stream("B"), stream("A"), stream("B"), null, stream("A"))
        picker.pick("one")
        picker.refuse("one")
        picker.pick("one")
        picker.pick("two")
        picker.refuse("two")
        picker.pick("two")
        assertEquals("A", picker.pick("three").client)
        assertTrue(asked.last().refused.isEmpty())
    }

    @Test
    fun `refusing a song nothing is known of changes nothing`() {
        val picker = picker(stream("A"))
        picker.refuse("unknown")
        assertEquals("A", picker.pick("unknown").client)
        assertTrue(asked.single().refused.isEmpty())
    }

    @Test(expected = SongUnavailableException::class)
    fun `no stream means the song is unavailable`() {
        picker(null).pick("song")
    }

    @Test
    fun `an unavailable song is asked again with every client next time`() {
        val picker = picker(stream("A", rangeSize = 1), stream("A", rangeSize = 1), null, stream("B"))
        runCatching { picker.pick("song") }
        assertEquals("B", picker.pick("song").client)
        assertTrue(asked.last().refused.isEmpty())
    }

    @Test(expected = SongUnavailableException::class)
    fun `giving up after clients that all answer in parts`() {
        picker(
            stream("A", rangeSize = 1), stream("B", rangeSize = 1),
            stream("C", rangeSize = 1), stream("D", rangeSize = 1),
        ).pick("song")
    }
}
