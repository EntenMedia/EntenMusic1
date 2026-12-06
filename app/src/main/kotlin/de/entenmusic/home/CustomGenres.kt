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
package de.entenmusic.home

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What adding a genre of the user's own came to. */
enum class AddGenreResult { ADDED, EMPTY, TOO_LONG, EXISTS, NOT_FOUND, UNREACHABLE }

/**
 * The genres and moods the user added in the settings, kept on the device. They are listed after
 * the genres of the app on the home screen and searched like those, by "<name> Playlist" unless
 * the user gave a search text of their own.
 */
class CustomGenres(context: Context) {

    private val store = context.getSharedPreferences("custom_genres", Context.MODE_PRIVATE)

    private val _genres = MutableStateFlow(decode(store.getString(KEY, null)))
    val genres: StateFlow<List<HomeGenre>> = _genres.asStateFlow()

    /** `null` when [name] can be added, else why not. Nothing is asked of YouTube Music here. */
    fun validate(name: String): AddGenreResult? {
        val label = name.trim().replace(SEPARATORS, " ")
        if (label.isEmpty()) return AddGenreResult.EMPTY
        if (label.length > MAX_LENGTH) return AddGenreResult.TOO_LONG
        val known = HomeGenres.ALL + _genres.value
        if (known.any { it.label.equals(label, ignoreCase = true) }) return AddGenreResult.EXISTS
        return null
    }

    /** Adds the genre, [validate] first; whether YouTube Music knows it is for [GenreCheck] to say before. */
    @Synchronized
    fun add(name: String, query: String = ""): AddGenreResult {
        validate(name)?.let { return it }
        val label = name.trim().replace(SEPARATORS, " ")
        val text = query.trim().replace(SEPARATORS, " ").ifEmpty { "$label Playlist" }
        val next = _genres.value + HomeGenre(label, text, HomeGenres.colorAt(HomeGenres.GENRES.size + _genres.value.size))
        save(next)
        return AddGenreResult.ADDED
    }

    @Synchronized
    fun remove(genre: HomeGenre) {
        save(_genres.value.filterNot { it.label == genre.label })
    }

    private fun save(next: List<HomeGenre>) {
        store.edit { putString(KEY, next.joinToString(LINE) { it.label + FIELD + it.query }) }
        _genres.value = next.mapIndexed { index, genre ->
            genre.copy(color = HomeGenres.colorAt(HomeGenres.GENRES.size + index))
        }
    }

    private companion object {
        const val KEY = "genres"
        const val LINE = "\n"
        const val FIELD = "\t"
        const val MAX_LENGTH = 40
        val SEPARATORS = Regex("[\\n\\t]+")

        fun decode(text: String?): List<HomeGenre> =
            text.orEmpty().split(LINE).mapIndexedNotNull { index, line ->
                val parts = line.split(FIELD)
                if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) null
                else HomeGenre(parts[0], parts[1], HomeGenres.colorAt(HomeGenres.GENRES.size + index))
            }
    }
}
