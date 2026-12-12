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
package de.entenmusic.library

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartRulesTest {

    private fun play(id: String, at: Long) = PlayEntry(id, at)

    @Test
    fun `most played counts only the period and ranks by count`() {
        val plays = listOf(play("a", 10), play("b", 20), play("b", 30), play("c", 5), play("a", 40), play("b", 50))
        assertEquals(listOf("b", "a"), SmartRules.mostPlayed(plays, sinceMillis = 10, limit = 10))
    }

    @Test
    fun `equal counts put the one heard last first`() {
        val plays = listOf(play("a", 10), play("b", 20))
        assertEquals(listOf("b", "a"), SmartRules.mostPlayed(plays, 0, 10))
    }

    @Test
    fun `recent lists each song once, latest first`() {
        val plays = listOf(play("a", 10), play("b", 20), play("a", 30))
        assertEquals(listOf("a", "b"), SmartRules.recent(plays, 10))
        assertEquals(listOf("a"), SmartRules.recent(plays, 1))
    }

    @Test
    fun `forgotten favorites are the ones not heard lately`() {
        val plays = listOf(play("a", 100), play("b", 5))
        assertEquals(listOf("b", "c"), SmartRules.forgotten(listOf("a", "b", "c"), plays, sinceMillis = 50))
    }
}
