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
package de.entenmusic.charts

import okhttp3.OkHttpClient
import org.junit.Test
import org.junit.Assert.assertEquals

class ChartsRepositoryTest {

    private val repository = ChartsRepository(OkHttpClient())

    @Test
    fun songChartsAreTheTop100OfTheFourCountries() {
        assertEquals(
            listOf("de", "at", "ch", "us"),
            ChartList.entries.filter { !it.albums && it.genre == null }.map { it.code },
        )
        assertEquals(
            "https://rss.marketingtools.apple.com/api/v2/at/music/most-played/100/songs.json",
            repository.urlOf(ChartList.AT),
        )
    }

    @Test
    fun theAlbumChartIsTheTop50OfGermany() {
        assertEquals(
            "https://rss.marketingtools.apple.com/api/v2/de/music/most-played/50/albums.json",
            repository.urlOf(ChartList.ALBUMS_DE),
        )
    }

    @Test
    fun `countries get their flag and every genre its own symbol`() {
        assertEquals("\uD83C\uDDE9\uD83C\uDDEA", ChartList.DE.symbol)
        val genres = ChartList.entries.filter { it.genre != null }.map { it.symbol }
        assertEquals(genres.size, genres.distinct().size)
        assertEquals(ChartList.DE.symbol, ChartList.ALBUMS_DE.symbol)
    }
}
