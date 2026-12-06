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


package de.entenmusic.importing

import de.entenmusic.ai.WantedTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistFileParserTest {

    @Test
    fun `the data export of Spotify is read`() {
        val text = """
            {"playlists":[
              {"name":"Sommer","lastModifiedDate":"2026-01-01","items":[
                {"track":{"trackName":"Eins","artistName":"A","albumName":"X","trackUri":"spotify:track:1"},"episode":null,"localTrack":null},
                {"track":null,"localTrack":{"uri":"file"}},
                {"track":{"trackName":"Zwei","artistName":"B"}}
              ]},
              {"name":"Leer","items":[]}
            ]}
        """.trimIndent()

        assertEquals(
            listOf(ImportedPlaylist("Sommer", listOf(WantedTrack("Eins", listOf("A")), WantedTrack("Zwei", listOf("B"))))),
            PlaylistFileParser.parse(text, "Playlist1.json")
        )
    }

    @Test
    fun `the web API answer is read with artists and length`() {
        val text = """
            {"name":"Mix","tracks":{"items":[
              {"track":{"name":"Song","duration_ms":200500,"artists":[{"name":"A"},{"name":"B"}]}}
            ]}}
        """.trimIndent()

        assertEquals(
            listOf(ImportedPlaylist("Mix", listOf(WantedTrack("Song", listOf("A", "B"), 200)))),
            PlaylistFileParser.parse(text, "mix.json")
        )
    }

    @Test
    fun `an Exportify csv is read, quotes and artists included`() {
        val text = "Track URI,Track Name,Album Name,Artist Name(s),Duration (ms)\n" +
                "spotify:track:1,\"Hello, World\",Alb,A;B,181000\n" +
                "spotify:track:2,Zwei,Alb,\"C\",90500\n"

        assertEquals(
            listOf(
                ImportedPlaylist(
                    "Lieblinge",
                    listOf(
                        WantedTrack("Hello, World", listOf("A", "B"), 181),
                        WantedTrack("Zwei", listOf("C"), 90),
                    )
                )
            ),
            PlaylistFileParser.parse(text, "Lieblinge.csv")
        )
    }

    @Test
    fun `a semicolon csv is read, its artists are split at commas`() {
        val text = "title;artist\nSong;A, B\n"
        assertEquals(
            listOf(ImportedPlaylist("l", listOf(WantedTrack("Song", listOf("A", "B"))))),
            PlaylistFileParser.parse(text, "l.csv")
        )
    }

    @Test
    fun `a quote and a line break inside quotes stay in the field`() {
        val rows = PlaylistFileParser.readCsv("a,b\n\"x \"\"y\"\"\nz\",2\n", ',')
        assertEquals(listOf(listOf("a", "b"), listOf("x \"y\"\nz", "2")), rows)
    }

    @Test
    fun `a list without a heading takes title and artist from the first two columns`() {
        val lists = PlaylistFileParser.parse("just,some\ncolumns,here", "a.csv")
        assertEquals(listOf("just", "columns"), lists.single().tracks.map { it.title })
    }

    @Test
    fun `files that are no playlists give nothing`() {
        assertTrue(PlaylistFileParser.parse("", "a.csv").isEmpty())
        assertTrue(PlaylistFileParser.parse("{not json", "a.json").isEmpty())
        assertTrue(PlaylistFileParser.parse("just\ncolumns", "a.csv").isEmpty())
        assertTrue(PlaylistFileParser.parse("""{"playlists":"x"}""", "a.json").isEmpty())
    }
}
