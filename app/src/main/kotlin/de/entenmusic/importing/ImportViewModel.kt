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
package de.entenmusic.importing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.UserPlaylist
import me.knighthat.kreate3.database.repository.PlaylistRepository
import me.knighthat.kreate3.model.Origin

/** A playlist read from a file, which the user may leave out of the import. */
data class ImportChoice(val playlist: ImportedPlaylist, val selected: Boolean = true)

/** What became of one imported playlist. [missing] are the titles not found on YouTube Music. */
data class ImportReport(val name: String, val found: Int, val total: Int, val missing: List<String>)

data class ImportState(
    val choices: List<ImportChoice> = emptyList(),
    /** The playlist being looked up, with its songs done so far, `null` while none is. */
    val working: Triple<String, Int, Int>? = null,
    val reports: List<ImportReport> = emptyList(),
    val message: String? = null,
)

/**
 * Imports playlists of other services (Spotify) from files the user picked: the songs are matched
 * by title and artist against YouTube Music, a song that does not match clearly is reported as not
 * found, never replaced by a guess. The result is a new playlist, an existing one is not touched.
 */
class ImportViewModel(
    private val resolver: TrackResolver,
    private val playlists: PlaylistRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ImportState())
    val state: StateFlow<ImportState> = _state.asStateFlow()

    /** Reads the text of a picked file, its playlists are added to the choices. */
    fun addFile(text: String, fileName: String) {
        val read = PlaylistFileParser.parse(text, fileName)
        _state.value = if (read.isEmpty())
            _state.value.copy(message = "In „$fileName“ wurde keine Playlist mit Songs gefunden.")
        else
            _state.value.copy(
                choices = _state.value.choices + read.map { ImportChoice(it) },
                message = null,
            )
    }

    fun fileUnreadable(fileName: String) {
        _state.value = _state.value.copy(message = "„$fileName“ konnte nicht gelesen werden (zu groß oder kein Text).")
    }

    fun toggle(index: Int) {
        _state.value = _state.value.copy(
            choices = _state.value.choices.mapIndexed { i, choice ->
                if (i == index) choice.copy(selected = !choice.selected) else choice
            }
        )
    }

    fun clear() {
        if (_state.value.working == null) _state.value = ImportState()
    }

    fun import() {
        val chosen = _state.value.choices.filter { it.selected }.map { it.playlist }
        if (chosen.isEmpty() || _state.value.working != null) return

        viewModelScope.launch {
            val reports = mutableListOf<ImportReport>()
            try {
                chosen.forEach { playlist ->
                    _state.value = _state.value.copy(working = Triple(playlist.name, 0, playlist.tracks.size))
                    val result = resolver.resolveAll(playlist.tracks) { done, total ->
                        _state.value = _state.value.copy(working = Triple(playlist.name, done, total))
                    }
                    if (result.songs.isNotEmpty()) {
                        val id = playlists.save(UserPlaylist(origin = Origin.YOUTUBE, name = playlist.name))
                        // A song that is in the list twice is added once
                        result.songs.forEach { playlists.addSong(id, it.song.id) }
                    }
                    reports += ImportReport(
                        playlist.name, result.songs.size, playlist.tracks.size,
                        result.missing.map { (it.artists.take(1) + it.title).reversed().joinToString(" – ") },
                    )
                }
                _state.value = ImportState(reports = reports)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    working = null,
                    reports = reports,
                    message = "Import abgebrochen: ${e.message ?: e.javaClass.simpleName}",
                )
            }
        }
    }
}
