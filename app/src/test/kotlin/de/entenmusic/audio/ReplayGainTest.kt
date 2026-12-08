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
package de.entenmusic.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplayGainTest {
    @Test
    fun `usual spellings are read`() {
        assertEquals(-7.2, parseReplayGain("-7.20 dB")!!, 0.0001)
        assertEquals(3.1, parseReplayGain("+3,1 dB")!!, 0.0001)
        assertEquals(-4.0, parseReplayGain("-4")!!, 0.0001)
    }

    @Test
    fun `nonsense gives nothing`() {
        assertNull(parseReplayGain(null))
        assertNull(parseReplayGain("loud"))
        assertNull(parseReplayGain("-999 dB"))
    }
}
