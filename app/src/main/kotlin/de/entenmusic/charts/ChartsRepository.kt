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

/** The countries of the free charts, with the code of the feed. */
enum class ChartCountry(val code: String, val label: String) {
    DE("de", "Deutschland"),
    AT("at", "Österreich"),
    CH("ch", "Schweiz"),
    US("us", "USA"),
    GB("gb", "Großbritannien"),
    FR("fr", "Frankreich"),
    ES("es", "Spanien"),
    IT("it", "Italien"),
    NL("nl", "Niederlande"),
}

/**
 * The top 50 songs of a country from Apple's free chart feed, which needs no account and no key.
 * It is a chart of the most played songs of that store, not of YouTube Music: the songs are looked
 * up on YouTube Music when they are played.
 */
class ChartsRepository(private val http: OkHttpClient) {

    /** @throws IOException when the feed can't be reached or does not answer with a chart */
    suspend fun top(country: ChartCountry): List<ChartEntry> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(urlOf(country)).build()
        val text = http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.body.string()
        }
        ChartsParser.parse(text).ifEmpty { throw IOException("The feed has no chart") }
    }

    internal fun urlOf(country: ChartCountry) =
        "https://rss.applemarketingtools.com/api/v2/${country.code}/music/most-played/50/songs.json"
}
