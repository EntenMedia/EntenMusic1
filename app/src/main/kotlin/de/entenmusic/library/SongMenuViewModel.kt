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

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.playback.PlayableSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.PlaylistRepository
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.database.repository.UserSongRepository
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

/** The song a menu is opened for. */
data class MenuSong(val id: String, val title: String, val artists: List<String>, val cover: Uri?)

/** What the menu of a song does: edits, radio, playlists, jumping to its album and artists. */
class SongMenuViewModel(
    private val userSongs: UserSongRepository,
    private val playlists: PlaylistRepository,
    private val youTube: YouTubeProvider,
    private val store: SongStore,
    private val navigator: RemoteNavigator,
) : ViewModel() {

    /** What YouTube Music knows of the song: its artists with their ids, its album. `null` until loaded. */
    private val _details = MutableStateFlow<RemoteSong?>(null)
    val details: StateFlow<RemoteSong?> = _details.asStateFlow()

    private val _message = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val message: SharedFlow<String> = _message.asSharedFlow()

    fun load(songId: String) {
        _details.value = null
        viewModelScope.launch {
            _details.value = guarded { youTube.songDetails(songId) }
        }
    }

    /** Endless songs like this one, starting with it. */
    fun radio(onReady: (List<PlayableSong>) -> Unit, songId: String) {
        viewModelScope.launch {
            val songs = guarded { youTube.radio(songId).items.map { it.song } }
            if (songs.isNullOrEmpty()) {
                _message.tryEmit("YouTube Music hat dazu kein Radio geliefert.")
                return@launch
            }
            songs.forEach { runCatching { store.store(it) } }
            onReady(songs.map { it.toPlayable() })
        }
    }

    fun addToPlaylist(playlistId: Long, playlistName: String, songId: String) {
        viewModelScope.launch {
            val added = guarded {
                // A song from a search or a chart is not stored yet
                youTube.songDetails(songId)?.let { runCatching { store.store(it) } }
                playlists.addSong(playlistId, songId)
            }
            _message.tryEmit(
                when (added) {
                    true -> "Zu „$playlistName“ hinzugefügt."
                    false -> "Der Song ist schon in „$playlistName“."
                    null -> "Das Hinzufügen hat nicht geklappt."
                }
            )
        }
    }

    fun rename(songId: String, title: String) = edit(songId) { it.copy(name = title.trim().ifEmpty { null }) }

    /** [names] separated by commas. */
    fun setArtists(songId: String, names: String) = edit(songId) {
        it.copy(artists = names.split(',').map { name -> name.trim() }.filter { name -> name.isNotEmpty() }.ifEmpty { null })
    }

    /** Takes back the title, artists and cover the user changed. */
    fun reset(songId: String) = edit(songId) { it.copy(name = null, artists = null, thumbnail = null) }

    /** Uses the picture the user picked as the song's cover. */
    fun setThumbnail(context: android.content.Context, songId: String, picture: Uri) {
        viewModelScope.launch {
            val copy = CoverFiles.import(context.applicationContext, picture, songId.filter { it.isLetterOrDigit() })
            if (copy == null) {
                _message.tryEmit("Das Bild konnte nicht gelesen werden.")
                return@launch
            }
            edit(songId) { it.copy(thumbnail = copy) }
        }
    }

    fun delete(songId: String) {
        viewModelScope.launch {
            val done = guarded { userSongs.remove(songId) }
            _message.tryEmit(if (done != null) "Aus der Bibliothek gelöscht." else "Das Löschen hat nicht geklappt.")
        }
    }

    fun open(kind: RemoteKind, id: String, title: String, image: Uri?) =
        navigator.open(kind, id, title, image?.toString())

    private fun edit(songId: String, change: (me.knighthat.kreate3.database.model.UserSong) -> me.knighthat.kreate3.database.model.UserSong) {
        viewModelScope.launch {
            val done = guarded { userSongs.update(songId, change) }
            _message.tryEmit(if (done != null) "Gespeichert." else "Das Speichern hat nicht geklappt.")
        }
    }

    private suspend fun <T> guarded(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun RemoteSong.toPlayable() = PlayableSong(
        id = song.id,
        title = song.name ?: song.id,
        artists = artists.mapNotNull { it.name },
        artwork = song.thumbnail ?: album?.thumbnail,
    )
}
