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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.ai.DUPLICATE_MESSAGE
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import android.net.Uri
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.UserPlaylist
import me.knighthat.kreate3.database.repository.PlaylistRepository
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.model.Origin

/** What adding a song to a playlist came to. */
sealed interface AddResult {
    data class Added(val playlistName: String) : AddResult

    /** The song is in the playlist already, [DUPLICATE_MESSAGE] is what is said. */
    data object Duplicate : AddResult

    data class Failed(val reason: String?) : AddResult
}

/** The playlists of the signed in user, and adding songs to them. */
class PlaylistsViewModel(
    private val playlists: PlaylistRepository,
    private val store: SongStore,
) : ViewModel() {

    private val _list = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val list: StateFlow<List<UserPlaylist>> = _list.asStateFlow()

    /** The covers of the songs of each playlist without a cover of its own, up to four. */
    private val _covers = MutableStateFlow<Map<Long, List<Uri>>>(emptyMap())
    val covers: StateFlow<Map<Long, List<Uri>>> = _covers.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            guarded {
                _list.value = playlists.list()
                loadCovers(_list.value)
            }
        }
    }

    fun create(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            guarded {
                playlists.save(UserPlaylist(origin = Origin.YOUTUBE, name = trimmed))
                _list.value = playlists.list()
                loadCovers(_list.value)
            }
        }
    }

    fun delete(playlistId: Long) {
        viewModelScope.launch {
            guarded {
                playlists.delete(playlistId)
                _list.value = playlists.list()
            }
        }
    }

    private suspend fun loadCovers(list: List<UserPlaylist>) {
        _covers.value = list.filter { it.thumbnail == null }.associate { playlist ->
            playlist.id to playlists.songsInOrder(playlist.id).first()
                .mapNotNull { it.thumbnail }.distinct().take(COVERS_PER_PLAYLIST)
        }
    }

    /** Stores the song and puts it at the end of the playlist, once. */
    suspend fun add(playlist: UserPlaylist, song: RemoteSong): AddResult =
        try {
            store.store(song)
            if (playlists.addSong(playlist.id, song.song.id))
                AddResult.Added(playlist.name)
            else
                AddResult.Duplicate
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AddResult.Failed(e.message)
        }

    private suspend fun guarded(block: suspend () -> Unit) {
        try {
            block()
            _error.value = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _error.value = e.message ?: e.javaClass.simpleName
        }
    }

    private companion object {
        const val COVERS_PER_PLAYLIST = 4
    }
}
