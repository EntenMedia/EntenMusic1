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
package de.entenmusic.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioIdsTest {

    @Test
    fun `a station is told from a song by its id`() {
        assertTrue(RadioIds.isRadio(RadioIds.of("abc")))
        assertFalse(RadioIds.isRadio("dQw4w9WgXcQ"))
        assertFalse(RadioIds.isRadio(null))
    }

    @Test
    fun `the prefix is part of the id`() {
        assertEquals("radio:abc", RadioIds.of("abc"))
    }
}
