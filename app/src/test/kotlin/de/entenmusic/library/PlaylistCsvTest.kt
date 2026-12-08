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

import me.knighthat.kreate3.database.model.Song
import me.knighthat.kreate3.model.Origin
import org.junit.Test
import org.junit.Assert.assertEquals
import kotlin.time.Duration.Companion.seconds

class PlaylistCsvTest {
    private fun entry(id: String, name: String?, artists: List<String>, origin: Origin = Origin.YOUTUBE, length: Int? = 185) =
        PlaylistEntry(Song(id = id, origin = origin, name = name, duration = length?.seconds), artists)

    @Test
    fun `header and one line per song`() {
        val csv = playlistCsv(listOf(entry("abc", "Lied", listOf("A", "B"))))
        assertEquals(
            "Nr,Titel,Interpreten,Dauer,Video-ID,Link\r\n" +
                "1,Lied,\"A, B\",3:05,abc,https://music.youtube.com/watch?v=abc\r\n",
            csv,
        )
    }

    @Test
    fun `quotes and commas are escaped`() {
        val csv = playlistCsv(listOf(entry("x", "Say \"Hi\", now", emptyList(), length = null)))
        assertEquals("1,\"Say \"\"Hi\"\", now\",,,x,https://music.youtube.com/watch?v=x", csv.lines()[1])
    }

    @Test
    fun `formula starts are neutralised`() {
        val csv = playlistCsv(listOf(entry("x", "=SUM(A1)", listOf("-evil"))))
        assertEquals("1,'=SUM(A1),'-evil,3:05,x,https://music.youtube.com/watch?v=x", csv.lines()[1])
    }

    @Test
    fun `local song has no id or link`() {
        val csv = playlistCsv(listOf(entry("content://1", "Lokal", listOf("Ich"), Origin.LOCAL)))
        assertEquals("1,Lokal,Ich,3:05,,", csv.lines()[1])
    }

    @Test
    fun `file name is cleaned`() {
        assertEquals("Ente_ Woche 49 · 2026.csv", playlistCsvName("Ente: Woche 49 · 2026"))
        assertEquals("Playlist.csv", playlistCsvName("  "))
    }
}
