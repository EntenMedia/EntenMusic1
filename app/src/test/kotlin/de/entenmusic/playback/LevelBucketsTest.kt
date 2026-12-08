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
package de.entenmusic.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelBucketsTest {
    @Test
    fun `values of one bucket are averaged and the last bucket is handed over by finish`() {
        val got = mutableListOf<Pair<Long, Float>>()
        val buckets = LevelBuckets(100) { start, level -> got += start to level }
        // 0..99 ms: values 0.6 and 0.8, effective level sqrt(0.5)
        buckets.add(10, 0.72, 2)
        buckets.add(60, 1.28, 2)
        // 100..199 ms: a single value of 0.5
        buckets.add(120, 0.25, 1)
        assertEquals(1, got.size)
        assertEquals(0L, got[0].first)
        assertEquals(kotlin.math.sqrt(0.5).toFloat(), got[0].second, 0.0001f)
        buckets.finish()
        assertEquals(listOf(0L, 100L), got.map { it.first })
        assertEquals(0.5f, got[1].second, 0.0001f)
    }

    @Test
    fun `finish without anything hands nothing over`() {
        val got = mutableListOf<Long>()
        LevelBuckets(100) { start, _ -> got += start }.finish()
        assertEquals(emptyList<Long>(), got)
    }
}
