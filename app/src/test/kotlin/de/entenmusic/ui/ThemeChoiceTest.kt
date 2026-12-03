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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeChoiceTest {

    @Test
    fun aSavedNameComesBack() {
        ThemeChoice.entries.forEach { assertEquals(it, ThemeChoice.fromName(it.name)) }
    }

    @Test
    fun anUnknownOrMissingNameIsTheDefault() {
        assertEquals(ThemeChoice.DEFAULT, ThemeChoice.fromName(null))
        assertEquals(ThemeChoice.DEFAULT, ThemeChoice.fromName("PURPLE"))
        assertEquals(ThemeChoice.DARK, ThemeChoice.DEFAULT)
    }

    @Test
    fun onlyLightIsLight() {
        assertEquals(listOf(ThemeChoice.LIGHT), ThemeChoice.entries.filter { it.isLight })
        assertTrue(!ThemeChoice.OLED.isLight)
    }
}
