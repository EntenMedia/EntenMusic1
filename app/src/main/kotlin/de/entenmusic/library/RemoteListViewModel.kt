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
import de.entenmusic.playback.PlayableSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

/** The songs of a playlist or album of YouTube Music, shown before anything plays. */
data class RemoteListState(
    val loading: Boolean = true,
    val songs: List<RemoteSong> = emptyList(),
    val error: String? = null,
)

class RemoteListViewModel(
    private val youTube: YouTubeProvider,
    private val store: SongStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RemoteListState())
    val state: StateFlow<RemoteListState> = _state.asStateFlow()

    private var loaded: String? = null

    fun load(kind: RemoteKind, id: String) {
        val key = kind.name + ":" + id
        if (loaded == key) return
        loaded = key
        _state.value = RemoteListState()
        viewModelScope.launch {
            try {
                val songs = when (kind) {
                    RemoteKind.ALBUM -> youTube.albumPage(id)?.songs.orEmpty()
                    RemoteKind.ARTIST -> youTube.artistPage(id)?.topSongs.orEmpty()
                    RemoteKind.PLAYLIST -> youTube.allPlaylistSongs(id).orEmpty()
                }
                _state.value = RemoteListState(loading = false, songs = songs)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loaded = null
                _state.value = RemoteListState(loading = false, error = e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Stores the songs, the history links to stored songs, then gives them to play. */
    fun playable(onReady: (List<PlayableSong>) -> Unit) {
        val songs = _state.value.songs
        viewModelScope.launch {
            songs.forEach { runCatching { store.store(it) } }
            onReady(songs.map {
                PlayableSong(
                    id = it.song.id,
                    title = it.song.name ?: it.song.id,
                    artists = it.artists.mapNotNull { artist -> artist.name },
                    artwork = it.song.thumbnail ?: it.album?.thumbnail,
                )
            })
        }
    }
}
