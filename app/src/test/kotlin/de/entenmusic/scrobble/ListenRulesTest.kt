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
package de.entenmusic.scrobble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenRulesTest {

    @Test
    fun `half of a song counts`() {
        assertTrue(ListenRules.counts(100, 200))
        assertFalse(ListenRules.counts(99, 200))
    }

    @Test
    fun `a long song counts after four minutes`() {
        assertTrue(ListenRules.counts(240, 900))
        assertFalse(ListenRules.counts(239, 900))
    }

    @Test
    fun `a very short song never counts`() {
        assertFalse(ListenRules.counts(20, 25))
    }

    @Test
    fun `an unknown length needs a minute`() {
        assertTrue(ListenRules.counts(60, null))
        assertFalse(ListenRules.counts(59, null))
    }

    @Test
    fun `several listens are an import, one is single`() {
        val one = ListenRules.listen("T", "A", null, 1, 200)
        assertTrue(ListenRules.body(listOf(one)).contains("\"single\""))
        assertTrue(ListenRules.body(listOf(one, one)).contains("\"import\""))
        assertEquals(true, ListenRules.body(listOf(one)).contains("\"duration_ms\":200000"))
    }
}
