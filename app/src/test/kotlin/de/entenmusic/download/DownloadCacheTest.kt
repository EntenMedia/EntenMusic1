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
package de.entenmusic.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadCacheTest {

    @Test
    fun `the key of a song leads back to its id`() {
        assertEquals("dQw4w9WgXcQ", songIdOfKey(downloadKey("dQw4w9WgXcQ")))
    }

    @Test
    fun `a key of anything else belongs to no song`() {
        assertNull(songIdOfKey("https://example.org/x"))
        assertNull(songIdOfKey(downloadKey("")))
    }
}
