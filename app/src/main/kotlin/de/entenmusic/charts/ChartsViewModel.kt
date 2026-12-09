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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.ai.WantedTrack
import de.entenmusic.importing.TrackResolver
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.UserPlaylist
import me.knighthat.kreate3.database.repository.PlaylistRepository
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.model.Origin
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter
import de.entenmusic.library.SongStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the chart screen shows. */
data class ChartsState(
    val list: ChartList = ChartList.DE,
    val entries: List<ChartEntry> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    /** Songs looked up so far while a chart is saved as a playlist, `null` when none is. */
    val saving: Pair<Int, Int>? = null,
    val notice: Notice? = null,
)

sealed interface Notice {
    /** A song of the chart is not on YouTube Music (or not found). */
    data class NotFound(val entry: ChartEntry) : Notice

    /** @property missing the titles that were not found */
    data class Saved(val name: String, val found: Int, val total: Int, val missing: List<String>) : Notice

    data class Failed(val reason: String?) : Notice
}

/** The free charts: show a top list, play a song, or keep the chart as a playlist. */
class ChartsViewModel(
    private val charts: ChartsRepository,
    private val resolver: TrackResolver,
    private val playlists: PlaylistRepository,
    private val youTube: YouTubeProvider,
    private val store: SongStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ChartsState())
    val state: StateFlow<ChartsState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(ChartList.DE)
    }

    fun load(list: ChartList) {
        loadJob?.cancel()
        _state.value = ChartsState(list = list)
        loadJob = viewModelScope.launch {
            _state.value = try {
                _state.value.copy(entries = charts.top(list), loading = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value.copy(loading = false, error = e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun noticeShown() {
        _state.value = _state.value.copy(notice = null)
    }

    /** Looks the song up on YouTube Music, [onFound] gets it to play. */
    fun play(entry: ChartEntry, onFound: (PlayableSong) -> Unit) {
        viewModelScope.launch {
            try {
                val song = resolver.resolve(entry.wanted())
                if (song == null) _state.value = _state.value.copy(notice = Notice.NotFound(entry))
                else onFound(song.toPlayable())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(notice = Notice.Failed(e.message))
            }
        }
    }

    private var followJob: Job? = null

    /**
     * Plays the song at [index] of the chart and then queues the songs after it (up to
     * [FOLLOWING_MAX], looked up one by one), so the player goes on down the chart.
     */
    fun playFrom(index: Int, player: PlayerConnection) {
        val entries = _state.value.entries
        val entry = entries.getOrNull(index) ?: return
        followJob?.cancel()
        followJob = viewModelScope.launch {
            try {
                val first = resolver.resolve(entry.wanted())
                if (first == null) {
                    _state.value = _state.value.copy(notice = Notice.NotFound(entry))
                    return@launch
                }
                runCatching { store.store(first) }
                player.play(listOf(first.toPlayable()), 0)
                val added = mutableSetOf(first.song.id)
                for (next in entries.drop(index + 1).take(FOLLOWING_MAX)) {
                    // Stop when the user went on to something else
                    val now = player.state.value.mediaId
                    if (now != null && now !in added) return@launch
                    val song = runCatching { resolver.resolve(next.wanted()) }.getOrNull() ?: continue
                    if (!added.add(song.song.id)) continue
                    runCatching { store.store(song) }
                    player.addToQueue(song.toPlayable())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(notice = Notice.Failed(e.message))
            }
        }
    }

    /** Looks the song of the entry up on YouTube Music and stores it, so the menu of a song can work with it. */
    fun menuSong(entry: ChartEntry, onFound: (de.entenmusic.library.MenuSong) -> Unit) {
        viewModelScope.launch {
            try {
                val song = resolver.resolve(entry.wanted())
                if (song == null) {
                    _state.value = _state.value.copy(notice = Notice.NotFound(entry))
                    return@launch
                }
                store.store(song)
                val playable = song.toPlayable()
                onFound(de.entenmusic.library.MenuSong(playable.id, playable.title, playable.artists, playable.artwork))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(notice = Notice.Failed(e.message))
            }
        }
    }

    /**
     * Looks the album up on YouTube Music (only an album with the same title and one of the same
     * artists is taken) and gives its songs to [onFound] to play.
     */
    fun playAlbum(entry: ChartEntry, onFound: (List<PlayableSong>) -> Unit) {
        viewModelScope.launch {
            try {
                val songs = albumSongs(entry)
                if (songs.isEmpty()) {
                    _state.value = _state.value.copy(notice = Notice.NotFound(entry))
                    return@launch
                }
                onFound(songs.map { it.toPlayable() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(notice = Notice.Failed(e.message))
            }
        }
    }

    /** Keeps the songs of the album as a new playlist named after it. */
    fun saveAlbum(entry: ChartEntry) {
        if (_state.value.saving != null) return
        viewModelScope.launch {
            try {
                _state.value = _state.value.copy(saving = 0 to 1)
                val songs = albumSongs(entry)
                if (songs.isEmpty()) {
                    _state.value = _state.value.copy(saving = null, notice = Notice.NotFound(entry))
                    return@launch
                }
                val name = "${entry.title} – ${entry.artist}"
                val id = playlists.save(UserPlaylist(origin = Origin.YOUTUBE, name = name))
                songs.forEach { playlists.addSong(id, it.song.id) }
                _state.value = _state.value.copy(
                    saving = null,
                    notice = Notice.Saved(name, songs.size, songs.size, emptyList()),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = null, notice = Notice.Failed(e.message))
            }
        }
    }

    /**
     * Looks the album up on YouTube Music (only an album with the same title and one of the same
     * artists is taken) and keeps its songs in the database. Empty when there is no such album.
     */
    private suspend fun albumSongs(entry: ChartEntry): List<RemoteSong> {
        val albums = youTube.search("${entry.title} ${entry.artist}", YouTubeSearchFilter.ALBUMS).items
            .filterIsInstance<YouTubeItem.AlbumItem>()
            .map { it.album }
        val index = AlbumMatcher.pick(
            entry.title, splitArtists(entry.artist),
            albums.map { AlbumMatcher.Candidate(it.name.orEmpty(), it.artists.orEmpty()) },
        )
        val songs = if (index < 0) emptyList() else youTube.albumPage(albums[index].id)?.songs.orEmpty()
        songs.forEach { runCatching { store.store(it) } }
        return songs
    }

    /** Looks every song of the chart up and keeps the ones found as a new playlist. */
    fun saveAsPlaylist() {
        val current = _state.value
        // An album is no song, there is nothing to look up for a playlist
        if (current.entries.isEmpty() || current.saving != null || current.list.albums) return

        viewModelScope.launch {
            try {
                val name = "Charts ${current.list.code.uppercase()} ${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())}"
                _state.value = _state.value.copy(saving = 0 to current.entries.size)
                val result = resolver.resolveAll(current.entries.map { it.wanted() }) { done, total ->
                    _state.value = _state.value.copy(saving = done to total)
                }
                val id = playlists.save(UserPlaylist(origin = Origin.YOUTUBE, name = name))
                result.songs.forEach { playlists.addSong(id, it.song.id) }
                _state.value = _state.value.copy(
                    saving = null,
                    notice = Notice.Saved(
                        name, result.songs.size, current.entries.size,
                        result.missing.map { it.title },
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = null, notice = Notice.Failed(e.message))
            }
        }
    }

    private fun ChartEntry.wanted() = WantedTrack(title, splitArtists(artist))

    private fun RemoteSong.toPlayable() = PlayableSong(
        id = song.id,
        title = song.name ?: song.id,
        artists = artists.mapNotNull { it.name },
        artwork = song.thumbnail ?: album?.thumbnail,
    )

    internal companion object {
        /** How many songs after the tapped one are queued. */
        const val FOLLOWING_MAX = 20

        /** "A & B", "A, B" and "A feat. B" name several artists, a match needs one of them. */
        fun splitArtists(artist: String): List<String> =
            artist.split(Regex("""\s*(?:,|&|\bfeat\.?|\bft\.?|\bx\b|\bund\b)\s*""", RegexOption.IGNORE_CASE))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
    }
}
