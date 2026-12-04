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
package de.entenmusic.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WideLayoutTest {

    @Test
    fun `a phone is narrow, a tablet is wide`() {
        assertFalse(isWide(screenWidthDp = 411, television = false))
        assertFalse(isWide(screenWidthDp = 839, television = false))
        assertTrue(isWide(screenWidthDp = 840, television = false))
        assertTrue(isWide(screenWidthDp = 1280, television = false))
    }

    @Test
    fun `a television is always wide`() {
        assertTrue(isWide(screenWidthDp = 400, television = true))
    }
}
