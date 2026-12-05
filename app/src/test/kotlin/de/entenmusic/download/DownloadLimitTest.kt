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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadLimitTest {

    @Test
    fun `below the limit songs are loaded, at the limit they are not`() {
        assertFalse(DownloadLimit.reached(1_999, 2_000))
        assertTrue(DownloadLimit.reached(2_000, 2_000))
        assertTrue(DownloadLimit.reached(5_000, 2_000))
    }

    @Test
    fun `no limit never stops`() {
        assertFalse(DownloadLimit.reached(Long.MAX_VALUE, 0))
    }

    @Test
    fun `choices are in gigabytes, the last is no limit`() {
        assertEquals(listOf<Long?>(1, 2, 5, 10, null), DownloadLimit.CHOICES.map(DownloadLimit::gigabytes))
        assertEquals(2L, DownloadLimit.gigabytes(DownloadLimit.DEFAULT))
        assertNull(DownloadLimit.gigabytes(0))
    }
}
