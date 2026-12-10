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

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class MusicLinksTest {

    @Test
    fun songLink() {
        assertEquals(
            MusicLink.Song("dQw4w9WgXcQ"),
            MusicLinks.parse("https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc"),
        )
    }

    @Test
    fun playlistAndAlbumLinks() {
        assertEquals(
            MusicLink.Playlist("PLabcdefghijk"),
            MusicLinks.parse("https://music.youtube.com/playlist?list=PLabcdefghijk"),
        )
        assertEquals(
            MusicLink.Album("MPREb_abc123XYZ"),
            MusicLinks.parse("https://music.youtube.com/browse/MPREb_abc123XYZ"),
        )
    }

    @Test
    fun otherHostsAndSchemesAreRefused() {
        assertNull(MusicLinks.parse("http://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(MusicLinks.parse("https://evil.example/watch?v=dQw4w9WgXcQ"))
        assertNull(MusicLinks.parse("https://music.youtube.com.evil.example/watch?v=dQw4w9WgXcQ"))
        assertNull(MusicLinks.parse("https://user@music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertNull(MusicLinks.parse("https://music.youtube.com:8443/watch?v=dQw4w9WgXcQ"))
        assertNull(MusicLinks.parse("javascript:alert(1)"))
        assertNull(MusicLinks.parse(null))
    }

    @Test
    fun badIdsAreRefused() {
        assertNull(MusicLinks.parse("https://music.youtube.com/watch?v=short"))
        assertNull(MusicLinks.parse("https://music.youtube.com/watch?v=dQw4w9WgXcQ%27%3B"))
        assertNull(MusicLinks.parse("https://music.youtube.com/watch"))
        assertNull(MusicLinks.parse("https://music.youtube.com/browse/UC12345"))
        assertNull(MusicLinks.parse("https://music.youtube.com/unknown"))
    }
}
