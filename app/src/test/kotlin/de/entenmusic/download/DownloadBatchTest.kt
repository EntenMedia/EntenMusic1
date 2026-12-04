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

class DownloadBatchTest {

    @Test
    fun `songs are taken in the order they were added`() {
        val batch = DownloadBatch()
        assertEquals(3, batch.add(listOf("a", "b", "c")))

        assertEquals("a", batch.take())
        batch.finish(true)
        assertEquals("b", batch.take())
    }

    @Test
    fun `a song that waits or loads is not added again`() {
        val batch = DownloadBatch()
        batch.add(listOf("a", "b"))
        batch.take()

        assertEquals(1, batch.add(listOf("a", "b", "c")))
        assertEquals(2, batch.queued)
    }

    @Test
    fun `only one song loads at a time`() {
        val batch = DownloadBatch()
        batch.add(listOf("a", "b"))

        assertEquals("a", batch.take())
        assertNull(batch.take())
    }

    @Test
    fun `done and failed are counted`() {
        val batch = DownloadBatch()
        batch.add(listOf("a", "b"))
        batch.take()
        batch.finish(true)
        batch.take()
        batch.finish(false)

        assertEquals(1, batch.done)
        assertEquals(1, batch.failed)
        assertFalse(batch.busy)
    }

    @Test
    fun `a new round starts the count again`() {
        val batch = DownloadBatch()
        batch.add(listOf("a"))
        batch.take()
        batch.finish(true)

        batch.add(listOf("b"))

        assertEquals(0, batch.done)
        assertTrue(batch.busy)
    }

    @Test
    fun `cancel drops everything without counting a failure`() {
        val batch = DownloadBatch()
        batch.add(listOf("a", "b", "c"))
        batch.take()

        batch.cancel()

        assertFalse(batch.busy)
        assertEquals(0, batch.failed)
        assertNull(batch.take())
    }
}
