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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserClientTest {

    private val answer = """
        [
          {"stationuuid":"a1","name":" Bayern 3 ","url":"http://x.example/list.pls","url_resolved":"https://streams.example/bayern3",
           "codec":"MP3","bitrate":128,"countrycode":"DE","language":"german","clickcount":900},
          {"stationuuid":"a2","name":"Doppelt","url":"https://streams.example/bayern3","url_resolved":"https://streams.example/bayern3"},
          {"stationuuid":"a3","name":"","url_resolved":"https://streams.example/ohne-namen"},
          {"stationuuid":"a4","name":"Kein Web","url_resolved":"ftp://x.example/stream"},
          {"stationuuid":"a5","name":"Nur url","url":"http://x.example/live","codec":"UNKNOWN","bitrate":0,"countrycode":"AT"}
        ]
    """.trimIndent()

    @Test
    fun `the resolved address is used and a name is trimmed`() {
        val first = RadioBrowserClient.parse(answer).first()

        assertEquals("Bayern 3", first.name)
        assertEquals("https://streams.example/bayern3", first.url)
        assertEquals("MP3", first.codec)
        assertEquals(128, first.bitrate)
        assertEquals(900, first.clicks)
    }

    @Test
    fun `entries without a name or a web address are left out, a shared stream is listed once`() {
        val urls = RadioBrowserClient.parse(answer).map { it.url }

        assertEquals(listOf("https://streams.example/bayern3", "http://x.example/live"), urls)
    }

    @Test
    fun `an unknown codec is no codec`() {
        assertNull(RadioBrowserClient.parse(answer).last().codec)
    }

    @Test
    fun `an answer that is no list gives no stations`() {
        assertTrue(RadioBrowserClient.parse("{}").isEmpty())
        assertTrue(RadioBrowserClient.parse("kaputt").isEmpty())
    }

    private fun station(language: String?) =
        FoundStation("x", "x", "https://x.example/s", null, 0, "CH", language, 0)

    @Test
    fun `german speaking stations and ones without a language stay, french and italian go`() {
        assertTrue(RadioBrowserClient.speaksGerman(station("german")))
        assertTrue(RadioBrowserClient.speaksGerman(station("Swiss German,german")))
        assertTrue(RadioBrowserClient.speaksGerman(station(null)))
        assertFalse(RadioBrowserClient.speaksGerman(station("french")))
        assertFalse(RadioBrowserClient.speaksGerman(station("italian")))
    }

    @Test
    fun `the search url names the country, the genre and the order`() {
        val url = RadioBrowserClient.searchUrl("de1.api.radio-browser.info", " Rock ", "at", " Rock ", 60)

        assertEquals("Rock", url.queryParameter("name"))
        assertEquals("AT", url.queryParameter("countrycode"))
        assertEquals("rock", url.queryParameter("tag"))
        assertEquals("true", url.queryParameter("hidebroken"))
        assertEquals("clickcount", url.queryParameter("order"))
        assertEquals("60", url.queryParameter("limit"))
    }

    @Test
    fun `a blank search leaves name and genre out`() {
        val url = RadioBrowserClient.searchUrl("de1.api.radio-browser.info", "  ", "DE", null, 10)

        assertNull(url.queryParameter("name"))
        assertNull(url.queryParameter("tag"))
    }

    private fun station(name: String) = FoundStation("id-$name", name, "https://x/$name", null, 0, "DE", null, 0)

    @Test
    fun `stations are listed A to Z, umlauts next to their vowel`() {
        val sorted = RadioBrowserClient.alphabetical(
            listOf("Zett", "Ärzte FM", "antenne", "Bayern 3", "1Live").map(::station),
        ).map { it.name }
        assertEquals(listOf("1Live", "antenne", "Ärzte FM", "Bayern 3", "Zett"), sorted)
    }

    @Test
    fun `a station is listed under the letter its name starts with`() {
        assertEquals('A', RadioBrowserClient.letterOf("antenne"))
        assertEquals('A', RadioBrowserClient.letterOf("Ärzte FM"))
        assertEquals('#', RadioBrowserClient.letterOf("1Live"))
        assertEquals('#', RadioBrowserClient.letterOf("  "))
    }
}
