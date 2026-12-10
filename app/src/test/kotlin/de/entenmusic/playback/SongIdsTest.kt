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
import me.knighthat.kreate3.model.Origin

class SongIdsTest {

    @Test
    fun theSourceComesFromTheId() {
        assertEquals(Origin.YOUTUBE, SongIds.originOf("dQw4w9WgXcQ"))
        assertEquals(Origin.OPEN_SUBSONIC, SongIds.originOf(SongIds.forServer("42")))
        assertEquals(Origin.LOCAL, SongIds.originOf("file:abc"))
        assertTrue(SongIds.isYouTube("dQw4w9WgXcQ"))
    }

    @Test
    fun serverIdsAreTakenApart() {
        assertEquals("42", SongIds.serverIdOf("sub:42"))
        assertNull(SongIds.serverIdOf("sub:"))
        assertNull(SongIds.serverIdOf("dQw4w9WgXcQ"))
    }
}
