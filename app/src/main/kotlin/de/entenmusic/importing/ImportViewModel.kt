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
import de.entenmusic.ai.WantedTrack
import me.knighthat.kreate3.database.model.UserPlaylist
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.database.repository.PlaylistRepository
import me.knighthat.kreate3.model.Origin

/** A playlist read from a file, which the user may leave out of the import. */
data class ImportChoice(val playlist: ImportedPlaylist, val selected: Boolean = true)

/**
 * What became of one imported playlist. [missing] are the songs not found on YouTube Music, they
 * can be searched for by hand and are added to the playlist [playlistId].
 */
data class ImportReport(
    val name: String,
    val found: Int,
    val total: Int,
    val missing: List<WantedTrack>,
    val playlistId: Long?,
)

/** The manual search for one missing song of a report. */
data class ManualSearch(
    val report: Int,
    val track: WantedTrack,
    val query: String,
    val results: List<RemoteSong> = emptyList(),
    val busy: Boolean = false,
    val searched: Boolean = false,
    val error: String? = null,
)

/** The text a missing song is searched by at first: "Title Artist". */
internal fun WantedTrack.searchText(): String = (listOf(title) + artists.take(1)).joinToString(" ")

/** What the list of not found songs shows for one: "Artist – Title". */
fun WantedTrack.display(): String = (artists.take(1) + title).reversed().joinToString(" – ")

data class ImportState(
    val choices: List<ImportChoice> = emptyList(),
    /** The playlist being looked up, with its songs done so far, `null` while none is. */
    val working: Triple<String, Int, Int>? = null,
    val reports: List<ImportReport> = emptyList(),
    val message: String? = null,
    val manual: ManualSearch? = null,
)

/**
 * Imports playlists from CSV files the user picked: the songs are matched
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
            var failed = 0
            var lastError: String? = null
            try {
                chosen.forEach { playlist ->
                    _state.value = _state.value.copy(working = Triple(playlist.name, 0, playlist.tracks.size))
                    val result = resolver.resolveAll(playlist.tracks) { done, total ->
                        _state.value = _state.value.copy(working = Triple(playlist.name, done, total))
                    }
                    failed += result.failed
                    result.lastError?.let { lastError = it }
                    // A list with songs not found is saved too, they can be searched for by hand
                    val id = if (result.songs.isNotEmpty() || result.missing.isNotEmpty()) {
                        playlists.save(UserPlaylist(origin = Origin.YOUTUBE, name = playlist.name)).also { id ->
                            // A song that is in the list twice is added once
                            result.songs.forEach { playlists.addSong(id, it.song.id) }
                        }
                    } else null
                    reports += ImportReport(
                        playlist.name, result.songs.size, playlist.tracks.size, result.missing, id,
                    )
                }
                _state.value = ImportState(
                    reports = reports,
                    message = if (failed > 0) {
                        "$failed Songs konnten nicht abgefragt werden (Netzwerk- oder Serverfehler, trotz Wiederholung): " +
                            "${lastError.orEmpty()}. Sie stehen unter „nicht gefunden“, ein erneuter Import oder die Suche von Hand hilft."
                    } else null,
                )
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

    /** Opens the search by hand for the missing song [track] of the report [report]. */
    fun startManual(report: Int, track: WantedTrack) {
        _state.value = _state.value.copy(manual = ManualSearch(report, track, track.searchText()))
    }

    fun closeManual() {
        _state.value = _state.value.copy(manual = null)
    }

    fun editManualQuery(query: String) {
        val manual = _state.value.manual ?: return
        _state.value = _state.value.copy(manual = manual.copy(query = query))
    }

    /** Searches YouTube Music for the text of the search field, name and artist as the user typed them. */
    fun searchManual() {
        val manual = _state.value.manual ?: return
        val query = manual.query.trim()
        if (query.isEmpty() || manual.busy) return
        _state.value = _state.value.copy(manual = manual.copy(busy = true, error = null))
        viewModelScope.launch {
            val next = try {
                manual.copy(query = manual.query, results = resolver.searchRanked(query), busy = false, searched = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                manual.copy(busy = false, error = "Suche fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}")
            }
            // Only when the same search is still open
            if (_state.value.manual?.track == manual.track) _state.value = _state.value.copy(manual = next)
        }
    }

    /** Adds the song the user picked to the playlist of the report, it is then no longer missing. */
    fun pickManual(song: RemoteSong) {
        val manual = _state.value.manual ?: return
        val report = _state.value.reports.getOrNull(manual.report) ?: return
        val playlistId = report.playlistId ?: return
        viewModelScope.launch {
            try {
                resolver.adopt(song)
                playlists.addSong(playlistId, song.song.id)
                val updated = report.copy(found = report.found + 1, missing = report.missing - manual.track)
                _state.value = _state.value.copy(
                    reports = _state.value.reports.mapIndexed { i, r -> if (i == manual.report) updated else r },
                    manual = null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    manual = manual.copy(error = "Hinzufügen fehlgeschlagen: ${e.message ?: e.javaClass.simpleName}"),
                )
            }
        }
    }
}
