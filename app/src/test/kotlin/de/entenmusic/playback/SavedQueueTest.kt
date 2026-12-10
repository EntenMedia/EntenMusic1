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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedQueueTest {

    private fun song(n: Int) = SavedSong("id$n", "entenmusic://youtube/id$n", null, "Titel $n", "Künstler", null)

    @Test
    fun `a queue survives writing and reading`() {
        val queue = SavedQueue(
            songs = listOf(song(1), song(2).copy(mimeType = "application/x-mpegURL", artwork = "https://x/y.jpg")),
            index = 1,
            positionMs = 42_000,
            shuffle = true,
        )
        assertEquals(queue, SavedQueueCodec.decode(SavedQueueCodec.encode(queue)))
    }

    @Test
    fun `text that is not a queue gives none`() {
        assertNull(SavedQueueCodec.decode(""))
        assertNull(SavedQueueCodec.decode("{"))
        assertNull(SavedQueueCodec.decode("[1,2]"))
        assertNull(SavedQueueCodec.decode("""{"version":2,"songs":[{"id":"a","uri":"b"}]}"""))
        assertNull(SavedQueueCodec.decode("""{"version":1,"songs":[]}"""))
    }

    @Test
    fun `songs without an id or an address are dropped and the index is kept inside`() {
        val text = """{"version":1,"index":9,"position":-5,"songs":[
            {"id":"","uri":"x"},{"id":"a"},{"id":"b","uri":"u"}]}"""
        val queue = SavedQueueCodec.decode(text)!!
        assertEquals(listOf("b"), queue.songs.map { it.id })
        assertEquals(0, queue.index)
        assertEquals(0L, queue.positionMs)
    }

    @Test
    fun `a long queue is cut around the current song`() {
        val songs = (0 until 1000).map { song(it) }
        val queue = SavedQueueCodec.trimmed(songs, 900, 5, false)!!
        assertEquals(SavedQueue.MAX_SONGS, queue.songs.size)
        assertEquals("id900", queue.songs[queue.index].id)
        assertTrue(queue.songs.last().id == "id999")
    }

    @Test
    fun `an empty queue is not kept`() {
        assertNull(SavedQueueCodec.trimmed(emptyList(), 0, 0, false))
    }
}
