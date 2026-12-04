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
package de.entenmusic.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationListParserTest {

    @Test
    fun `an m3u with names is read`() {
        val text = """
            #EXTM3U
            #EXTINF:-1,Radio Eins
            http://stream.example.org/eins.mp3
            #EXTINF:-1 tvg-id="x",Zwei
            https://stream.example.org/zwei.aac
        """.trimIndent()

        assertEquals(
            listOf(
                ParsedStation("Radio Eins", "http://stream.example.org/eins.mp3"),
                ParsedStation("Zwei", "https://stream.example.org/zwei.aac"),
            ),
            StationListParser.parse(text)
        )
    }

    @Test
    fun `bare addresses are named after their host`() {
        assertEquals(
            listOf(ParsedStation("a.example.org", "http://a.example.org/live")),
            StationListParser.parse("http://a.example.org/live\n")
        )
    }

    @Test
    fun `a name belongs to the next address only`() {
        val text = "#EXTINF:-1,Eins\nftp://x.example.org/a\nhttp://b.example.org/b"
        assertEquals(
            listOf(ParsedStation("b.example.org", "http://b.example.org/b")),
            StationListParser.parse(text)
        )
    }

    @Test
    fun `only web addresses are taken`() {
        val text = "file:///sdcard/a.mp3\n/storage/b.mp3\nrtmp://x.example.org/c\nhttps://ok.example.org/d"
        assertEquals(listOf("https://ok.example.org/d"), StationListParser.parse(text).map { it.url })
    }

    @Test
    fun `an address that comes twice is kept once`() {
        val text = "#EXTINF:-1,A\nhttp://x.example.org/s\n#EXTINF:-1,B\nhttp://x.example.org/s"
        assertEquals(listOf("A"), StationListParser.parse(text).map { it.name })
    }

    @Test
    fun `a pls is read in the order of its numbers`() {
        val text = """
            [playlist]
            File2=http://b.example.org/2
            Title2=Zwei
            File1=http://a.example.org/1
            Title1=Eins
            NumberOfEntries=2
        """.trimIndent()

        assertEquals(
            listOf(
                ParsedStation("Eins", "http://a.example.org/1"),
                ParsedStation("Zwei", "http://b.example.org/2"),
            ),
            StationListParser.parse(text)
        )
    }

    @Test
    fun `text that is no list gives nothing`() {
        assertTrue(StationListParser.parse("").isEmpty())
        assertTrue(StationListParser.parse("<html>not a list</html>").isEmpty())
    }

    @Test
    fun `web addresses are told from others`() {
        assertTrue(StationListParser.isWebAddress("https://a.example.org/x"))
        assertFalse(StationListParser.isWebAddress("a.example.org"))
        assertFalse(StationListParser.isWebAddress("http://"))
        assertFalse(StationListParser.isWebAddress("javascript:alert(1)"))
    }

    @Test
    fun `an hls playlist is a stream and no station list`() {
        val master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=128000\nhttps://a.example.org/low.m3u8\n"
        val media = "#EXTM3U\n#EXT-X-TARGETDURATION:10\n#EXT-X-MEDIA-SEQUENCE:5\n#EXTINF:10,\nseg5.aac\n"

        assertTrue(StationListParser.isHlsPlaylist(master))
        assertTrue(StationListParser.isHlsPlaylist(media))
    }

    @Test
    fun `a station list is no hls playlist`() {
        assertFalse(StationListParser.isHlsPlaylist("#EXTM3U\n#EXTINF:-1,Eins\nhttp://a.example.org/eins\n"))
        assertFalse(StationListParser.isHlsPlaylist(""))
    }

    @Test
    fun `an hls address is known by its name, a query does not matter`() {
        assertTrue(StationListParser.isHlsAddress("https://a.example.org/live/index.m3u8"))
        assertTrue(StationListParser.isHlsAddress("https://a.example.org/live/INDEX.M3U8?token=abc"))
        assertFalse(StationListParser.isHlsAddress("https://a.example.org/live.mp3"))
        assertFalse(StationListParser.isHlsAddress("https://a.example.org/stream?x=.m3u8"))
        assertFalse(StationListParser.isHlsAddress("not an address"))
    }
}
