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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * The charts on offer: the top 100 songs of Germany, Austria, Switzerland and more countries, and the
 * top 50 albums of Germany, Austria, Switzerland, the USA and Great Britain. [count] and [albums] make up the feed's address.
 */
enum class ChartList(val code: String, val label: String, val albums: Boolean, val count: Int) {
    DE("de", "Deutschland", false, 100),
    AT("at", "Österreich", false, 100),
    CH("ch", "Schweiz", false, 100),
    US("us", "USA", false, 100),
    GB("gb", "Großbritannien", false, 100),
    FR("fr", "Frankreich", false, 100),
    IT("it", "Italien", false, 100),
    ES("es", "Spanien", false, 100),
    NL("nl", "Niederlande", false, 100),
    BE("be", "Belgien", false, 100),
    PL("pl", "Polen", false, 100),
    SE("se", "Schweden", false, 100),
    NO("no", "Norwegen", false, 100),
    DK("dk", "Dänemark", false, 100),
    FI("fi", "Finnland", false, 100),
    IE("ie", "Irland", false, 100),
    CA("ca", "Kanada", false, 100),
    AU("au", "Australien", false, 100),
    BR("br", "Brasilien", false, 100),
    MX("mx", "Mexiko", false, 100),
    JP("jp", "Japan", false, 100),
    ALBUMS_DE("de", "Alben Deutschland", true, 50),
    ALBUMS_AT("at", "Alben Österreich", true, 50),
    ALBUMS_CH("ch", "Alben Schweiz", true, 50),
    ALBUMS_US("us", "Alben USA", true, 50),
    ALBUMS_GB("gb", "Alben Großbritannien", true, 50),
}

/**
 * A chart from Apple's free chart feed, which needs no account and no key. It is a chart of the
 * most played of that store, not of YouTube Music: songs are looked up on YouTube Music when they
 * are played. Albums are only listed, there is no way yet to play an album from the list.
 */
class ChartsRepository(private val http: OkHttpClient) {

    /** @throws IOException when the feed can't be reached or does not answer with a chart */
    suspend fun top(list: ChartList): List<ChartEntry> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(urlOf(list)).build()
        val text = http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body.string()
        }
        ChartsParser.parse(text).ifEmpty { throw IOException("The feed has no chart") }
    }

    internal fun urlOf(list: ChartList): String {
        val kind = if (list.albums) "albums" else "songs"
        return "https://rss.marketingtools.apple.com/api/v2/${list.code}/music/most-played/${list.count}/$kind.json"
    }
}
