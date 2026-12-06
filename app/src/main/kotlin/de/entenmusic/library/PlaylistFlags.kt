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

    private companion object {
        const val KEY = "favorites"
    }
}
