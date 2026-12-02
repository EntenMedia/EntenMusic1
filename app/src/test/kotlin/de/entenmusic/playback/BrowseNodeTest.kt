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
import org.junit.Test

class BrowseNodeTest {

    @Test
    fun `every node is read back from its id`() {
        listOf(
            BrowseNode.Root,
            BrowseNode.Playlists,
            BrowseNode.Recent,
            BrowseNode.Playlist(42),
            BrowseNode.Song(7, "abc"),
            BrowseNode.Song(null, "xyz"),
        ).forEach { assertEquals(it, BrowseNode.parse(it.id)) }
    }

    @Test
    fun `a song id may hold slashes`() {
        assertEquals(BrowseNode.Song(3, "a/b"), BrowseNode.parse(BrowseNode.Song(3, "a/b").id))
    }

    @Test
    fun `ids that are none of the nodes are not read`() {
        listOf("", "nope", "playlist/x", "song/", "song/5", "song/x/abc", "song//abc")
            .forEach { assertNull(it, BrowseNode.parse(it)) }
    }
}
