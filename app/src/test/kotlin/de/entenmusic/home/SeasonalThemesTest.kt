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
package de.entenmusic.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalThemesTest {

    @Test
    fun everyMonthHasAtLeastOneTheme() {
        for (month in 1..12) assertTrue("month $month", SeasonalThemes.of(month).isNotEmpty())
    }

    @Test
    fun decemberIsChristmas() {
        assertEquals("Weihnachten", SeasonalThemes.of(12).first().title)
    }

    @Test
    fun anUnknownMonthHasNone() {
        assertTrue(SeasonalThemes.of(13).isEmpty())
    }
}
