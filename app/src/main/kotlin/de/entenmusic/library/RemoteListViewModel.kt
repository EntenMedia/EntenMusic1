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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.PlaylistPrivacy
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

/** One place of the list: the song and, in a playlist of YouTube, the id that names the place. */
data class RemoteEntry(val remote: RemoteSong, val setVideoId: String? = null)

/**
 * The songs of a playlist, album or artist of YouTube Music, shown before anything plays.
 *
 * @property editable the signed in user owns the playlist and may change it
 * @property saved whether it is in the user's library, `null` when that is not known or not asked
 */
data class RemoteListState(
    val loading: Boolean = true,
    val entries: List<RemoteEntry> = emptyList(),
    val error: String? = null,
    val description: String? = null,
    val summary: String? = null,
    val editable: Boolean = false,
    val saved: Boolean? = null,
    val privacy: PlaylistPrivacy? = null,
    val name: String? = null,
    val message: String? = null,
) {
    val songs: List<RemoteSong> get() = entries.map { it.remote }
}

class RemoteListViewModel(
    private val youTube: YouTubeProvider,
    private val store: SongStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RemoteListState())
    val state: StateFlow<RemoteListState> = _state.asStateFlow()

    private var loaded: String? = null
    private var kind: RemoteKind = RemoteKind.PLAYLIST
    private var id: String = ""

    // The id of the album's playlist, which is what saving an album needs
    private var albumPlaylistId: String? = null

    fun load(kind: RemoteKind, id: String) {
        val key = kind.name + ":" + id
        if (loaded == key) return
        loaded = key
        this.kind = kind
        this.id = id
        _state.value = RemoteListState()
        viewModelScope.launch {
            try {
                _state.value = when (kind) {
                    RemoteKind.ALBUM -> {
                        val page = youTube.albumPage(id)
                        albumPlaylistId = page?.playlistId
                        RemoteListState(
                            loading = false,
                            entries = page?.songs.orEmpty().map { RemoteEntry(it) },
                            description = page?.description,
                            saved = if (page?.playlistId != null) page.saved else null,
                        )
                    }
                    RemoteKind.ARTIST -> RemoteListState(
                        loading = false,
                        entries = youTube.artistPage(id)?.topSongs.orEmpty().map { RemoteEntry(it) },
                    )
                    RemoteKind.PLAYLIST -> loadPlaylist(id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loaded = null
                _state.value = RemoteListState(loading = false, error = e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private suspend fun loadPlaylist(id: String): RemoteListState {
        val page = youTube.playlistPage(id) ?: return RemoteListState(loading = false)
        val entries = page.entries.toMutableList()
        var continuation = page.continuation
        var pages = 1
        while (continuation != null && pages < MAX_PAGES) {
            val next = youTube.playlistEntries(continuation)
            entries += next.items
            continuation = next.continuation
            pages++
        }
        return RemoteListState(
            loading = false,
            entries = entries.map { RemoteEntry(it.song, it.setVideoId) },
            description = page.description,
            summary = page.summary,
            editable = page.editable,
            saved = page.saved,
            privacy = page.privacy,
            name = page.playlist.name,
        )
    }

    /** Stores the songs, the history links to stored songs, then gives them to play. */
    fun playable(shuffled: Boolean = false, onReady: (List<PlayableSong>) -> Unit) {
        val songs = _state.value.songs.let { if (shuffled) it.shuffled() else it }
        viewModelScope.launch {
            songs.forEach { runCatching { store.store(it) } }
            onReady(songs.map { it.toPlayable() })
        }
    }

    /** The ids of every song, after storing them, for the downloads. */
    fun songIds(onReady: (List<String>) -> Unit) {
        val songs = _state.value.songs
        viewModelScope.launch {
            songs.forEach { runCatching { store.store(it) } }
            onReady(songs.map { it.song.id })
        }
    }

    /** Turns the order around, only what is shown, YouTube's order is not touched. */
    fun reverse() = _state.update { it.copy(entries = it.entries.reversed()) }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** Puts the album or playlist into the library of the user, or takes it out. */
    fun toggleSaved() {
        val now = _state.value.saved ?: return
        viewModelScope.launch {
            try {
                when (kind) {
                    RemoteKind.ALBUM -> youTube.saveAlbum(albumPlaylistId ?: return@launch, !now)
                    RemoteKind.PLAYLIST -> youTube.savePlaylist(id, !now)
                    RemoteKind.ARTIST -> return@launch
                }
                _state.update { it.copy(saved = !now) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    /** Changes name, description and privacy of the playlist of the user. */
    fun update(name: String, description: String, privacy: PlaylistPrivacy) {
        if (!_state.value.editable) return
        val current = _state.value
        viewModelScope.launch {
            try {
                youTube.updatePlaylist(
                    id,
                    name = name.trim().takeIf { it.isNotEmpty() && it != current.name },
                    description = description.takeIf { it != (current.description ?: "") },
                    privacy = privacy.takeIf { it != current.privacy },
                )
                _state.update {
                    it.copy(
                        name = name.trim().ifEmpty { it.name },
                        description = description.ifEmpty { null },
                        privacy = privacy,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    fun remove(index: Int) {
        val entry = _state.value.entries.getOrNull(index) ?: return
        val place = entry.setVideoId ?: return
        if (!_state.value.editable) return
        viewModelScope.launch {
            try {
                youTube.removeFromPlaylist(id, listOf(place to entry.remote.song.id))
                _state.update { s -> s.copy(entries = s.entries.filter { it.setVideoId != place }) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    /** Moves the place one step up or down, in YouTube and in the list. */
    fun move(index: Int, up: Boolean) {
        val s = _state.value
        if (!s.editable) return
        val entry = s.entries.getOrNull(index) ?: return
        val place = entry.setVideoId ?: return
        val target = if (up) index - 1 else index + 1
        if (target !in s.entries.indices) return
        // YouTube takes the place the moved one goes before, the end is `null`
        val before = if (up) s.entries[target].setVideoId else s.entries.getOrNull(target + 1)?.setVideoId
        viewModelScope.launch {
            try {
                youTube.moveInPlaylist(id, place, before)
                _state.update { cur ->
                    val list = cur.entries.toMutableList()
                    val from = list.indexOfFirst { it.setVideoId == place }
                    if (from >= 0 && target in list.indices) {
                        val moved = list.removeAt(from)
                        list.add(target, moved)
                    }
                    cur.copy(entries = list)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    private fun fail(e: Exception) {
        _state.update { it.copy(message = e.message ?: e.javaClass.simpleName) }
    }

    private fun RemoteSong.toPlayable() = PlayableSong(
        id = song.id,
        title = song.name ?: song.id,
        artists = artists.mapNotNull { it.name },
        artwork = song.thumbnail ?: album?.thumbnail,
    )

    private companion object {
        const val MAX_PAGES = 50
    }
}
