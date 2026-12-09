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
 * The charts on offer: the top 100 songs of Germany, Austria, Switzerland and the USA, the top 50
 * albums of Germany and the top songs of some genres in Germany ([genre] is Apple's genre number).
 * [count] and [albums] make up the feed's address.
 */
enum class ChartList(
    val code: String,
    val label: String,
    val albums: Boolean,
    val count: Int,
    val genre: Int? = null,
) {
    DE("de", "Deutschland", false, 100),
    AT("at", "Österreich", false, 100),
    CH("ch", "Schweiz", false, 100),
    US("us", "USA", false, 100),
    ALBUMS_DE("de", "Alben Deutschland", true, 50),
    POP("de", "Pop", false, 50, 14),
    ROCK("de", "Rock", false, 50, 21),
    HIPHOP("de", "Hip-Hop/Rap", false, 50, 18),
    DANCE("de", "Dance", false, 50, 17),
    ELECTRONIC("de", "Elektronik", false, 50, 7),
    METAL("de", "Metal", false, 50, 1153),
    INDIE("de", "Indie", false, 50, 20),
    RNB("de", "R&B/Soul", false, 50, 15),
    COUNTRY("de", "Country", false, 50, 6),
    JAZZ("de", "Jazz", false, 50, 11),
    CLASSICAL("de", "Klassik", false, 50, 5),
    REGGAE("de", "Reggae", false, 50, 24);

    /**
     * The picture in front of the name: the flag of the country, for a genre a symbol that fits it
     * (emojis, so the app needs no pictures for them).
     */
    val symbol: String
        get() = when (this) {
            POP -> "\uD83C\uDFA4"
            ROCK -> "\uD83C\uDFB8"
            HIPHOP -> "\uD83C\uDFA7"
            DANCE -> "\uD83D\uDC83"
            ELECTRONIC -> "\uD83C\uDFB9"
            METAL -> "\uD83E\uDD18"
            INDIE -> "\uD83C\uDFB6"
            RNB -> "\uD83D\uDC9C"
            COUNTRY -> "\uD83E\uDD20"
            JAZZ -> "\uD83C\uDFB7"
            CLASSICAL -> "\uD83C\uDFBB"
            REGGAE -> "\uD83C\uDF34"
            else -> flagOf(code)
        }

    companion object {
        /** The flag emoji of a two-letter country code: two regional indicator letters. */
        fun flagOf(code: String): String =
            code.uppercase().map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
    }
}

/**
 * A chart from Apple's free chart feed, which needs no account and no key. It is a chart of the
 * most played of that store, not of YouTube Music: songs are looked up on YouTube Music when they
 * are played. Albums are only listed, there is no way yet to play an album from the list.
 */
class ChartsRepository(
    private val http: OkHttpClient,
    private val genres: GenreChartFeed = GenreChartFeed(http),
) {

    /** @throws IOException when the feed can't be reached or does not answer with a chart */
    suspend fun top(list: ChartList): List<ChartEntry> {
        val genre = list.genre
        if (genre != null) {
            // The genre feed is older and may not answer: then say so, there is no other source
            return genres.topOf(genre, list.count)?.entries
                ?: throw IOException("Dieses Genre-Chart ist gerade nicht abrufbar (Apples Genre-Feed antwortet nicht oder ist veraltet).")
        }
        return songsOrAlbums(list)
    }

    private suspend fun songsOrAlbums(list: ChartList): List<ChartEntry> = withContext(Dispatchers.IO) {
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
