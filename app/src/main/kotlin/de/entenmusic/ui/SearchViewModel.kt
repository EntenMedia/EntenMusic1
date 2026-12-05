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
package de.entenmusic.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.playback.PlayableSong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter

/** A song found by the search: what plays, what is stored when it does, and its cover. */
class SearchHit(val playable: PlayableSong, val remote: RemoteSong, val cover: String)

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Done(val songs: List<SearchHit>) : SearchState
    data class Failed(val reason: String?) : SearchState
}

/**
 * The search of the home screen. It lives with the activity, not with the home screen: opening a
 * song shows the player instead of the home screen, and on the way back the result is still there.
 */
class SearchViewModel(private val provider: YouTubeProvider) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private var job: Job? = null

    fun setQuery(text: String) {
        _query.value = text
        // An emptied field brings the home offers back
        if (text.isBlank()) {
            job?.cancel()
            _state.value = SearchState.Idle
        }
    }

    fun search() {
        val text = _query.value.trim()
        if (text.isEmpty()) return
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = SearchState.Loading
            _state.value = try {
                SearchState.Done(
                    provider.search(text, YouTubeSearchFilter.SONGS).items
                        .filterIsInstance<YouTubeItem.SongItem>()
                        .map { item ->
                            val song = item.song.song
                            SearchHit(
                                PlayableSong(
                                    id = song.id,
                                    title = song.name ?: song.id,
                                    artists = item.song.artists.mapNotNull { it.name },
                                ),
                                item.song,
                                // The song's own cover, else the picture YouTube has of its video
                                song.thumbnail?.toString() ?: "https://i.ytimg.com/vi/${song.id}/mqdefault.jpg",
                            )
                        },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchState.Failed(e.message)
            }
        }
    }
}
