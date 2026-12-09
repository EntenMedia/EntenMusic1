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

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Which playlists the user marked as favorites, kept on the device. */
class PlaylistFlags(context: Context) {

    private val store = context.getSharedPreferences("playlist_flags", Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(
        store.getStringSet(KEY, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
    )
    val favorites: StateFlow<Set<Long>> = _favorites.asStateFlow()

    @Synchronized
    fun toggleFavorite(playlistId: Long) {
        val next = if (playlistId in _favorites.value) _favorites.value - playlistId else _favorites.value + playlistId
        store.edit { putStringSet(KEY, next.map { it.toString() }.toSet()) }
        _favorites.value = next
    }

    private val _categories = MutableStateFlow(
        PlaylistCategories.decode(store.getString(CATEGORIES, null), store.getStringSet(ASSIGNED, null)),
    )
    /** The user's own categories of the playlist overview. */
    val categories: StateFlow<PlaylistCategories> = _categories.asStateFlow()

    /** Changes the categories and keeps them. */
    @Synchronized
    fun editCategories(change: (PlaylistCategories) -> PlaylistCategories) {
        val next = change(_categories.value)
        val (names, assigned) = next.encode()
        store.edit {
            putString(CATEGORIES, names)
            putStringSet(ASSIGNED, assigned)
        }
        _categories.value = next
    }

    // Songs of a playlist that are left out when it plays: "<playlist id>:<song id>"
    private val _skipped = MutableStateFlow(readSkipped())
    val skipped: StateFlow<Map<Long, Set<String>>> = _skipped.asStateFlow()

    private fun readSkipped(): Map<Long, Set<String>> =
        store.getStringSet(SKIPPED, emptySet()).orEmpty()
            .mapNotNull { entry ->
                val id = entry.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
                id to entry.substringAfter(':')
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() }

    /** Marks the song to be left out when the playlist plays, or takes the mark away again. */
    @Synchronized
    fun toggleSkipped(playlistId: Long, songId: String) {
        val current = _skipped.value[playlistId].orEmpty()
        val next = if (songId in current) current - songId else current + songId
        val all = _skipped.value.toMutableMap().apply { if (next.isEmpty()) remove(playlistId) else put(playlistId, next) }
        store.edit { putStringSet(SKIPPED, all.flatMap { (id, songs) -> songs.map { "$id:$it" } }.toSet()) }
        _skipped.value = all
    }

    private companion object {
        const val SKIPPED = "skipped"
        const val CATEGORIES = "categories"
        const val ASSIGNED = "categories_assigned"
        const val KEY = "favorites"
    }
}
