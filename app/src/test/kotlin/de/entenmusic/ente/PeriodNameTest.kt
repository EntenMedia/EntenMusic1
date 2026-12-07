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
package de.entenmusic.ente

import de.entenmusic.ai.AutoPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodNameTest {

    @Test
    fun `the names the app gives are read back`() {
        assertEquals(AutoPeriod.WEEK to false, PeriodCover.periodOf("Ente: Woche 49 · 2026"))
        assertEquals(AutoPeriod.WEEK to true, PeriodCover.periodOf("Ente: Woche 49 · 2026, Alternative"))
        assertEquals(AutoPeriod.MONTH to false, PeriodCover.periodOf("Ente: Dezember · 2026"))
        assertEquals(AutoPeriod.MONTH to true, PeriodCover.periodOf("Ente: März · 2026, Alternative"))
        assertEquals(AutoPeriod.YEAR to false, PeriodCover.periodOf("Ente: Jahr · 2026"))
    }

    @Test
    fun `other playlists are not best-of playlists`() {
        assertNull(PeriodCover.periodOf("Meine Lieblinge"))
        assertNull(PeriodCover.periodOf("Ente: etwas anderes"))
        assertNull(PeriodCover.periodOf("Woche 49"))
    }
}
